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
struct NetworkActivityFeed {
    static let latestBooksLimit: Int = FriendsCarouselState.limit
    static let recentListsLimit: Int = 4

    let friendsById: [String: User]
    /// My friends' copies, the most recently added first.
    let latestBooks: [InventoryItem]
    /// The lists of my network, the most recently created first.
    let recentLists: [NetworkListEntry]
    let popularity: NetworkPopularity

    private let worksByUri: [String: Work]
    private let editionsByWork: [String: Edition]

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

        self.friendsById = friendsById
        self.latestBooks = latestBooks
        recentLists = networkLists.sorted { $0.list.created > $1.list.created }
        popularity = .init(
            friendItems: latestBooks,
            networkLists: networkLists.map(\.list),
            works: works,
            myUserId: myUserId
        )
        worksByUri = .init(
            works.filter(\.isStillInTheStore).map { ($0.uri, $0) },
            uniquingKeysWith: { first, _ in first }
        )
        editionsByWork = latestBooks.reduce(into: [:]) { result, item in
            guard let edition = item.edition else { return }
            for uri in item.workUris where result[uri] == nil {
                result[uri] = edition
            }
        }
    }

    /// À la une, named, or `nil` when nothing circulates enough.
    func featured(at now: Date) -> ActivityEntity? {
        popularity.featured(at: now).flatMap { work($0, rank: 1) }
    }

    /// The palmarès, named, or nothing under its minimum.
    func podium(_ kind: NetworkPopularityKind) -> [ActivityEntity] {
        let entries: [NetworkPopularityEntry] = popularity.podium(kind)
        return entries.enumerated().compactMap { index, entry in
            switch kind {
            case .works: work(entry, rank: index + 1)
            case .authors: author(entry, rank: index + 1)
            }
        }
    }

    /// The friends who hold the work, the one who added it last first.
    func holders(of entry: NetworkPopularityEntry) -> [User] {
        entry.holderIds.compactMap { friendsById[$0] }
    }

    private func work(
        _ entry: NetworkPopularityEntry,
        rank: Int
    ) -> ActivityEntity? {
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
            edition: edition
        )
    }

    private func author(
        _ entry: NetworkPopularityEntry,
        rank: Int
    ) -> ActivityEntity? {
        let bestWork: Work? = popularity.works
            .lazy
            .compactMap { worksByUri[$0.uri] }
            .first { $0.authors.contains { $0.uri == entry.uri } }
        guard let bestWork, let author = bestWork.authors.first(where: { $0.uri == entry.uri }) else { return nil }

        return .init(
            kind: .authors,
            entry: entry,
            rank: rank,
            title: author.name,
            subtitle: nil,
            imageUrl: author.image,
            edition: editionsByWork[bestWork.uri] ?? bestWork.editions.first
        )
    }
}
