//
//  ShelfEmptyStateView.swift
//  ReCIT_iOS
//
//  What a user with books and no étagère sees where the carousel would be: one empty shelf —
//  wash and plank, no books — with the step they are at written above it and the paper tag
//  that arranges them resting on it. Sized from `ShelfCardMetrics` like a real shelf, so the day
//  the first étagère replaces this card the plank stays at the same height. It is centred on
//  the screen rather than parked where the carousel's first card sits, so that one step is
//  sideways.
//
//  Everything stands in the band where books would be: the sentence at the top of it, the
//  tag at the bottom, on the plank. Nothing is added above or below the card, which is what
//  keeps its height — and so the plank — that of a populated shelf at default sizes; at large
//  Dynamic Type the band grows taller when the caption and the tag need the room.
//
//  An empty inventory never reaches this card: it gets the painted empty state instead (#193),
//  which took over the card's « Scanner » and « Rechercher » tags. The tag here leads into the
//  sorting surface on every device, which itself says when Apple Intelligence cannot run — the
//  rule since PRD 0006: a tag never opens anything other than what it names. See
//  docs/wiki/features/0021.
//
//  It is *not* a carousel item, which is why it isn't drawn inside one: it is the
//  alternative to the carousel rather than one card among many. A horizontal, snapping,
//  view-aligned scroll view holding a single card would offer a paging gesture with
//  nowhere to page to, and would keep the empty branch entangled with the layout of the
//  populated one. `ShelvesContent` therefore picks one or the other.
//
//  No "+" glyph: the section header carries the create action (PRD 0003), and a UI symbol
//  floating inside a painted illustration read as pasted on.
//

import SwiftUI

struct ShelfEmptyStateView: View {
    let width: CGFloat
    let onSort: () -> Void

    private var metrics: ShelfCardMetrics { .init(width: width) }

    /// How far the wash extends below the plank, matching `ShelfRowView` so the two cards'
    /// paint ends at the same place.
    private let washBelow: CGFloat = 16
    /// How far the tags' bottom edge sits above the plank's top: close enough to read as
    /// resting on it once the lean lifts one corner.
    private let tagsAbovePlank: CGFloat = 2

    @State private var captionHeight: CGFloat = 0
    @State private var tagHeight: CGFloat = 0

    private var bandHeight: CGFloat {
        max(
            metrics.zoneHeight,
            captionHeight + DesignSystem.Spacing.small.rawValue + tagHeight + tagsAbovePlank
        )
    }

    var body: some View {
        shelfStack
            .padding(.top, metrics.topRoom)
            .frame(width: width)
    }

    private var shelfStack: some View {
        ZStack(alignment: .bottom) {
            Image("ShelfWash")
                .resizable()
                .scaledToFit()
                .frame(width: width)
                .offset(y: washBelow)
                .opacity(0.92)
                .allowsHitTesting(false)
            VStack(spacing: 0) {
                // The band a real shelf's books stand in. It keeps at least its full height,
                // so the plank lands where it does on a populated card.
                VStack(spacing: 0) {
                    ShelfEmptyStateCaption()
                        .fixedSize(horizontal: false, vertical: true)
                        .padding(.horizontal, .small)
                        .frame(width: width)
                        .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { captionHeight = $0 }
                    Spacer(minLength: DesignSystem.Spacing.small.rawValue)
                    sortTag
                        .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { tagHeight = $0 }
                        .padding(.bottom, tagsAbovePlank)
                }
                .frame(width: width, height: bandHeight)
                Image("ShelfPlank")
                    .resizable()
                    .scaledToFit()
                    .frame(width: width)
                    .allowsHitTesting(false)
            }
        }
        .frame(width: width, height: bandHeight + metrics.plankHeight)
    }

    /// Centred on the plank, free to use its full width rather than the books'.
    private var sortTag: some View {
        ShelfActionTag(
            title: "shelf.empty.action.sort.title",
            detail: "shelf.empty.action.sort.detail",
            systemImage: "books.vertical.fill",
            accessibilityIdentifier: AccessibilityID.sort,
            onTap: onSort
        )
        .padding(.horizontal, .small)
        .frame(width: width)
    }
}

private extension ShelfEmptyStateView {
    enum AccessibilityID {
        static let sort: String = "e2e.shelves.empty.sort"
    }
}
