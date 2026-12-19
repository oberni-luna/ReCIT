//
//  ActivityLatestBookCard.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftUI

/// One book of Nouveautés: its cover, its title on two lines at most, then « chez Camille »
/// right under it, the whole card leaning a little, always the same way for the same book.
struct ActivityLatestBookCard: View {
    let item: InventoryItem
    let width: CGFloat

    var body: some View {
        if item.isStillInTheStore, let edition = item.edition {
            VStack(spacing: .xSmall) {
                ShelfCoverView(
                    imageUrl: edition.image,
                    title: edition.title,
                    size: SortGridMetrics.bookCoverSize(width: width),
                    contentMode: .fill
                )
                .frame(width: width, height: SortGridMetrics.bookArtHeight)

                VStack(spacing: .zero) {
                    Text(edition.title)
                        .textStyle(.content300)
                        .foregroundStyle(.foregroundDefault)
                        .lineLimit(2)

                    if let owner = item.owner {
                        Text("activity.latest.owner \(owner.username)")
                            .textStyle(.footnote200)
                            .foregroundStyle(.foregroundSecondary)
                            .lineLimit(1)
                    }
                }
                .multilineTextAlignment(.center)
                .padding(.horizontal, .small)
            }
            .frame(width: width, alignment: .top)
            .rotationEffect(.degrees(DeterministicTilt.degrees(for: item._id, amplitude: Layout.tiltAmplitude)))
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(accessibilityLabel(title: edition.title))
        }
    }

    private func accessibilityLabel(title: String) -> Text {
        if let owner = item.owner {
            Text("inventory.search.friends_section.cover \(title) \(owner.username)")
        } else {
            Text(title)
        }
    }
}

private extension ActivityLatestBookCard {
    enum Layout {
        /// The widest a card leans, either way: twice a paper label's.
        static let tiltAmplitude: Double = 2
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
