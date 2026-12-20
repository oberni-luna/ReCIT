//
//  ActivityEntity.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import Foundation

/// A work or an author of Activité, scored and named: what À la une and the palmarès draw.
struct ActivityEntity: Identifiable {
    let kind: NetworkPopularityKind
    let entry: NetworkPopularityEntry
    /// Its place in the palmarès, from 1.
    let rank: Int
    let title: String
    /// A work's subtitle, else its authors; nothing for an author.
    let subtitle: String?
    let imageUrl: String?
    /// The edition whose cover paints the spine: a friend's latest copy of the work, else one
    /// the store holds; for an author, that of their best ranked work.
    let edition: Edition?

    var id: String { entry.uri }

    var destination: NavigationDestination {
        switch kind {
        case .works:
            .book(
                anchor: .bestEditionOfWork(
                    uri: entry.uri,
                    title: title,
                    imageUrl: imageUrl
                )
            )
        case .authors: .author(uri: entry.uri)
        }
    }
}

extension ActivityEntity {
    /// The entity a digest names, painted with the edition its uri names in the main context.
    init(
        _ entity: NetworkActivityDigest.Entity,
        edition: Edition?
    ) {
        self.init(
            kind: entity.kind,
            entry: entity.entry,
            rank: entity.rank,
            title: entity.title,
            subtitle: entity.subtitle,
            imageUrl: entity.imageUrl,
            edition: edition
        )
    }

    static func mock(
        kind: NetworkPopularityKind = .works,
        entry: NetworkPopularityEntry = .init(
            uri: "wd:lucioles",
            holderIds: [],
            copyCount: 1,
            listCount: 0,
            latest: .now
        ),
        rank: Int = 1,
        title: String = "Lucioles",
        subtitle: String? = nil,
        imageUrl: String? = nil,
        edition: Edition? = nil
    ) -> ActivityEntity {
        .init(
            kind: kind,
            entry: entry,
            rank: rank,
            title: title,
            subtitle: subtitle,
            imageUrl: imageUrl,
            edition: edition
        )
    }
}
