//
//  ShelvesContent.swift
//  ReCIT_iOS
//
//  The synced state of the bookshelf: a horizontal, snapping carousel of étagères
//  (A→Z) over a vertical list of all the user's books. Both are `@Query`-driven so
//  they stay reactive across syncs. See ADR 0003 / PRD 0001. With no book at all, once the
//  first sync is over, a painting takes the whole page instead (#193).
//

import SwiftUI
import SwiftData

struct ShelvesContent: View {
    let user: User
    @Binding var path: NavigationPath

    @Environment(SortFlowPresentation.self) private var sortFlow
    /// The empty inventory's « Rechercher un livre » goes to another tab's field, which only the
    /// router can reach (PRD 0020).
    @Environment(TabRouter.self) private var router
    @Environment(ShelfFocusModel.self) private var focus
    @Environment(InventoryModel.self) private var inventoryModel

    /// Presents the create-shelf form, from the section header's "Ajouter" action — the only
    /// thing that opens it, now that the « Ranger » card leads into the sorting surface. That
    /// header is the manual route, and it is the reason the card is free to lead elsewhere.
    @State private var isCreatingShelf: Bool = false

    @Query private var shelves: [Shelf]
    @Query private var myItems: [InventoryItem]

    private let horizontalPadding: CGFloat = 12
    private let gutter: CGFloat = 14

    init(
        user: User,
        path: Binding<NavigationPath>
    ) {
        self.user = user
        self._path = path

        let ownerId: String = user._id
        _shelves = Query(
            filter: #Predicate { $0.ownerId == ownerId },
            sort: \.name,
            order: .forward
        )
        _myItems = Query(
            filter: #Predicate { $0.ownerId == ownerId },
            sort: \.created,
            order: .reverse
        )
    }

    var body: some View {
        GeometryReader { geo in
            let cardWidth: CGFloat = ShelfCardMetrics.carouselCardWidth(containerWidth: geo.size.width)
            Group {
                // Held back until the first sync is over: a store still filling would tell a
                // reader with three hundred books to go and scan them.
                if syncState == .synced && myItems.isEmpty && shelves.isEmpty {
                    ScrollView {
                        PaintedEmptyStateView(
                            .strandgade,
                            title: "empty_state.inventory.title",
                            message: "empty_state.inventory.message"
                        )
                        .primaryAction(
                            .init(
                                title: "empty_state.action.scan_book",
                                accessibilityIdentifier: AccessibilityID.scan
                            ) {
                                sortFlow.presentScanning()
                            }
                        )
                        .secondaryAction(
                            .init(
                                title: "empty_state.action.search_book",
                                accessibilityIdentifier: AccessibilityID.search
                            ) {
                                router.openSearch()
                            }
                        )
                        .padding(.vertical, .large)
                        // Centred in the page when it fits, from the top when Dynamic Type makes it
                        // taller than the screen.
                        .frame(minHeight: geo.size.height)
                    }
                } else {
                    // A `List`, never a `LazyVStack`: a stack estimates the height of the rows it
                    // has not built. With rows of uneven heights, SwiftUI laid the page out with
                    // the estimate then the real height, forever, behind a book and its author,
                    // and the app froze.
                    List {
                        Group {
                            VStack {
                                shelvesHeader(cardWidth: cardWidth)
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.bottom, .small)
                            .labelStyle(.compact)
                            allBooksRows(columns: Self.allBooksColumnCount(containerWidth: geo.size.width))
                        }
                        .listRowInsets(.init())
                        .listRowSeparator(.hidden)
                        .listRowBackground(DesignSystem.Color.backgroundDefault.color)
                    }
                    .listStyle(.plain)
                    .environment(\.defaultMinListRowHeight, 0)
                }
            }
            // Frozen while a shelf is being scrubbed, so the slide can't scroll the page.
            .scrollDisabled(focus.isArmed)
            .sheet(isPresented: $isCreatingShelf) {
                ShelfFormView()
            }
        }
    }

    /// Where my inventory's first sync stands. Anything but `.synced` puts the banner up and
    /// keeps the empty states down: until then, an empty `@Query` could as easily mean « not
    /// arrived yet » as « no book ».
    private var syncState: InventoryFirstSyncState {
        inventoryModel.firstSyncState(for: user)
    }

    /// Horizontal, snapping carousel of shelf cards (~86% width on a phone, next card peeking;
    /// several side by side on a wider screen — `ShelfCardMetrics.carouselCardWidth`).
    /// Nested inside the page's vertical scroll; only this scrolls horizontally.
    private func shelvesCarousel(cardWidth: CGFloat) -> some View {
        ScrollView(.horizontal) {
            LazyHStack(spacing: gutter) {
                ForEach(shelves) { shelf in
                    ShelfRowView(shelf: shelf, width: cardWidth, path: $path)
                        .frame(width: cardWidth)
                }
            }
            .scrollTargetLayout()
            .padding(.horizontal, horizontalPadding)
        }
        .scrollTargetBehavior(.viewAligned)
        .scrollIndicators(.hidden)
        // Frozen while a scrub is on, so the slide moves the selection, not the cards.
        .scrollDisabled(focus.isArmed)
    }

