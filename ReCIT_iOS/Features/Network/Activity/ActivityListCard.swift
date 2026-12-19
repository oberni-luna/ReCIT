//
//  ActivityListCard.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftData
import SwiftUI

/// One list of Listes récentes, on a card of a list's cell: its first covers piled, whose it is
/// and how much it holds, its name, and the start of its description.
struct ActivityListCard: View {
    let entry: NetworkListEntry

    var body: some View {
        if entry.list.isStillInTheStore {
            VStack(alignment: .leading, spacing: .xSmall) {
                ActivityListPile(
                    uris: ListCoverPreview.uris(of: entry.list.elements),
                    type: entry.list.type
                )

                ListRowMetaLine(
                    owner: entry.owner,
                    count: entry.list.type.countLabel(entry.list.elements.count)
                )

                Text(entry.list.name)
                    .textStyle(.content400Bold)
                    .foregroundStyle(.foregroundDefault)
                    .lineLimit(2)

                if entry.list.explanation.isEmpty == false {
                    Text(entry.list.explanation)
                        .textStyle(.content200)
                        .foregroundStyle(.foregroundSecondary)
                        .lineLimit(3)
                }
            }
            .padding(.all, .medium)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .background(
                DesignSystem.Color.backgroundGroupedCell.color,
                in: .rect(cornerRadius: DesignSystem.CornerRadius.listSection)
            )
            .contentShape(.rect)
            .accessibilityElement(children: .combine)
        }
    }
}

#Preview {
    ActivityListCard(
        entry: .init(
            list: .mock(name: "Polars d'hiver", explanation: "Ceux qu'on lit sous la couette."),
            owner: .group(.mock(name: "Club polar"))
        )
    )
    .padding()
    .background(DesignSystem.Color.backgroundDefault.color)
    .modelContainer(for: [Work.self, Author.self], inMemory: true)
    .environment(EntityModel(apiService: APIService(env: .production)))
}
