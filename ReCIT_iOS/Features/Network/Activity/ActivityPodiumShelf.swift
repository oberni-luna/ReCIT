//
//  ActivityPodiumShelf.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftUI

/// The palmarès' spines standing on the plank of the étagères, one slot for each of the eight
/// places, the tallest for the best score, and a tinted mark under the one selected.
struct ActivityPodiumShelf: View {
    let entities: [ActivityEntity]

    @State private var width: CGFloat = 0

    @Binding var selectedRank: Int

    private var spineWidth: CGFloat {
        let slots: CGFloat = .init(NetworkPopularity.podiumLimit)
        let available: CGFloat = width - Layout.plankInset * 2 - Layout.spacing * (slots - 1)
        return max(0, min(Layout.maxSpineWidth, available / slots))
    }

    private var topScore: Int {
        max(entities.map(\.entry.score).max() ?? 1, 1)
    }

    private var markOffset: CGFloat {
        Layout.plankInset + CGFloat(selectedRank - 1) * (spineWidth + Layout.spacing)
    }

    var body: some View {
        VStack(spacing: .zero) {
            HStack(alignment: .bottom, spacing: Layout.spacing) {
                ForEach(width > 0 ? entities : []) { entity in
                    ActivityPodiumSpine(
                        entity: entity,
                        size: .init(width: spineWidth, height: height(of: entity)),
                        isSelected: entity.rank == selectedRank
                    ) {
                        selectedRank = entity.rank
                    }
                }
            }
            .padding(.horizontal, Layout.plankInset)
            .frame(maxWidth: .infinity, minHeight: Layout.maxSpineHeight, alignment: .bottomLeading)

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
                .animation(.snappy, value: selectedRank)
                .accessibilityHidden(true)
        }
        .onGeometryChange(for: CGFloat.self) { proxy in
            proxy.size.width
        } action: { newWidth in
            width = newWidth
        }
    }

    /// From the shortest spine for a score of nothing to the tallest for the best.
    private func height(of entity: ActivityEntity) -> CGFloat {
        let share: CGFloat = .init(entity.entry.score) / .init(topScore)
        return Layout.minSpineHeight + (Layout.maxSpineHeight - Layout.minSpineHeight) * share
    }
}

private extension ActivityPodiumShelf {
    enum Layout {
        static let spacing: CGFloat = 4
        static let plankInset: CGFloat = 8
        static let maxSpineWidth: CGFloat = 48
        static let minSpineHeight: CGFloat = 72
        static let maxSpineHeight: CGFloat = 200
        static let markHeight: CGFloat = 3
    }
}

#Preview {
    @Previewable @State var selectedRank: Int = 1
    ActivityPodiumShelf(
        entities: ActivityEntity.podiumPreview(.works),
        selectedRank: $selectedRank
    )
    .padding()
}
