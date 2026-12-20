//
//  NetworkPopularity+Store.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import Foundation

nonisolated extension NetworkPopularity {
    /// The score of what the store holds of my network.
    ///
    /// - Parameters:
    ///   - friendItems: My friends' copies. A copy whose edition names no work counts for nothing.
    ///   - networkLists: My friends' lists and my groups' members'. Only lists of works cite one,
    ///     and only a work the store holds: one it cannot name could not be drawn.
    ///   - works: The works the store holds, for their names and their authors.
    ///   - myUserId: The signed-in reader.
    init(
        friendItems: [InventoryItem],
        networkLists: [EntityList],
        works: [Work],
        myUserId: String?
    ) {
        let copies: [NetworkCopy] = friendItems
            .filter(\.isStillInTheStore)
            .flatMap { item in
                item.workUris.map { .init(workUri: $0, ownerId: item.ownerId, created: item.created) }
            }
        let known: Set<String> = .init(works.filter(\.isStillInTheStore).map(\.uri))
        let citations: [NetworkCitation] = networkLists
            .filter { $0.isStillInTheStore && $0.type == .work }
            .flatMap { list -> [NetworkCitation] in
                guard let creatorId = list.creatorId else { return [] }
                return list.elements
                    .filter { known.contains($0.uri) }
                    .map { .init(workUri: $0.uri, listId: list._id, creatorId: creatorId, created: $0.created) }
            }
        let scored: Set<String> = Set(copies.map(\.workUri)).union(citations.map(\.workUri))
        let authorUrisByWork: [String: [String]] = .init(
            works
                .filter { $0.isStillInTheStore && scored.contains($0.uri) }
                .map { ($0.uri, $0.authors.map(\.uri)) },
            uniquingKeysWith: { first, _ in first }
        )

        self.init(
            copies: copies,
            citations: citations,
            authorUrisByWork: authorUrisByWork,
            myUserId: myUserId
        )
    }
}
