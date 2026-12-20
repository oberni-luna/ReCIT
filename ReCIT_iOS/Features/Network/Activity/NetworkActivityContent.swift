//
//  NetworkActivityContent.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/12/2026.
//

import Foundation
import SwiftData

/// What Activité draws, read back on the main context from a `NetworkActivityDigest`: the models
/// its ids name, in its order, and only those still in the store. A handful of rows, so that the
/// main thread never reads the whole network to draw it.
struct NetworkActivityContent {
    let featured: ActivityEntity?
    /// The friends who hold À la une, the one who added it last first.
    let featuredHolders: [User]
    /// The days À la une counts.
    let featuredInterval: DateInterval
    /// My friends' latest copies, the most recently added first.
    let latestBooks: [InventoryItem]
    let hasMoreLatestBooks: Bool
    let podiumWorks: [ActivityEntity]
    let podiumAuthors: [ActivityEntity]
    /// The newest lists of my network.
    let recentLists: [NetworkListEntry]
    let hasMoreRecentLists: Bool

    /// - Parameters:
    ///   - digest: What the builder worked out.
    ///   - groups: The groups I belong to, for the lists shown under one.
    ///   - context: The main context.
    init(
        digest: NetworkActivityDigest,
        groups: [ReaderGroup],
        in context: ModelContext
    ) throws {
        let entities: [NetworkActivityDigest.Entity] = [digest.featured].compactMap { $0 }
            + digest.podiumWorks
            + digest.podiumAuthors
        let editionUris: [String] = entities.compactMap(\.editionUri)
        let userIds: [String] = (digest.featured?.entry.holderIds ?? []) + digest.recentLists.compactMap { list in
            guard case let .friend(id) = list.owner else { return nil }
            return id
        }
        let itemIds: [String] = digest.latestBookIds
        let listIds: [String] = digest.recentLists.map(\.listId)

        let editions: [String: Edition] = try Self.byKey(
            context.fetch(FetchDescriptor<Edition>(predicate: #Predicate { editionUris.contains($0.uri) })),
            \.uri
        )
        let users: [String: User] = try Self.byKey(
            context.fetch(FetchDescriptor<User>(predicate: #Predicate { userIds.contains($0._id) })),
            \._id
        )
        let items: [String: InventoryItem] = try Self.byKey(
            context.fetch(FetchDescriptor<InventoryItem>(predicate: #Predicate { itemIds.contains($0._id) })),
            \._id
        )
        let lists: [String: EntityList] = try Self.byKey(
            context.fetch(FetchDescriptor<EntityList>(predicate: #Predicate { listIds.contains($0._id) })),
            \._id
        )
        let groupsById: [String: ReaderGroup] = .init(groups.map { ($0.id, $0) }) { first, _ in first }
        let entity: (NetworkActivityDigest.Entity) -> ActivityEntity = { entity in
            .init(entity, edition: entity.editionUri.flatMap { editions[$0] })
        }

        featured = digest.featured.map(entity)
        featuredHolders = (digest.featured?.entry.holderIds ?? []).compactMap { users[$0] }
        featuredInterval = digest.featuredInterval
        latestBooks = digest.latestBookIds.compactMap { items[$0] }
        hasMoreLatestBooks = digest.hasMoreLatestBooks
        podiumWorks = digest.podiumWorks.map(entity)
        podiumAuthors = digest.podiumAuthors.map(entity)
        recentLists = digest.recentLists.compactMap { recent in
            let owner: NetworkListOwner? = switch recent.owner {
            case let .friend(id): users[id].map(NetworkListOwner.friend)
            case let .group(id): groupsById[id].map(NetworkListOwner.group)
            }
            guard let list = lists[recent.listId], let owner else { return nil }
            return .init(list: list, owner: owner)
        }
        hasMoreRecentLists = digest.hasMoreRecentLists
    }

    /// The models still in the store, keyed; the first kept when the store holds one twice.
    private static func byKey<Model: PersistentModel>(
        _ models: [Model],
        _ key: KeyPath<Model, String>
    ) -> [String: Model] {
        .init(
            models.filter(\.isStillInTheStore).map { ($0[keyPath: key], $0) },
            uniquingKeysWith: { first, _ in first }
        )
    }
}
