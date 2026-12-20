//
//  NetworkActivityBuilder.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/12/2026.
//

import Foundation
import OSLog
import SwiftData

/// Works Activité out off the main actor (ADR 0009). Scoring the network reads every copy of my
/// friends, its edition and that edition's works, every list of my network and its elements:
/// on the main context that was seconds of faulting, again at each save of a first sync, and
/// the screen froze while it ran.
///
/// Each build reads a context of its own, so it never serves a row cached before the last save,
/// and loads each relationship it walks in one fetch rather than one fault per row.
nonisolated enum NetworkActivityBuilder {
    private static let signposter: OSSignposter = .init(subsystem: "asso.recits", category: "screen")

    /// What Activité draws, or `nil` while I have neither friends nor groups.
    ///
    /// - Parameters:
    ///   - container: The shared container.
    ///   - groups: The groups I belong to.
    ///   - myUserId: The signed-in reader.
    ///   - now: The day À la une counts back from.
    @concurrent
    static func digest(
        in container: ModelContainer,
        groups: [ReaderGroup],
        myUserId: String?,
        at now: Date
    ) async throws -> NetworkActivityDigest? {
        let interval: OSSignpostIntervalState = signposter.beginInterval("Activity digest")
        defer { signposter.endInterval("Activity digest", interval) }

        let context: ModelContext = .init(container)
        let friends: [User] = try context.fetch(FetchDescriptor<User>())
            .filter { $0._id != myUserId && $0.relation == .friend }
        guard friends.isEmpty == false || groups.isEmpty == false else { return nil }
        let friendIds: [String] = friends.map(\._id)

        // Every edition with its works first, in one fetch: each copy then finds its works in
        // the context instead of faulting them one copy at a time.
        var editions: FetchDescriptor<Edition> = .init()
        editions.relationshipKeyPathsForPrefetching = [\.works]
        _ = try context.fetch(editions)

        var items: FetchDescriptor<InventoryItem> = .init(
            predicate: #Predicate { friendIds.contains($0.ownerId) },
            sortBy: [.init(\.created, order: .reverse)]
        )
        items.relationshipKeyPathsForPrefetching = [\.edition]
        var lists: FetchDescriptor<EntityList> = .init()
        lists.relationshipKeyPathsForPrefetching = [\.elements]
        var works: FetchDescriptor<Work> = .init()
        works.relationshipKeyPathsForPrefetching = [\.authors]

        return try NetworkActivityFeed(
            friends: friends,
            groups: groups,
            items: context.fetch(items),
            lists: context.fetch(lists),
            works: context.fetch(works),
            myUserId: myUserId
        )
        .digest(at: now)
    }
}
