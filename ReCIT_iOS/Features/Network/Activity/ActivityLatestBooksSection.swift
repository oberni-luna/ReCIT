//
//  ActivityLatestBooksSection.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftUI

/// Nouveautés: my friends' copies, the most recently added first, in the cards of « Chez mes
/// amis », each saying whose it is. A card opens the book; « Tout voir » every one of them.
struct ActivityLatestBooksSection: View {
    let items: [InventoryItem]
    let showsSeeAll: Bool

    /// The width the row was given, which sets each card's width as « Chez mes amis » does.
    @State private var containerWidth: CGFloat = 0

    var body: some View {
        Section {
            ScrollView(.horizontal) {
                HStack(alignment: .top, spacing: SortGridMetrics.bookSpacing) {
                    // Not before the width is known: a card laid out at zero has its cover
                    // decoded for a zero-sized frame, and `CachedAsyncImage` never asks again.
                    ForEach(containerWidth > 0 ? items : []) { item in
                        NavigationLink(value: NavigationDestination.book(anchor: .item(item))) {
                            ActivityLatestBookCard(
                                item: item,
                                width: SortGridMetrics(containerWidth: containerWidth).bookColumnWidth
                            )
                        }
                        .buttonStyle(.plain)
                        .accessibilityIdentifier(AccessibilityID.book)
                    }
                }
                .padding(.horizontal, .medium)
                .padding(.vertical, .small)
            }
            .onGeometryChange(for: CGFloat.self) { proxy in
                proxy.size.width
            } action: { width in
                containerWidth = width
            }
            .scrollIndicators(.hidden)
            .listRowScrollClipDisabled()
            .listRowInsets(.init())
            .listRowBackground(Color.clear)
            .listRowSeparator(.hidden)
        } header: {
            ActivitySectionHeader("activity.latest.title") {
                if showsSeeAll {
                    NavigationLink(
                        "inventory.search.see_all",
                        value: NavigationDestination.friendsLatestBooks
                    )
                    .buttonStyle(.plain)
                    .foregroundStyle(.foregroundTinted)
                    .accessibilityIdentifier(AccessibilityID.seeAll)
                }
            }
            .listSectionHeaderMarginGivenBack()
        }
        // Edge to edge, as « Chez mes amis »: an inset section would cut the row of covers a
        // margin short of the screen's edge.
        .listSectionHorizontalMargins(0)
    }
}

private extension ActivityLatestBooksSection {
    enum AccessibilityID {
        static let book: String = "e2e.activity.latestBook"
        static let seeAll: String = "e2e.activity.latestBooks.seeAll"
    }
}

#Preview {
    List {
        ActivityLatestBooksSection(items: [], showsSeeAll: true)
    }
    .applyListBackground(.backgroundDefault)
}
