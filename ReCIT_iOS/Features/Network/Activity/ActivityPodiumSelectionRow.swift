//
//  ActivityPodiumSelectionRow.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftUI

/// Under the plank, the place selected: « N° 1 · 5 exemplaires · 4 listes », then its title.
struct ActivityPodiumSelectionRow: View {
    let entity: ActivityEntity

    private var meta: String {
        [
            String(localized: "activity.podium.rank \(entity.rank)"),
            String(localized: "activity.podium.copies \(entity.entry.copyCount)"),
            String(localized: "activity.podium.lists \(entity.entry.listCount)")
        ]
        .joined(separator: " · ")
    }

    var body: some View {
        HStack(spacing: .sMedium) {
            switch entity.kind {
            case .works:
                CellThumbnail(
                    imageUrl: entity.imageUrl,
                    cornerRadius: .minimal,
                    size: .small,
                    shape: .portrait
                )
            case .authors:
                CellThumbnail(
                    imageUrl: entity.imageUrl,
                    cornerRadius: .full,
                    size: .small
                )
            }

            VStack(alignment: .leading, spacing: .xxSmall) {
                Text(verbatim: meta)
                    .textStyle(.caption200)
                    .foregroundStyle(.foregroundSecondary)

                Text(entity.title)
                    .textStyle(.content400Bold)
                    .foregroundStyle(.foregroundDefault)
                    .lineLimit(2)
            }
        }
        .accessibilityElement(children: .combine)
    }
}

#Preview {
    List {
        ActivityPodiumSelectionRow(entity: ActivityEntity.podiumPreview(.works)[0])
    }
}
