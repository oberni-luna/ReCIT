//
//  NetworkActivityFeed.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import Foundation

/// What Activité draws, from what the store holds of my network: my friends' latest copies, the
/// lists of my friends and my groups' members, newest first, and the score of each work and
/// author.
///
/// Built off the main actor by `NetworkActivityBuilder`: reading every copy's edition and works
/// faults thousands of rows, seconds of work on a reader with twenty friends. It leaves the actor
/// as a `digest(at:)`, named by ids.
nonisolated struct NetworkActivityFeed {
    /// As many as « Chez mes amis » shows in Recherche (`FriendsCarouselState.limit`).
    static let latestBooksLimit: Int = 10
    static let recentListsLimit: Int = 4

    /// My friends' copies, the most recently added first.
    let latestBooks: [InventoryItem]
    /// The lists of my network, the most recently created first.
    let recentLists: [NetworkListEntry]
    let popularity: NetworkPopularity

    private let worksByUri: [String: Work]
    private let editionsByWork: [String: Edition]
    /// Each author's best ranked work the store holds.
    private let bestWorkByAuthor: [String: Work]

    /// - Parameters:
    ///   - friends: My friends.
    ///   - groups: The groups I belong to.
    ///   - items: Every copy the store holds, the most recently added first.
    ///   - lists: Every list the store holds.
    ///   - works: Every work the store holds.
    ///   - myUserId: The signed-in reader.
    init(
        friends: [User],
        groups: [ReaderGroup],
        items: [InventoryItem],
        lists: [EntityList],
        works: [Work],
        myUserId: String?
    ) {
        let friendsById: [String: User] = User.byId(friends)
        let latestBooks: [InventoryItem] = items.filter {
            $0.isStillInTheStore && friendsById[$0.ownerId] != nil
        }
        let networkLists: [NetworkListEntry] = ListsTabSections(
            lists: lists,
            myUserId: myUserId,
            friends: friends,
            groups: groups
        ).network
        let popularity: NetworkPopularity = .init(
            friendItems: latestBooks,
            networkLists: networkLists.map(\.list),
            works: works,
            myUserId: myUserId
        )
        let worksByUri: [String: Work] = .init(
            works.filter(\.isStillInTheStore).map { ($0.uri, $0) },
            uniquingKeysWith: { first, _ in first }
        )

        self.latestBooks = latestBooks
        recentLists = networkLists.sorted { $0.list.created > $1.list.created }
        self.popularity = popularity
        self.worksByUri = worksByUri
        bestWorkByAuthor = popularity.works.reduce(into: [:]) { result, entry in
            guard let work = worksByUri[entry.uri] else { return }
            for author in work.authors where result[author.uri] == nil {
                result[author.uri] = work
            }
        }
        editionsByWork = latestBooks.reduce(into: [:]) { result, item in
            guard let edition = item.edition else { return }
            for uri in item.workUris where result[uri] == nil {
                result[uri] = edition
            }
        }
    }

    /// What Activité draws at `now`, by ids.
    func digest(at now: Date) -> NetworkActivityDigest {
        .init(
            featured: featured(at: now),
            featuredInterval: NetworkPopularity.featuredInterval(endingAt: now),
            latestBookIds: latestBooks.prefix(Self.latestBooksLimit).map(\._id),
            hasMoreLatestBooks: latestBooks.count > Self.latestBooksLimit,
            podiumWorks: podium(.works),
            podiumAuthors: podium(.authors),
            recentLists: recentLists.prefix(Self.recentListsLimit).map { entry in
                .init(listId: entry.list._id, owner: entry.owner.digest)
            },
            hasMoreRecentLists: recentLists.count > Self.recentListsLimit
        )
    }

    /// À la une, named, or `nil` when nothing circulates enough.
    func featured(at now: Date) -> NetworkActivityDigest.Entity? {
        popularity.featured(at: now).flatMap { work($0, rank: 1) }
    }

    /// The palmarès, among what the store can name, or nothing under its minimum.
    func podium(_ kind: NetworkPopularityKind) -> [NetworkActivityDigest.Entity] {
        popularity.podium(kind) { entity($0, kind: kind, rank: 1) != nil }
            .enumerated()
            .compactMap { index, entry in entity(entry, kind: kind, rank: index + 1) }
    }

    private func entity(
        _ entry: NetworkPopularityEntry,
        kind: NetworkPopularityKind,
        rank: Int
    ) -> NetworkActivityDigest.Entity? {
        switch kind {
        case .works: work(entry, rank: rank)
        case .authors: author(entry, rank: rank)
        }
    }

    private func work(
        _ entry: NetworkPopularityEntry,
        rank: Int
    ) -> NetworkActivityDigest.Entity? {
        guard let work = worksByUri[entry.uri] else { return nil }
        let edition: Edition? = editionsByWork[entry.uri] ?? work.editions.first
        let authorNames: String = work.authors.map(\.name).formatted(.list(type: .and))
        let subtitle: String? = [work.subtitle, authorNames]
            .compactMap { $0 }
            .first { $0.isEmpty == false }

        return .init(
            kind: .works,
            entry: entry,
            rank: rank,
            title: work.title,
            subtitle: subtitle,
            imageUrl: work.image ?? edition?.image,
            editionUri: edition?.uri
        )
    }

    private func author(
        _ entry: NetworkPopularityEntry,
        rank: Int
    ) -> NetworkActivityDigest.Entity? {
        guard
            let bestWork = bestWorkByAuthor[entry.uri],
            let author = bestWork.authors.first(where: { $0.uri == entry.uri })
        else {
            return nil
        }

        return .init(
            kind: .authors,
            entry: entry,
            rank: rank,
            title: author.name,
            subtitle: nil,
            imageUrl: author.image,
            editionUri: (editionsByWork[bestWork.uri] ?? bestWork.editions.first)?.uri
        )
    }
}
