//
//  UserDataSync.swift
//  ReCIT_iOS
//
//  Everything the app pulls from inventaire.io for the signed-in reader, in the order it pulls
//  it — at launch, and on every pull-to-refresh. `RootView` owns the models and runs this; it
//  lives apart from the view so that the order, which several screens depend on, can be tested
//  against a `MockAPIService`.
//
//  The order (Q11c of the Réseau graph grilling):
//
//  1. my user — nothing below can run without it;
//  2. my étagères — before any inventory, so items resolve their shelves (ADR 0003);
//  3. my relations, then my groups — the whole network in a few seconds on a first launch,
//     rather than after a library that can take minutes;
//  4. my inventory;
//  5. my lists, my transactions;
//  6. my friends' lists and those of my groups' members, one request per fifty readers —
//     « Dans mon réseau » in the Lists tab;
//  7. my friends' étagères and books, one friend at a time — the longest, and none of it is
//     what the screen in front of the user waits for.
//

import Foundation
import OSLog
import SwiftData

@MainActor
struct UserDataSync {
    private static let signposter: OSSignposter = .init(subsystem: "asso.recits", category: "sync")
    private static let logger: Logger = .init(subsystem: "asso.recits", category: "sync")

    let userModel: UserModel
    let shelfModel: ShelfModel
    let inventoryModel: InventoryModel
    let transactionModel: TransactionModel
    let groupModel: GroupModel
    let listModel: ListModel
    let syncStatus: SyncStatusStore
    let errorReporter: AppErrorReporter
    /// Called when the server no longer honours the session: nothing below can succeed either.
    let onSessionGone: () async -> Void

    /// - Parameter claim: What let this run start. My inventory's end counts only while it holds.
    func run(
        claim: SyncStatusStore.RefreshClaim,
        modelContext: ModelContext
    ) async {
        // Every domain is on its way from here, not from its own turn: a screen waiting on a
        // first sync says « Synchronisation… » rather than « Réessayer » while my user, the
        // étagères and whatever comes before it are still being fetched (Q40).
        for domain in SyncStatusStore.Domain.allCases {
            syncStatus.markStarted(domain)
        }
        do {
            try await signposted("My user") { try await userModel.syncMyUser(modelContext: modelContext) }
        } catch {
            Self.logger.error("My user sync failed: \(error)")
            // A session the server no longer honours is not a sync that failed: nothing
            // below can succeed either, so the tabs would keep their first-sync
            // placeholders for ever with nothing to tap — the shape of issue 0068. Drop
            // the session and `RootView` shows the authentication flow on the next render.
            if SessionExpiry.isSessionGone(error) {
                await onSessionGone()
                return
            }
            // Nothing below runs: every domain never synced has failed with it — offline at a
            // first launch, which « Tout » answers with « Réessayer » (Q41).
            failEveryDomain(claim)
            return
        }

        guard let myUser = userModel.myUser else {
            failEveryDomain(claim)
            return
        }
        // Accepting an invitation pulls the new friend's books, and the étagères they
        // share, on the spot — which is the one thing `UserModel` needs either of these
        // two for.
        userModel.start(inventoryModel: inventoryModel, shelfModel: shelfModel)
        transactionModel.start(userModel: userModel, inventoryModel: inventoryModel, errorReporter: errorReporter)

        // Shelves must sync BEFORE inventory so items can resolve their shelf
        // membership into the Shelf ⇄ InventoryItem relation. See ADR 0003.
        do {
            try await signposted("My shelves") { try await shelfModel.syncShelves(forUser: myUser, modelContext: modelContext) }
        } catch {
            Self.logger.error("My shelves sync failed: \(error)")
        }

        // Each domain drives its own first-sync marker so an unsynced screen
        // shows a placeholder, and one domain failing doesn't block the others.
        //
        // The community domain is the relations and nothing more: it used to wait for every
        // friend's books as well, so the Profil kept its friends behind a spinner until the
        // last inventory had landed. The friends now show as soon as they are known, and
        // their books follow below, each cell carrying its own bar.
        await sync(.community, signpostedAs: "Relations") {
            try await userModel.syncRelations(modelContext: modelContext)
        }

        // Right after the relations, which fetch the members of my groups along with my friends
        // (`network`): most of the names the groups need are in the store by then. And before my
        // inventory, so the network is whole in seconds on a first launch (Q11c).
        await sync(.groups, signpostedAs: "Groups") {
            try await groupModel.syncMyGroups(myUserId: myUser._id, modelContext: modelContext)
        }

        // My inventory is gated per-user via `User.lastInventorySync`, not the
        // SyncStatusStore, so it syncs outside the domain tracking.
        do {
            try await signposted("My inventory") { try await inventoryModel.syncInventory(forUser: myUser, modelContext: modelContext) }
        } catch {
            Self.logger.error("My inventory sync failed: \(error)")
        }
        syncStatus.markMyInventorySyncEnded(claim)

        await sync(.lists, signpostedAs: "Lists") {
            try await listModel.syncLists(forUser: myUser, modelContext: modelContext)
        }

        await sync(.transactions, signpostedAs: "Transactions") {
            try await transactionModel.syncTransactions(modelContext: modelContext)
        }

        // Before the friends' books: one request per fifty readers, where the books take minutes.
        // Outside the domain tracking, as the Lists tab's placeholder waits on my lists alone.
        do {
            try await signposted("Network lists") { try await syncNetworkLists(myUserId: myUser._id, modelContext: modelContext) }
        } catch {
            Self.logger.error("Network lists sync failed: \(error)")
        }

        await signposted("Friends inventories") { await syncFriendsInventories(modelContext: modelContext) }
    }

