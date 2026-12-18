//
//  ActivityPodiumSpine.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftUI

/// One place of the palmarès: its rank, and the spine painted from the work's cover with the
/// title along it. A tap selects it.
struct ActivityPodiumSpine: View {
    let entity: ActivityEntity
    let size: CGSize
    let isSelected: Bool
    let onSelect: () -> Void

    var body: some View {
        Button(action: onSelect) {
            VStack(spacing: .xSmall) {
                Text(entity.rank, format: .number)
                    .textStyle(.caption200)
                    .foregroundStyle(isSelected ? DesignSystem.Color.foregroundDefault : .foregroundSecondary)

                PaintedBookView(edition: entity.edition, size: size) { ink in
                    ShelfBookTitle(
                        title: entity.title,
                        ink: ink,
                        orientation: .standing,
                        size: size
                    )
                }
            }
        }
        .buttonStyle(.plain)
        .accessibilityLabel(Text("activity.podium.spine \(entity.rank) \(entity.title)"))
        .accessibilityAddTraits(isSelected ? .isSelected : [])
        .accessibilityIdentifier(AccessibilityID.spine)
    }
}

private extension ActivityPodiumSpine {
    enum AccessibilityID {
        static let spine: String = "e2e.activity.podium.spine"
    }
}

#Preview {
    HStack(alignment: .bottom) {
        ForEach(ActivityEntity.podiumPreview(.works).prefix(3)) { entity in
            ActivityPodiumSpine(
                entity: entity,
                size: .init(width: 40, height: 200 - CGFloat(entity.rank) * 30),
                isSelected: entity.rank == 1
            ) { }
        }
    }
}
