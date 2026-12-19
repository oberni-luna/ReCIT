//
//  ActivityPodiumShelf.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftUI

/// The palmarès' spines standing on the plank as on the Inventaire's étagères — the same card
/// metrics, the books sunk into the plank by the same offset —, one slot for each of the eight
/// places, the tallest for the best score, and a tinted mark under the one selected.
///
/// Touches go through the étagères' press recognizer (ADR 0006): a short tap selects the book
/// under the finger, or opens it when it is already the one selected; a hold arms a scrub, and
/// sliding then moves the selection book by book until the finger lifts, the page held still
/// meanwhile. A swipe that starts without the hold still scrolls the page.
struct ActivityPodiumShelf: View {
    let entities: [ActivityEntity]
    /// A tap on the book already selected.
    let onOpen: (ActivityEntity) -> Void

    @State private var width: CGFloat = 0
    /// Where the finger landed.
    @State private var pressedLocation: CGPoint?
    /// How far down the spines stand, their ranks above them.
    @State private var spinesHeight: CGFloat = 0
    @State private var isScrubbing: Bool = false

    @Binding var selectedRank: Int

    private var metrics: ShelfCardMetrics { .init(width: width) }

    private var spineWidth: CGFloat {
        let slots: CGFloat = .init(NetworkPopularity.podiumLimit)
        let available: CGFloat = metrics.booksWidth - ShelfBooksLayout.spacing * (slots - 1)
        return max(0, min(Layout.maxSpineWidth, available / slots))
    }

    private var topScore: Int {
        max(entities.map(\.entry.score).max() ?? 1, 1)
    }

    private var markOffset: CGFloat {
        ShelfCardMetrics.horizontalMargin + CGFloat(selectedRank - 1) * (spineWidth + ShelfBooksLayout.spacing)
    }

    var body: some View {
        VStack(spacing: .zero) {
            HStack(alignment: .bottom, spacing: ShelfBooksLayout.spacing) {
                ForEach(width > 0 ? entities : []) { entity in
                    ActivityPodiumSpine(
                        entity: entity,
                        size: .init(width: spineWidth, height: height(of: entity)),
                        isSelected: entity.rank == selectedRank
                    ) {
                        tap(entity.rank)
                    }
                }
            }
            .padding(.horizontal, ShelfCardMetrics.horizontalMargin)
            .padding(.top, metrics.topRoom)
            .frame(maxWidth: .infinity, alignment: .bottomLeading)
            .onGeometryChange(for: CGFloat.self) { proxy in
                proxy.size.height
            } action: { newHeight in
                spinesHeight = newHeight
            }
            .offset(y: ShelfBooksView.booksOffset)
            .zIndex(1)

            Image("ShelfPlank")
                .resizable()
                .scaledToFit()
                .frame(maxWidth: .infinity)
                .allowsHitTesting(false)
                .accessibilityHidden(true)

            Capsule()
                .fill(DesignSystem.Color.foregroundTinted.color)
                .frame(width: spineWidth, height: Layout.markHeight)
                .offset(x: markOffset)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.top, .xSmall)
                .accessibilityHidden(true)
        }
        .onGeometryChange(for: CGFloat.self) { proxy in
            proxy.size.width
        } action: { newWidth in
            width = newWidth
        }
        .overlay {
            ShelfPressGestureView(
                onPressBegan: { pressedLocation = $0 },
                onFocusing: { },
                onArmed: {
                    isScrubbing = true
                    select(pressedLocation.flatMap(rank(at:)))
                },
                onMoved: { select(rank(at: $0)) },
                onEnded: { isScrubbing = false },
                onCancelled: { reason in
                    isScrubbing = false
                    if reason == .lifted { tap(pressedLocation.flatMap(standingRank(at:))) }
                }
            )
            .accessibilityHidden(true)
        }
        .sensoryFeedback(.selection, trigger: selectedRank)
        .sensoryFeedback(trigger: isScrubbing) { _, isScrubbing in
            isScrubbing ? .impact(weight: .medium) : nil
        }
        .preference(key: ActivityShelfScrubbingKey.self, value: isScrubbing)
    }

    /// From the shortest spine for a score of nothing to the tallest for the best, the tallest
    /// filling the band the étagère's books stand in.
    private func height(of entity: ActivityEntity) -> CGFloat {
        let share: CGFloat = .init(entity.entry.score) / .init(topScore)
        let minimum: CGFloat = metrics.zoneHeight * Layout.minimumHeightShare
        return minimum + (metrics.zoneHeight - minimum) * share
    }

    /// The place whose slot is under `location`, the nearest end past either side.
    private func rank(at location: CGPoint) -> Int? {
        guard let slot = slot(at: location) else { return nil }
        return min(max(slot, 0), entities.count - 1) + 1
    }

    /// The place whose spine stands under `location`, none beside the spines or under the plank.
    private func standingRank(at location: CGPoint) -> Int? {
        guard
            let slot = slot(at: location),
            entities.indices.contains(slot),
            location.y <= spinesHeight + ShelfBooksView.booksOffset
        else {
            return nil
        }
        return slot + 1
    }

    private func slot(at location: CGPoint) -> Int? {
        guard entities.isEmpty == false, spineWidth > 0 else { return nil }
        let slot: CGFloat = (location.x - ShelfCardMetrics.horizontalMargin) / (spineWidth + ShelfBooksLayout.spacing)
        return Int(slot.rounded(.down))
    }

    private func tap(_ rank: Int?) {
        if rank == selectedRank, let entity = entities.first(where: { $0.rank == rank }) {
            onOpen(entity)
        } else {
            select(rank)
        }
    }

    private func select(_ rank: Int?) {
        guard let rank, rank != selectedRank else { return }
        withAnimation(.spring(duration: Layout.selectionDuration, bounce: Layout.selectionBounce)) {
            selectedRank = rank
        }
    }
}

private extension ActivityPodiumShelf {
    enum Layout {
        static let maxSpineWidth: CGFloat = 40
        static let minimumHeightShare: CGFloat = 0.4
        static let markHeight: CGFloat = 3
        static let selectionDuration: TimeInterval = 0.3
        static let selectionBounce: Double = 0.35
    }
}

#Preview {
    @Previewable @State var selectedRank: Int = 1
    ActivityPodiumShelf(
        entities: ActivityEntity.podiumPreview(.works),
        onOpen: { _ in },
        selectedRank: $selectedRank
    )
    .padding()
}
