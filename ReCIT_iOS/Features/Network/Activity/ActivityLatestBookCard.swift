//
//  ActivityLatestBookCard.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftUI

/// One book of Nouveautés: the card of « Chez mes amis », then « chez Camille ».
struct ActivityLatestBookCard: View {
    let item: InventoryItem
    let width: CGFloat

    var body: some View {
        VStack(spacing: .zero) {
            FriendsCarouselCover(item: item, width: width)

            if item.isStillInTheStore, let owner = item.owner {
                Text("activity.latest.owner \(owner.username)")
                    .textStyle(.caption200)
                    .foregroundStyle(.foregroundSecondary)
                    .lineLimit(1)
                    .frame(width: width)
                    // `FriendsCarouselCover` already reads « …, chez Camille ».
                    .accessibilityHidden(true)
            }
        }
    }
}

#Preview {
    ActivityLatestBookCard(
        item: .init(
            _id: "item",
            _rev: "1",
            transaction: .inventorying,
            visibility: [],
            ownerId: "camille",
            created: .now,
            updated: nil,
            busy: nil,
            edition: .init(uri: "isbn:1", title: "Riche, pourquoi pas toi ?", lang: "fr", authorNames: [])
        ),
        width: 120
    )
}
