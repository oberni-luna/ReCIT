//
//  ShelfDetailView.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 06/11/2026.
//
//  An étagère's screen, opened by pressing its label in my carousel or in a friend's. Built as a
//  list's screen is (`ListCoverFlowScreen`): two pages in a `TabPager`, turned by a swipe or by
//  their tab laid under the navigation bar — « Livres • 12 », the books in an inset grouped list
//  over a pinned « Ajouter des livres » (`ShelfBooksPage`), and « Présentation », the description
//  and what the étagère is (`ShelfPresentationPage`).
//
//  The étagère is edited behind the navigation bar's pencil (PRD 0003), and a deletion from the
//  form pops the screen once the sheet has gone (issue 0021). A friend's étagère is read-only:
//  no pencil, no swipe, no « Ajouter des livres » — absent rather than greyed (issue 0093).
//  Derived from the shelf's owner.
//

import SwiftData
import SwiftUI

struct ShelfDetailView: View {
    private enum AfterAddingBooks {
        case scan
        case search
    }

    let shelfId: String

    @Query private var shelves: [Shelf]

    @State private var tab: ShelfDetailTab = .books
    /// Where the pager stands between the two pages, for the tabs' capsule to follow.
    @State private var pagerPosition: TabPagerPosition = .init()
    /// The tabs' height, which each page leaves room for at its top.
    @State private var tabsHeight: CGFloat = 0
    @State private var isEditing: Bool = false
    @State private var isAddingBooks: Bool = false
    /// Where « Ajouter des livres » asked to go on an empty inventory — the scanner or Recherche —,
    /// run once its sheet has gone, as the welcome's « Scanner » does: presenting over a sheet
    /// still on its way down would be refused.
    @State private var afterAddingBooks: AfterAddingBooks?
    /// Raised by the form when it deletes this screen's étagère, so the pop happens once the
    /// sheet has gone rather than out from under it.
    @State private var shelfWasDeleted: Bool = false

    @Binding var path: NavigationPath

    @Environment(UserModel.self) private var userModel: UserModel
    @Environment(SortFlowPresentation.self) private var sortFlow: SortFlowPresentation
    @Environment(TabRouter.self) private var router: TabRouter

    init(
        shelfId: String,
        path: Binding<NavigationPath>
    ) {
        self.shelfId = shelfId
        self._path = path
        _shelves = Query(filter: #Predicate { $0._id == shelfId })
    }

    private var shelf: Shelf? { shelves.first(where: \.isStillInTheStore) }

    private var isMine: Bool {
        guard let shelf else { return false }
        return shelf.ownerId == userModel.myUser?._id
    }

    /// This étagère's books, newest first, deleted copies dropped first (issue 0065).
    private var books: [InventoryItem] {
        (shelf?.items ?? [])
            .filter(\.isStillInTheStore)
            .sorted { $0.created > $1.created }
    }

    var body: some View {
        // A `ZStack`, not a `Group`: a `Group` hands its modifiers to its children, so once the
        // étagère is deleted it has none, and the edit sheet went with them — its `onDismiss`
        // never ran and the screen stayed, blank, instead of popping.
        ZStack {
            if let shelf {
                ZStack(alignment: .top) {
                    TabPager(
                        selection: $tab,
                        isFrozen: false,
                        position: pagerPosition
                    ) { page in
                        switch page {
                        case .books:
                            ShelfBooksPage(
                                shelf: shelf,
                                books: books,
                                isMine: isMine,
                                tabsHeight: tabsHeight,
                                onAddBooks: { isAddingBooks = true },
                                path: $path
                            )
                        case .presentation:
                            DesignSystem.FormList {
                                ShelfPresentationPage(shelf: shelf)
                            }
                            .listDetailTabsRoom(height: tabsHeight)
                        }
                    }
                    // Edge to edge, so the pages run under the bars as a list does.
                    .ignoresSafeArea()

                    ShelfDetailTabPicker(
                        selection: $tab,
                        position: pagerPosition,
                        count: books.count
                    )
                    .listDetailTabsBar()
                    .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { tabsHeight = $0 }
                }
                // The pages' ground, seen in the gap the pager's bounce opens past the first or
                // last page, as on a friend's profile.
                .background(.backgroundForm)
                .sheet(isPresented: $isAddingBooks, onDismiss: runAfterAddingBooks) {
                    ShelfAddBooksSheet(
                        shelf: shelf,
                        onScan: { afterAddingBooks = .scan },
                        onSearch: { afterAddingBooks = .search }
                    )
                }
            }
        }
        .navigationTitle(shelf?.name ?? "")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            if let shelf, shelf.isShareable(isMine: isMine) {
                ToolbarItem(placement: .primaryAction) {
                    DeepLinkShareLink(.shelf(id: shelf._id), subject: shelf.name)
                        .accessibilityIdentifier(AccessibilityID.share)
                }
            }
            if isMine {
                ToolbarItem(placement: .primaryAction) {
                    // No identifier: the e2e scenario finds it by its « Modifier » label, as the list screen's pencil.
                    Button("action.edit", systemImage: "pencil") { isEditing = true }
                        .labelStyle(.titleAndIcon)
                }
            }
        }
        .sheet(isPresented: $isEditing, onDismiss: leaveIfShelfWasDeleted) {
            if let shelf {
                ShelfFormView(shelf: shelf) { shelfWasDeleted = true }
            }
        }
    }

    private func runAfterAddingBooks() {
        switch afterAddingBooks {
        case .scan: sortFlow.presentScanning()
        case .search: router.openSearch()
        case nil: break
        }
        afterAddingBooks = nil
    }

    /// Pops this screen once the form that deleted its étagère has closed.
    private func leaveIfShelfWasDeleted() {
        guard shelfWasDeleted, path.isEmpty == false else { return }
        path.removeLast()
    }
}

private extension ShelfDetailView {
    enum AccessibilityID {
        static let share: String = "e2e.shelf.share"
    }
}

#Preview(traits: .modifier(ShelfPreviewStore())) {
    @Previewable @State var path: NavigationPath = .init()
    NavigationStack {
        ShelfDetailView(shelfId: ShelfPreviewStore.shelfId, path: $path)
    }
}
