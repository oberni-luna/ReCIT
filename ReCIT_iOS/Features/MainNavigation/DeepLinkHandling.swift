//
//  DeepLinkHandling.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 15/11/2026.
//

import SwiftData
import SwiftUI

/// Opens an Ex-libris link (`DeepLink`) the system hands the app: a book or an author is pushed on
/// the Recherche tab, the one stack that belongs to no particular place in the app, the book with
/// the name of who sent the link when it carries one; a reader or a
/// group on Réseau, where they are found otherwise; a list on Listes; a copy of a book or an
/// étagère on Inventaire. An invitation opens its reader's profile as their link does, and the
/// profile shows the Feuille d'invitation over itself. My own username opens the Profil sheet,
/// as the avatar does, invitation or not. A link the
/// app cannot open — unknown entity, reader, group, list, copy or étagère, one I may not see, a
/// stranger's étagère, network down — goes to the same page on inventaire.io in Safari, which is
/// what the link does when the app is not installed; so does a URL on the links' domain that is no
/// link at all, signed in or not.
///
/// On `RootView`, around both branches (issue 143): a link waits in the router until my user is
/// known — signed out, until signed in or up; on a launch, until inventaire.io has answered with
/// it, so that my own username and étagères are not taken for a stranger's — then opens with the
/// same rules. The book left by the App Clip waits there too, a little longer: see
/// `AppClipArrivalModel`. A link opened while a modal covers the tabs opens in a `LinkSheet` over it,
/// presented by `LinkSheetPresenter` with `sheetEnvironment`, rather than pushed on a tab hidden
/// underneath; pushed on its tab after all when no sheet could be presented.
struct DeepLinkHandling: ViewModifier {
    /// What the link sheet's screens read: UIKit presents it with an empty environment.
    let sheetEnvironment: AppEnvironment

    @Environment(AuthModel.self) private var authModel: AuthModel
    @Environment(TabRouter.self) private var router: TabRouter
    @Environment(AppClipArrivalModel.self) private var arrival: AppClipArrivalModel
    @Environment(EntityModel.self) private var entityModel: EntityModel
    @Environment(UserModel.self) private var userModel: UserModel
    @Environment(GroupModel.self) private var groupModel: GroupModel
    @Environment(ListModel.self) private var listModel: ListModel
    @Environment(InventoryModel.self) private var inventoryModel: InventoryModel
    @Environment(ShelfModel.self) private var shelfModel: ShelfModel
    @Environment(\.modelContext) private var modelContext: ModelContext
    @Environment(\.openURL) private var openURL: OpenURLAction

    /// Whether a link can be opened now: there is a session, my user in it, and the App Clip's
    /// book is not waiting for my first sync.
    private var canOpenLinks: Bool {
        authModel.isAuthenticated && userModel.myUser != nil && arrival.phase != .waiting
    }

    /// Me and my friends: the readers whose étagères may enter the store.
    private var shelfOwnersOpenedInApp: Set<String> {
        let friends: [String] = userModel.friends(modelContext: modelContext).map(\._id)
        return .init(friends + [userModel.myUser?._id].compactMap(\.self))
    }

    func body(content: Content) -> some View {
        content
            .onOpenURL { url in
                guard let link = DeepLink(url: url) else {
                    if let webURL = DeepLink.inventaireURL(for: url) {
                        openURL(webURL)
                    }
                    return
                }
                let linkToOpen: DeepLink? = router.receive(link, canOpenLinks: canOpenLinks)
                // After the router has kept the link: it ends the wait the router was asked about.
                arrival.receive(link)
                guard let linkToOpen else { return }
                Task { await open(linkToOpen) }
            }
            .onChange(of: canOpenLinks) {
                guard canOpenLinks, let link = router.takeWaitingLink() else { return }
                Task { await open(link) }
            }
    }

    private func open(_ link: DeepLink) async {
        defer { arrival.didOpen(link) }
        if await openInApp(link) {
            return
        }
        if let webURL = link.webURL {
            openURL(webURL)
        }
    }

