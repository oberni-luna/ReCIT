//
//  NetworkActivityDigest.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/12/2026.
//

import Foundation

/// What Activité draws, worked out off the main actor and named by ids: no `@Model` crosses an
/// actor (ADR 0009). `NetworkActivityContent` reads back, on the main context, the few models
/// these ids name.
///
/// `Codable` because `NetworkActivityDigestCache` keeps the last one on disk, so that a launch
/// draws Activité at once rather than waiting seconds for the builder.
nonisolated struct NetworkActivityDigest: Codable, Equatable, Sendable {
    /// A work or an author of Activité, scored and named.
    struct Entity: Codable, Equatable, Sendable {
        let kind: NetworkPopularityKind
        let entry: NetworkPopularityEntry
        /// Its place in the palmarès, from 1.
        let rank: Int
        let title: String
        /// A work's subtitle, else its authors; nothing for an author.
        let subtitle: String?
        let imageUrl: String?
        /// The uri of the edition whose cover paints the spine.
        let editionUri: String?
    }

    /// A list of my network, and whom it is shown under.
    struct RecentList: Codable, Equatable, Sendable {
        let listId: String
        let owner: ListOwner
    }

    /// Whom a list is shown under.
    enum ListOwner: Codable, Equatable, Sendable {
        /// The friend who made it, by `_id`.
        case friend(String)
        /// The group I share with its maker, by id.
        case group(String)
    }

    /// À la une, or `nil` when nothing circulates enough.
    let featured: Entity?
    /// The days À la une counts.
    let featuredInterval: DateInterval
    /// The `_id`s of my friends' latest copies, the most recently added first, at most
    /// `NetworkActivityFeed.latestBooksLimit`.
    let latestBookIds: [String]
    /// Whether my friends hold more copies than `latestBookIds`.
    let hasMoreLatestBooks: Bool
    let podiumWorks: [Entity]
    let podiumAuthors: [Entity]
    /// The newest lists of my network, at most `NetworkActivityFeed.recentListsLimit`.
    let recentLists: [RecentList]
    /// Whether my network has more lists than `recentLists`.
    let hasMoreRecentLists: Bool
}
