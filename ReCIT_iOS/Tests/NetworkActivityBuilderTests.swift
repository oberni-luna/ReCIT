//
//  NetworkActivityBuilderTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 19/12/2026.
//

import Foundation
import SwiftData
import Testing
@testable import ReCIT_iOS

@MainActor
@Suite(.serialized)
struct NetworkActivityBuilderTests {
    private let polars: ReaderGroup = .mock(
        id: "polars",
        name: "Polars",
        admins: [.mock(user: "me")],
        members: [.mock(user: "zoe")]
    )

    private func friend(
        _ id: String,
        in context: ModelContext
    ) -> User {
        let user: User = .mock(id: id, username: id.capitalized)
        user.relation = .friend
        context.insert(user)
        return user
    }

    private func copy(
        of work: Work,
        by ownerId: String,
        daysAgo: Double,
        in context: ModelContext
    ) -> InventoryItem {
        let edition: Edition = .init(uri: "isbn:\(ownerId)-\(work.uri)", title: work.title, lang: "fr", authorNames: [])
        context.insert(edition)
        edition.works = [work]
        let item: InventoryItem = .init(
            _id: "item-\(ownerId)-\(work.uri)",
            _rev: "1",
            transaction: .inventorying,
            visibility: [],
            ownerId: ownerId,
            created: .now.addingTimeInterval(-daysAgo * 86_400),
            updated: nil,
            busy: nil,
            edition: edition
        )
        context.insert(item)
        return item
    }

    private func digest(
        in container: ModelContainer,
        groups: [ReaderGroup] = []
    ) async throws -> NetworkActivityDigest? {
        try await NetworkActivityBuilder.digest(
            in: container,
            groups: groups,
            myUserId: "me",
            at: .now
        )
    }

    @Test
    func `without friends or groups there is nothing to work out`() async throws {
        let container: ModelContainer = try TestStore.makeContainer()
        let context: ModelContext = container.mainContext
        let stranger: User = .mock(id: "stranger")
        context.insert(stranger)
        try context.save()

        #expect(try await digest(in: container) == nil)
    }

    @Test
    func `the digest names my friends' latest copies and À la une, read back on the main context`() async throws {
        let container: ModelContainer = try TestStore.makeContainer()
        let context: ModelContext = container.mainContext
        let camille: User = friend("camille", in: context)
        let remi: User = friend("remi", in: context)
        let lucioles: Work = .init(uri: "wd:lucioles", lastrevid: 1, title: "Lucioles")
        context.insert(lucioles)
        let older: InventoryItem = copy(of: lucioles, by: camille._id, daysAgo: 3, in: context)
        let newer: InventoryItem = copy(of: lucioles, by: remi._id, daysAgo: 1, in: context)
        _ = copy(of: lucioles, by: "me", daysAgo: 0, in: context)
        try context.save()

        let built: NetworkActivityDigest = try #require(try await digest(in: container))
        let content: NetworkActivityContent = try .init(digest: built, groups: [], in: context)

        #expect(built.latestBookIds == [newer._id, older._id])
        #expect(content.latestBooks.map(\._id) == [newer._id, older._id])
        #expect(content.featured?.entry.uri == "wd:lucioles")
        #expect(content.featuredHolders.map(\._id) == ["remi", "camille"])
        #expect(content.featured?.edition?.uri == newer.edition?.uri)
    }

    @Test
    func `a copy gone from the store since the digest is left out`() async throws {
        let container: ModelContainer = try TestStore.makeContainer()
        let context: ModelContext = container.mainContext
        let camille: User = friend("camille", in: context)
        let lucioles: Work = .init(uri: "wd:lucioles", lastrevid: 1, title: "Lucioles")
        context.insert(lucioles)
        let kept: InventoryItem = copy(of: lucioles, by: camille._id, daysAgo: 2, in: context)
        let gone: InventoryItem = copy(of: lucioles, by: "remi", daysAgo: 1, in: context)
        try context.save()

        let built: NetworkActivityDigest = try #require(try await digest(in: container))
        context.delete(gone)
        try context.save()
        let content: NetworkActivityContent = try .init(digest: built, groups: [], in: context)

        #expect(content.latestBooks.map(\._id) == [kept._id])
    }

    @Test
    func `a group member's list is read back under the group`() async throws {
        let container: ModelContainer = try TestStore.makeContainer()
        let context: ModelContext = container.mainContext
        let zoe: User = .mock(id: "zoe", username: "Zoé")
        context.insert(zoe)
        let list: EntityList = .mock(id: "zoe-list", created: .now, type: .work, creatorId: "zoe")
        context.insert(list)
        try context.save()

        let built: NetworkActivityDigest = try #require(try await digest(in: container, groups: [polars]))
        let content: NetworkActivityContent = try .init(digest: built, groups: [polars], in: context)

        #expect(built.recentLists == [.init(listId: "zoe-list", owner: .group("polars"))])
        #expect(content.recentLists.map(\.list._id) == ["zoe-list"])
        #expect(content.recentLists.first?.owner.name == "Polars")
    }
}
