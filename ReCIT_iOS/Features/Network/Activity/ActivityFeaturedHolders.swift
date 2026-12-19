//
//  ActivityFeaturedHolders.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftUI

/// Under À la une: up to four of the friends who hold the work, overlapping, then « Chez N ami·es
/// · dans M listes », each half left out when it is zero.
struct ActivityFeaturedHolders: View {
    let holders: [User]
    let copyCount: Int
    let listCount: Int

    @ScaledMetric(relativeTo: .caption) private var avatarSide: CGFloat = 20

    private var summary: String {
        [
            copyCount > 0 ? String(localized: "activity.featured.holders \(copyCount)") : nil,
            listCount > 0 ? String(localized: "activity.featured.lists \(listCount)") : nil
        ]
        .compactMap { $0 }
        .joined(separator: " · ")
    }

    var body: some View {
        HStack(spacing: .small) {
            if holders.isEmpty == false {
                HStack(spacing: -avatarSide / 4) {
                    ForEach(holders.prefix(Layout.avatarLimit)) { holder in
                        AvatarThumbnail(
                            .reader(username: holder.username),
                            imageUrl: holder.avatarURLValue,
                            side: avatarSide
                        )
                    }
                }
                .accessibilityHidden(true)
            }

            Text(verbatim: summary)
                .textStyle(.caption200)
                .foregroundStyle(.foregroundSecondary)
        }
    }
}

private extension ActivityFeaturedHolders {
    enum Layout {
        static let avatarLimit: Int = 4
    }
}

#Preview {
    ActivityFeaturedHolders(
        holders: ["Camille", "Rémi", "Inès", "Léa", "Samir"].map { .mock(id: $0, username: $0) },
        copyCount: 5,
        listCount: 4
    )
}
