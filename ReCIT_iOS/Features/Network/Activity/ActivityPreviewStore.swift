//
//  ActivityPreviewStore.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftData
import SwiftUI

/// The store Activité is previewed on: me, three friends who added books over the last weeks, a
/// group shared with Zoé, who is not a friend, and a list each from Camille and Zoé.
struct ActivityPreviewStore: PreviewModifier {
    static let myUserId: String = "me"

    private static let books: [Book] = [
        .init(title: "Lucioles", author: "Collectif", owners: ["camille", "remi", "ines"], daysAgo: 2),
        .init(title: "Les Furtifs", author: "Alain Damasio", owners: ["camille", "remi"], daysAgo: 40),
        .init(title: "L'Anomalie", author: "Hervé Le Tellier", owners: ["ines", "remi"], daysAgo: 12),
        .init(title: "La Horde du Contrevent", author: "Alain Damasio", owners: ["remi"], daysAgo: 60),
        .init(title: "Les Années", author: "Annie Ernaux", owners: ["camille"], daysAgo: 5),
        .init(title: "Chanson douce", author: "Leïla Slimani", owners: ["ines"], daysAgo: 8),
        .init(title: "Vernon Subutex", author: "Virginie Despentes", owners: ["camille"], daysAgo: 90),
        .init(title: "Petit Pays", author: "Gaël Faye", owners: ["remi"], daysAgo: 20)
    ]

    static func makeSharedContext() throws -> ModelContainer {
        let container: ModelContainer = try .init(
            for: InventoryItem.self,
            User.self,
            Edition.self,
            Shelf.self,
            EntityList.self,
            EntityListItem.self,
            Author.self,
            Work.self,
            StoredGroup.self,
            configurations: .init(isStoredInMemoryOnly: true)
        )
        let context: ModelContext = container.mainContext

        let readers: [String: User] = Dictionary(
            uniqueKeysWithValues: ["me", "camille", "remi", "ines", "zoe"].map { id in
                let reader: User = .mock(id: id, username: id.capitalized)
                context.insert(reader)
                if ["camille", "remi", "ines"].contains(id) {
                    reader.relation = .friend
                }
                return (id, reader)
            }
        )

        for (index, book) in books.enumerated() {
            insert(book, index: index, readers: readers, into: context)
        }

        context.insert(StoredGroup(group: .mock(
            id: "polar",
            name: "Club polar",
            admins: [.mock(user: myUserId)],
            members: [.mock(user: "zoe")]
        )))
        insertList(id: "camille-list", name: "Polars d'hiver", creatorId: "camille", uris: [0, 2, 5], into: context)
        insertList(id: "zoe-list", name: "Sélection de janvier", creatorId: "zoe", uris: [0, 1, 7], into: context)
        return container
    }

    private static func insert(
        _ book: Book,
        index: Int,
        readers: [String: User],
        into context: ModelContext
    ) {
        let author: Author = .init(uri: "wd:preview-author-\(book.author)", lastrevid: 1, name: book.author)
        let work: Work = .init(uri: "wd:preview-work-\(index)", lastrevid: 1, title: book.title)
        let edition: Edition = .init(uri: "isbn:preview-\(index)", title: book.title, lang: "fr", authorNames: [book.author])
        context.insert(author)
        context.insert(work)
        context.insert(edition)
        work.authors = [author]
        edition.works = [work]

        for (offset, ownerId) in book.owners.enumerated() {
            let item: InventoryItem = .init(
                _id: "preview-item-\(index)-\(ownerId)",
                _rev: "1",
                transaction: .inventorying,
                visibility: [],
                ownerId: ownerId,
                created: .now.addingTimeInterval(-86_400 * (book.daysAgo + Double(offset))),
                updated: nil,
                busy: nil,
                edition: edition
            )
            context.insert(item)
            item.owner = readers[ownerId]
        }
    }

    private static func insertList(
        id: String,
        name: String,
        creatorId: String,
        uris: [Int],
        into context: ModelContext
    ) {
        let list: EntityList = .mock(
            id: id,
            name: name,
            explanation: "Les titres votés pour la rencontre du 9.",
            created: .now.addingTimeInterval(-86_400 * 3),
            creatorId: creatorId
        )
        context.insert(list)
        list.elements = uris.map { index in
            .init(
                _id: "\(id)-\(index)",
                uri: "wd:preview-work-\(index)",
                ordinal: "\(index)",
                created: .now.addingTimeInterval(-86_400 * 3),
                itemType: .work
            )
        }
    }

    /// Activité worked out on the main context, as `NetworkActivityModel` would off it.
    static func state(in context: ModelContext) -> NetworkActivityModel.State {
        guard
            let users = try? context.fetch(FetchDescriptor<User>()),
            let items = try? context.fetch(FetchDescriptor<InventoryItem>(sortBy: [.init(\.created, order: .reverse)])),
            let lists = try? context.fetch(FetchDescriptor<EntityList>()),
            let works = try? context.fetch(FetchDescriptor<Work>())
        else {
            return .loading
        }
        let digest: NetworkActivityDigest = NetworkActivityFeed(
            friends: users.filter { $0.relation == .friend },
            groups: [],
            items: items,
            lists: lists,
            works: works,
            myUserId: myUserId
        )
        .digest(at: .now)
        guard let content = try? NetworkActivityContent(digest: digest, groups: [], in: context) else { return .loading }
        return .ready(content)
    }

    func body(
        content: Content,
        context: ModelContainer
    ) -> some View {
        let apiService: APIService = .init(env: .production)
        let defaults: UserDefaults = .init(suiteName: "ActivityPreviewStore") ?? .standard
        defaults.set(Self.myUserId, forKey: GroupModel.signedInReaderKey)
        let syncStatus: SyncStatusStore = .init(defaults: defaults)
        syncStatus.markCompleted(.community)
        let userModel: UserModel = .init(apiService: apiService)
        let myUserId: String = Self.myUserId
        userModel.myUser = try? context.mainContext
            .fetch(FetchDescriptor<User>(predicate: #Predicate { $0._id == myUserId }))
            .first

        return content
            .modelContainer(context)
            .environment(userModel)
            .environment(GroupModel(apiService: apiService, defaults: defaults))
            .environment(syncStatus)
            .environment(EntityModel(apiService: apiService))
            .environment(TabRouter())
    }
}

private extension ActivityPreviewStore {
    struct Book {
        let title: String
        let author: String
        let owners: [String]
        let daysAgo: Double
    }
}
