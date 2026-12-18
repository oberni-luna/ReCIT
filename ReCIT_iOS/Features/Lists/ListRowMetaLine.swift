//
//  ListRowMetaLine.swift
//  ReCIT_iOS
//
//  The line above a list's name: how many works or authors it holds, and for a list of my
//  network, before that, whom it is shown under — a friend's picture and name, « Léa • 14 œuvres »,
//  or the `person.2` glyph and a group's name, « Polars • 14 œuvres ». Above the name rather than
//  after the count, it reads as whose the list is before what it is called.
//

import SwiftUI

struct ListRowMetaLine: View {
    let owner: NetworkListOwner?
    let count: LocalizedStringResource

    /// The picture sits on the line, at the size of its text.
    @ScaledMetric(relativeTo: .caption) private var avatarSide: CGFloat = 16

    var body: some View {
        HStack(spacing: .xSmall) {
            if let owner {
                HStack(spacing: .xxSmall) {
                    switch owner {
                    case let .friend(friend):
                        AvatarThumbnail(
                            .reader(username: friend.username),
                            imageUrl: friend.avatarURLValue,
                            side: avatarSide
                        )
                    case .group:
                        Image(systemName: "person.2")
                            .frame(width: avatarSide, height: avatarSide)
                            .accessibilityHidden(true)
                    }

                    Text(owner.name)
                        .lineLimit(1)
                }

                Text(verbatim: "•")
                    .accessibilityHidden(true)
            }

            Text(count)
                .lineLimit(1)
        }
        .textStyle(.caption200)
        .foregroundStyle(.foregroundSecondary)
    }
}

#Preview("A friend's list") {
    ListRowMetaLine(
        owner: .friend(.mock(username: "lea")),
        count: EntityListType.work.countLabel(14)
    )
}

#Preview("A group's list") {
    ListRowMetaLine(
        owner: .group(.mock(name: "Polars")),
        count: EntityListType.work.countLabel(14)
    )
}

#Preview("One of mine") {
    ListRowMetaLine(
        owner: nil,
        count: EntityListType.work.countLabel(14)
    )
}