    /// Above this width « Tous les livres » runs on two columns: the unfolded iPhone Duo in
    /// landscape (951 pt), where a single column drew rows some 880 pt wide around a short
    /// title. Unfolded in portrait (669 pt) and on every phone it stays one column.
    static let twoColumnThreshold: CGFloat = 700

    static func allBooksColumnCount(containerWidth: CGFloat) -> Int {
        containerWidth > twoColumnThreshold ? 2 : 1
    }

    /// What stands above the books: the sync's banner, and the étagères with their header.
    @ViewBuilder
    private func shelvesHeader(cardWidth: CGFloat) -> some View {
        if syncState != .synced {
            InventorySyncBanner(title: "sync.inventory.mine.title", state: syncState)
                .padding(.all, .medium)
                // The inventory's page is white, so the card is the secondary
                // grey that lists sit on — the maquette's white on grey, inverted.
                .background(.backgroundSecondary)
                .clipShape(.rect(cornerRadius: DesignSystem.CornerRadius.medium))
                .padding(.horizontal, .medium)
                .padding(.top, .small)
                .accessibilityIdentifier(AccessibilityID.syncBanner)
        }

        ShelfSectionHeader(
            title: String(localized: "shelves.header"),
            actionTitle: String(localized: "action.add"),
            action: { isCreatingShelf = true }
        )
        .padding(.top, .medium)
        // One or the other, never both: with no étagère there is nothing to
        // page through, so the empty shelf stands in place of the carousel.
        if shelves.isEmpty {
            // Books, and no étagère to put them on: the card asks to arrange them.
            if syncState == .synced {
                ShelfEmptyStateView(width: cardWidth) {
                    sortFlow.presentSorting()
                }
                .accessibilityIdentifier(AccessibilityID.emptyCard)
                // Centred: alone on the screen, a card parked where the
                // carousel's first one would be read as off-centre. The
                // first real étagère lands a little further left, at the
                // same height — a sideways step, not a jump.
                .frame(maxWidth: .infinity)
            }
        } else {
            shelvesCarousel(cardWidth: cardWidth)
        }

        ShelfSectionHeader(title: String(localized: "shelves.all_books_header \(myItems.count)"))
            .padding(.top, .large)
    }

    /// Every book I own, newest first. One column on a phone; side by side, one rule under each
    /// row, on a wide screen. No swipe on either: a book leaves an étagère from the étagère's
    /// own screen, and the cell's menu covers the rest.
    @ViewBuilder
    private func allBooksRows(columns: Int) -> some View {
        if columns > 1 {
            // Keyed on the row's first book by its persistent id, which stays readable on a
            // copy deleted mid-sync where its `_id` would not (issue 0065).
            ForEach(bookRows(columns: columns), id: \.first?.id) { row in
                VStack(alignment: .leading, spacing: 0) {
                    HStack(alignment: .top, spacing: 0) {
                        ForEach(row) { item in
                            bookButton(item)
                        }
                        // A short last row keeps its book in the first column, at its width.
                        if row.count < columns {
                            Color.clear.frame(maxWidth: .infinity, maxHeight: 0)
                        }
                    }
                    Divider()
                        .padding(.leading, .medium)
                }
            }
        } else {
            ForEach(myItems) { item in
                VStack(alignment: .leading, spacing: 0) {
                    bookButton(item)
                    Divider()
                        .padding(.leading, .medium)
                }
            }
        }
    }

    /// The books in rows of `columns`, in the list's order, read left to right.
    private func bookRows(columns: Int) -> [[InventoryItem]] {
        stride(from: 0, to: myItems.count, by: columns).map { start in
            Array(myItems[start..<min(start + columns, myItems.count)])
        }
    }

    /// A button rather than a `NavigationLink`, to which a list row adds a chevron.
    private func bookButton(_ item: InventoryItem) -> some View {
        Button {
            path.append(NavigationDestination.book(anchor: .item(item)))
        } label: {
            InventoryCell(
                item: item,
                filterParameter: .userInventory,
                standsAlone: true
            )
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("e2e.inventoryBook")
    }
}

private extension ShelvesContent {
    enum AccessibilityID {
        static let emptyCard: String = "e2e.shelves.emptyCard"
        static let scan: String = "e2e.shelves.empty.scan"
        static let search: String = "e2e.shelves.empty.search"
        static let syncBanner: String = "e2e.shelves.syncBanner"
    }
}