    /// My friends' lists and those of the members of my groups. After the groups: their members
    /// are read from the store.
    private func syncNetworkLists(myUserId: String, modelContext: ModelContext) async throws {
        let storedGroups: [StoredGroup] = try modelContext.fetch(FetchDescriptor<StoredGroup>())
        try await listModel.syncNetworkLists(
            of: userModel.friends(modelContext: modelContext),
            groups: groupModel.myGroups(from: storedGroups).mine,
            myUserId: myUserId,
            modelContext: modelContext
        )
    }

    /// Friends' étagères and books, one friend at a time — last, because each is the longest
    /// sync of the launch and none of them is what the screen in front of the user waits for.
    /// One at a time, so each bar fills in turn rather than all of them crawling together.
    ///
    /// Friends only: a stranger met in a transaction, or looked up in the reader search, is in
    /// the store too, and syncing their inventory would be both a request for nothing and a
    /// pile of books in the inventory search that nobody can borrow.
    private func syncFriendsInventories(modelContext: ModelContext) async {
        // In the Profil's order, the never-synced first: they are the cells with a bar, and a
        // friend already synced only has a refresh to wait for.
        let friends: [User] = userModel.friends(modelContext: modelContext)
            .sorted { $0.username.localizedStandardCompare($1.username) == .orderedAscending }
        let queue: [User] = friends.filter { $0.lastInventorySync == nil } + friends.filter { $0.lastInventorySync != nil }
        for user in queue {
            // Their étagères first, for the same reason mine are: an item resolves its shelf
            // membership against `Shelf` objects that must already exist. The server decides
            // what a friend shares — `by-owners` answers with exactly the shelves it will let
            // me see — so nothing is filtered here.
            //
            // Caught per friend: a friend whose shelves or books fail is not a reason to stop
            // pulling anyone else's. Their cell goes back to waiting, and the next refresh
            // tries again.
            do {
                try await shelfModel.syncShelves(forUser: user, modelContext: modelContext)
            } catch {
                Self.logger.error("Shelves sync failed for \(user.username, privacy: .private): \(error)")
            }
            do {
                try await inventoryModel.syncInventory(forUser: user, modelContext: modelContext)
            } catch {
                Self.logger.error("Inventory sync failed for \(user.username, privacy: .private): \(error)")
            }
        }
    }

    /// Records that no domain will sync this time — those that never have are left failed — nor my
    /// inventory.
    private func failEveryDomain(_ claim: SyncStatusStore.RefreshClaim) {
        syncStatus.markMyInventorySyncEnded(claim)
        for domain in SyncStatusStore.Domain.allCases {
            syncStatus.markFailed(domain)
        }
    }

    /// Runs one domain's sync while updating its `SyncStatusStore` phase, so a
    /// screen can tell "not synced yet" from "synced and empty".
    private func sync(
        _ domain: SyncStatusStore.Domain,
        signpostedAs name: StaticString,
        _ operation: () async throws -> Void
    ) async {
        syncStatus.markStarted(domain)
        do {
            try await signposted(name, operation)
            syncStatus.markCompleted(domain)
        } catch {
            Self.logger.error("\(domain.rawValue, privacy: .public) sync failed: \(error)")
            syncStatus.markFailed(domain)
        }
    }

    /// Runs one phase of the sync inside an `asso.recits` signpost interval named `name`, ended
    /// however the phase ends, so Instruments shows how long each phase takes.
    private func signposted(
        _ name: StaticString,
        _ phase: () async throws -> Void
    ) async rethrows {
        let state: OSSignpostIntervalState = Self.signposter.beginInterval(name, id: Self.signposter.makeSignpostID())
        defer { Self.signposter.endInterval(name, state) }
        try await phase()
    }
}
