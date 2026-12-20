//
//  NetworkActivityFeedTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 18/12/2026.
//

import Foundation
import SwiftData
import Testing
@testable import ReCIT_iOS

@MainActor
@Suite(.serialized)
struct NetworkActivityFeedTests {
    private let camille: User = .mock(id: "camille", username: "Camille")
    private let zoe: User = .mock(id: "zoe", username: "Zoé")
    private let polars: ReaderGroup = .mock(
        id: "polars",
        name: "Polars",
        admins: [.mock(user: "me")],
        members: [.mock(user: "zoe")]
    )

    private func work(
        _ uri: String,
        authors: [Author] = [],
        in context: ModelContext
    ) -> Work {
        let work: Work = .init(uri: uri, lastrevid: 1, title: uri)
        context.insert(work)
        work.authors = authors
        return work
    }

    private func copy(
        of works: [Work],
        by ownerId: String,
        daysAgo: Double = 1,
        in context: ModelContext
    ) -> InventoryItem {
        let edition: Edition = .init(uri: "isbn:\(ownerId)-\(works.map(\.uri))", title: "", lang: "fr", authorNames: [])
        context.insert(edition)
        edition.works = works
        let item: InventoryItem = .init(
            _id: "item-\(ownerId)-\(works.map(\.uri))-\(daysAgo)",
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

    private func list(
        _ id: String,
        by creatorId: String,
        citing uris: [String],
        type: EntityListType = .work,
        createdDaysAgo: Double = 1,
        in context: ModelContext
    ) -> EntityList {
        let list: EntityList = .mock(
            id: id,
            created: .now.addingTimeInterval(-createdDaysAgo * 86_400),
            type: type,
            creatorId: creatorId
        )
        context.insert(list)
        list.elements = uris.map {
            .init(_id: "\(id)-\($0)", uri: $0, ordinal: "0", created: .now, itemType: type)
        }
        return list
    }

    private func feed(
        items: [InventoryItem],
        lists: [EntityList] = [],
        works: [Work]
    ) -> NetworkActivityFeed {
        .init(
            friends: [camille],
            groups: [polars],
            items: items,
            lists: lists,
            works: works,
            myUserId: "me"
        )
    }

    @Test
    func `an edition of two works counts for each, and a copy with no work for nothing`() throws {
        let context: ModelContext = try TestStore.makeContext()
        let first: Work = work("wd:first", in: context)
        let second: Work = work("wd:second", in: context)
        let items: [InventoryItem] = [
            copy(of: [first, second], by: "camille", in: context),
            copy(of: [], by: "camille", daysAgo: 2, in: context)
        ]

        let ranking: [NetworkPopularityEntry] = feed(items: items, works: [first, second]).popularity.works

        #expect(Set(ranking.map(\.uri)) == ["wd:first", "wd:second"])
    }

    @Test
    func `nouveautés keep my friends' copies only, newest first`() throws {
        let context: ModelContext = try TestStore.makeContext()
        let lucioles: Work = work("wd:lucioles", in: context)
        let newer: InventoryItem = copy(of: [lucioles], by: "camille", daysAgo: 1, in: context)
        let older: InventoryItem = copy(of: [lucioles], by: "camille", daysAgo: 5, in: context)
        let mine: InventoryItem = copy(of: [lucioles], by: "me", daysAgo: 0, in: context)
        let stranger: InventoryItem = copy(of: [lucioles], by: "stranger", daysAgo: 0, in: context)

        let latest: [InventoryItem] = feed(items: [mine, stranger, newer, older], works: [lucioles]).latestBooks

        #expect(latest.map(\._id) == [newer._id, older._id])
    }

    @Test
    func `only lists of works the store holds are scored, an author's list never`() throws {
        let context: ModelContext = try TestStore.makeContext()
        let faye: Author = .init(uri: "wd:faye", lastrevid: 1, name: "Gaël Faye")
        context.insert(faye)
        let petitPays: Work = work("wd:petit-pays", authors: [faye], in: context)
        let lists: [EntityList] = [
            list("works", by: "camille", citing: ["wd:petit-pays", "wd:unknown"], in: context),
            list("authors", by: "camille", citing: ["wd:faye"], type: .author, in: context)
        ]

        let popularity: NetworkPopularity = feed(items: [], lists: lists, works: [petitPays]).popularity

        #expect(popularity.works.map(\.uri) == ["wd:petit-pays"])
        #expect(popularity.authors.first?.score == 1)
    }

    @Test
    func `the palmarès numbers only the works the store can name, and counts its minimum after`() throws {
        let context: ModelContext = try TestStore.makeContext()
        let gone: Work = work("wd:gone", in: context)
        let first: Work = work("wd:first", in: context)
        let second: Work = work("wd:second", in: context)
        let third: Work = work("wd:third", in: context)
        let items: [InventoryItem] = [
            copy(of: [gone], by: "camille", daysAgo: 1, in: context),
            copy(of: [first], by: "camille", daysAgo: 2, in: context),
            copy(of: [second], by: "camille", daysAgo: 3, in: context),
            copy(of: [third], by: "camille", daysAgo: 4, in: context)
        ]

        let podium: [NetworkActivityDigest.Entity] = feed(items: items, works: [first, second, third]).podium(.works)
        let short: [NetworkActivityDigest.Entity] = feed(items: items, works: [first, second]).podium(.works)

        #expect(podium.map(\.entry.uri) == ["wd:first", "wd:second", "wd:third"])
        #expect(podium.map(\.rank) == [1, 2, 3])
        #expect(short.isEmpty)
    }

    @Test
    func `listes récentes come newest first, a group member's under the group`() throws {
        let context: ModelContext = try TestStore.makeContext()
        context.insert(camille)
        context.insert(zoe)
        let older: EntityList = list("camille", by: "camille", citing: [], createdDaysAgo: 9, in: context)
        let newer: EntityList = list("zoe", by: "zoe", citing: [], createdDaysAgo: 2, in: context)

        let recent: [NetworkListEntry] = feed(items: [], lists: [older, newer], works: []).recentLists

        #expect(recent.map(\.list._id) == ["zoe", "camille"])
        #expect(recent.first?.owner.name == "Polars")
    }
}
