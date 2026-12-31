//
//  MainTabView.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/08/2025.
//

import Foundation
import SwiftUI
import SwiftData
import LBSnackBar

struct MainTabView: View {
    @Environment(UserModel.self) private var userModel
    @Environment(GroupModel.self) private var groupModel
    @Environment(AppErrorReporter.self) private var errorReporter
    @Environment(\.snackBar) private var snackBar
    let authModel: AuthModel

    /// In the tab bar's order: `CaseIterable` is what lays the tabs out.
    enum TabConfig: String, Hashable, CaseIterable {
        case inventory
        case lists
        /// The Réseau tab — friends and groups. Hidden until PRD 0016, when the network left the
        /// Profil for a tab of its own.
        case community
        case transactions
        /// The Recherche tab (PRD 0020). Last here, and last on screen whatever its place: its
        /// role is what makes iOS lay it out apart, at the end of the bar.
        case search

        // Use for dev in order to hide tab on progress for exemple
        var isHidden: Bool {
            switch self {
            case .community:
                false
            case .inventory:
                false
            case .transactions:
                true
            case .lists:
                false
            case .search:
                false
            }
        }

        var systemIcon: String {
            switch self {
            case .community:
                "person.2"
            case .inventory:
                "book"
            case .transactions:
                "arrow.left.arrow.right"
            case .lists:
                "list.clipboard"
            case .search:
                "magnifyingglass"
            }
        }

        var title: String {
            switch self {
            case .community:
                String(localized: "tab.community")
            case .inventory:
                String(localized: "tab.inventory")
            case .transactions:
                String(localized: "tab.transactions")
            case .lists:
                String(localized: "tab.lists")
            case .search:
                String(localized: "tab.search")
            }
        }

        /// The system role, for the one tab that has one. Issue 0074 deleted this property along
        /// with the first search tab; PRD 0020 brought both back.
        var role: TabRole? {
            switch self {
            case .search:
                .search
            default:
                nil
            }
        }
    }

    /// The tab on screen, and the empty shelf's way into the search field. Owned by `RootView`,
    /// where an Ex-libris link opened signed out waits for the tabs to exist.
    @Environment(TabRouter.self) private var router: TabRouter
    @Environment(AppClipArrivalModel.self) private var arrival: AppClipArrivalModel
    /// The book being pressed on the bookshelf, if any. Owned here because the focus overlay
    /// it drives has to reach over the nav bar and the tab bar. See ADR 0006.
    @State private var shelfFocus: ShelfFocusModel = .init()
    @Query private var allUsers: [User]
    @Query private var storedGroups: [StoredGroup]

    /// What the Réseau tab's badge counts: everything there that waits on an answer from me.
    /// inventaire.io notifies nobody, so without it an invitation is only found by chance.
    private var networkBadgeCount: Int {
        allUsers.filter { $0.relation == .requestReceived }.count + groupModel.myGroups(from: storedGroups).pendingCount
    }

    var body: some View {
        @Bindable var router: TabRouter = router

        TabView(selection: selection) {
            ForEach(TabConfig.allCases, id: \.self) { tabConfig in
                if !tabConfig.isHidden {
                    let symbolVariant: SymbolVariants = (router.selectedTab == tabConfig ? .fill : .none)

                    Tab(value: tabConfig, role: tabConfig.role) {
                        view(for: tabConfig)
                    } label: {
                        Label {
                            Text(tabConfig.title)
                        } icon: {
                            Image(systemName: tabConfig.systemIcon)
                        }
                        .environment(\.symbolVariants, symbolVariant)
                    }
                    .badge(tabConfig == .community ? networkBadgeCount : 0)
                }
            }
        }
        // The profile's screens get the router from `RootView`, and a focus of their own from
        // `ProfileSheet` (`ownsShelfFocus()`): the veil of the one below would sit under the sheet.
        .sheet(isPresented: $router.isProfilePresented) {
            ProfileSheet()
        }
        .environment(shelfFocus)
        .overlay {
            if shelfFocus.isPressing {
                ShelfFocusOverlayView(focus: shelfFocus)
            }
        }
        // The first-launch accueil, over the built app rather than instead of it: the
        // composition root would have to choose before the user is known. See PRD 0007.
        // Not on a launch that opens the App Clip's book: it would cover it.
        .onboardingWelcome(user: arrival.hasArrivedWithLink ? nil : userModel.myUser)
        .onChange(of: errorReporter.lastFailure?.id) { _, _ in
            if let failure = errorReporter.lastFailure {
                snackBar.show { SnackBarView.error(failure.error) }
            }
        }
    }
}

// MARK: Subviews
private extension MainTabView {
    /// The tab view's selection, written through the router so that a tap on the tab already
    /// showing — which sets the same value again — reaches `TabRouter.select(_:)` too.
    var selection: Binding<TabConfig> {
        .init(
            get: { router.selectedTab },
            set: { router.select($0) }
        )
    }

    @ViewBuilder
    func view(for tab: TabConfig) -> some View {
        switch tab {
        case .community:
            NetworkView()
        case .inventory:
            ShelvesView()
        case .transactions:
            Text("nav.transactions_placeholder")
                .navigationTitle("nav.transactions")
                .navigationBarTitleDisplayMode(.inline)
        case .lists:
            EntityListView()
                .navigationTitle("nav.lists")
        case .search:
            SearchTabView()
        }
    }
}