    /// Whether the screen the link names was found, and opened.
    private func openInApp(_ link: DeepLink) async -> Bool {
        switch link {
        case let .entity(uri, sender, _):
            return open(await destination(forLinkedURI: uri)?.sent(by: sender), on: .search)
        case let .user(username):
            return await openLinkedUser(username: username, isInvitation: false)
        case let .invite(username):
            return await openLinkedUser(username: username, isInvitation: true)
        case let .group(slug):
            let id: String? = try? await groupModel.groupId(slug: slug)
            return open(id.map { .group(id: $0) }, on: .community)
        case let .list(id, elementId):
            let list: EntityList? = await linkedList(id: id)
            return open(list.map { .init(linkedList: $0, elementId: elementId) }, on: .lists)
        case let .item(id):
            let destination: NavigationDestination? = await .linkedItem(
                id: id,
                inventoryModel: inventoryModel,
                modelContext: modelContext
            )
            return open(destination, on: .inventory)
        case let .shelf(id):
            let destination: NavigationDestination? = await .linkedShelf(
                id: id,
                ownedByOneOf: shelfOwnersOpenedInApp,
                shelfModel: shelfModel,
                modelContext: modelContext
            )
            return open(destination, on: .inventory)
        }
    }

    /// Opens the profile of the reader `username` names, with the Feuille d'invitation over it
    /// when they sent the link as an invitation, and says whether inventaire.io knows them.
    private func openLinkedUser(
        username: String,
        isInvitation: Bool
    ) async -> Bool {
        guard let user = try? await userModel.getOrFetchUser(username: username, modelContext: modelContext) else {
            return false
        }
        present(
            router.open(
                linkedUser: user,
                myUserId: userModel.myUser?._id,
                isModalUp: LinkSheetPresenter.isModalUp,
                isInvitation: isInvitation
            )
        )
        return true
    }

    /// Opens `destination` on `tab`, or in a link sheet over the modal that covers it, and says
    /// whether there was one to open.
    private func open(
        _ destination: NavigationDestination?,
        on tab: MainTabView.TabConfig
    ) -> Bool {
        guard let destination else { return false }
        present(router.open(destination, on: tab, isModalUp: LinkSheetPresenter.isModalUp))
        return true
    }

    /// The link sheet the router asked for, if any, over the modal on top; opened on the tabs
    /// when there is none to present it from.
    private func present(_ content: LinkSheetContent?) {
        guard let content else { return }
        let isPresented: Bool = switch content {
        case let .destination(destination, _):
            LinkSheetPresenter.present(LinkSheet(destination).modifier(sheetEnvironment))
        case .profile:
            LinkSheetPresenter.present(ProfileSheet().modifier(sheetEnvironment))
        }
        if isPresented == false {
            router.openWithoutSheet(content)
        }
    }

    /// An `isbn:` uri is an edition by construction; any other one — `wd:`, `inv:` — may be a work,
    /// an edition or a person, and only inventaire.io knows which, so it is asked through `by-uris`,
    /// the same request the book screen makes.
    private func destination(forLinkedURI uri: String) async -> NavigationDestination? {
        if let edition = NavigationDestination(linkedISBN: uri) {
            return edition
        }
        guard let entity = try? await entityModel.fetchEntities(modelContext: modelContext, uris: [uri])?.first else {
            return nil
        }
        return .init(linkedEntity: entity)
    }

    /// The list the store holds, mine or a friend's; else inventaire.io's, stored with its creator
    /// read alongside, so that it opens read-only like a friend's.
    private func linkedList(id: String) async -> EntityList? {
        if let stored = try? listModel.storedList(id: id, modelContext: modelContext) {
            return stored
        }
        guard let list = try? await listModel.fetchList(id: id, modelContext: modelContext) else { return nil }
        if let creatorId = list.creatorId {
            _ = try? await userModel.getOrFetchUsers(modelContext: modelContext, userIds: [creatorId])
        }
        return list
    }
}
