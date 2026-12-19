//
//  NetworkPopularityTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 18/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@Suite
struct NetworkPopularityTests {
    private let now: Date = .init(timeIntervalSince1970: 1_800_000_000)

    private func daysAgo(_ days: Double) -> Date {
        now.addingTimeInterval(-days * 24 * 60 * 60)
    }

    private func copy(
        _ workUri: String,
        by ownerId: String,
        daysAgo days: Double = 1
    ) -> NetworkCopy {
        .init(workUri: workUri, ownerId: ownerId, created: daysAgo(days))
    }

    private func citation(
        _ workUri: String,
        in listId: String,
        by creatorId: String = "lea",
        daysAgo days: Double = 1
    ) -> NetworkCitation {
        .init(workUri: workUri, listId: listId, creatorId: creatorId, created: daysAgo(days))
    }

    private func popularity(
        copies: [NetworkCopy] = [],
        citations: [NetworkCitation] = [],
        authorUrisByWork: [String: [String]] = [:]
    ) -> NetworkPopularity {
        .init(
            copies: copies,
            citations: citations,
            authorUrisByWork: authorUrisByWork,
            myUserId: "me"
        )
    }

    @Test
    func `a friend holding two editions of a work counts one`() throws {
        let ranking: NetworkPopularity = popularity(copies: [
            copy("wd:lucioles", by: "camille"),
            copy("wd:lucioles", by: "camille", daysAgo: 4)
        ])

        let entry: NetworkPopularityEntry = try #require(ranking.works.first)
        #expect(entry.copyCount == 1)
        #expect(entry.holderIds == ["camille"])
        #expect(entry.score == 1)
    }

    @Test
    func `my own copy and my own list count nothing`() {
        let ranking: NetworkPopularity = popularity(
            copies: [copy("wd:lucioles", by: "me")],
            citations: [citation("wd:lucioles", in: "my-list", by: "me")]
        )

        #expect(ranking.works.isEmpty)
    }

    @Test
    func `two lists citing a work count two`() throws {
        let ranking: NetworkPopularity = popularity(citations: [
            citation("wd:lucioles", in: "polars"),
            citation("wd:lucioles", in: "janvier", by: "remi")
        ])

        let entry: NetworkPopularityEntry = try #require(ranking.works.first)
        #expect(entry.listCount == 2)
        #expect(entry.copyCount == 0)
        #expect(entry.score == 2)
    }

    @Test
    func `an author scores the sum of their works`() throws {
        let ranking: NetworkPopularity = popularity(
            copies: [
                copy("wd:petit-pays", by: "camille"),
                copy("wd:petit-pays", by: "remi"),
                copy("wd:jacaranda", by: "camille")
            ],
            citations: [citation("wd:jacaranda", in: "polars")],
            authorUrisByWork: [
                "wd:petit-pays": ["wd:gael-faye"],
                "wd:jacaranda": ["wd:gael-faye"]
            ]
        )

        let author: NetworkPopularityEntry = try #require(ranking.authors.first)
        #expect(author.uri == "wd:gael-faye")
        #expect(author.score == 4)
        #expect(author.copyCount == 3)
        #expect(author.listCount == 1)
        #expect(ranking.authors.count == 1)
    }

    @Test
    func `a tie goes to the most recently added`() {
        let ranking: NetworkPopularity = popularity(copies: [
            copy("wd:older", by: "camille", daysAgo: 10),
            copy("wd:newer", by: "remi", daysAgo: 2)
        ])

        #expect(ranking.works.map(\.uri) == ["wd:newer", "wd:older"])
    }

    @Test
    func `a copy added 31 days ago counts in the palmarès, not in À la une`() throws {
        let ranking: NetworkPopularity = popularity(copies: [
            copy("wd:lucioles", by: "camille", daysAgo: 31),
            copy("wd:lucioles", by: "remi", daysAgo: 31),
            copy("wd:lucioles", by: "ines", daysAgo: 3)
        ])

        let allTime: NetworkPopularityEntry = try #require(ranking.works.first)
        #expect(allTime.score == 3)
        #expect(ranking.featured(at: now) == nil)
    }

    @Test
    func `a friend's copy and a friend's list this week put the work à la une`() throws {
        let ranking: NetworkPopularity = popularity(
            copies: [copy("wd:lucioles", by: "camille", daysAgo: 3)],
            citations: [citation("wd:lucioles", in: "polars", daysAgo: 2)]
        )

        let featured: NetworkPopularityEntry = try #require(ranking.featured(at: now))
        #expect(featured.uri == "wd:lucioles")
        #expect(featured.copyCount == 1)
        #expect(featured.listCount == 1)
    }

    @Test
    func `under two points over the last 30 days, nothing is à la une`() {
        let ranking: NetworkPopularity = popularity(copies: [copy("wd:lucioles", by: "camille")])

        #expect(ranking.featured(at: now) == nil)
    }

    @Test
    func `the palmarès shows from three works and stops at eight`() {
        let two: NetworkPopularity = popularity(copies: [
            copy("wd:a", by: "camille"),
            copy("wd:b", by: "camille")
        ])
        let ten: NetworkPopularity = popularity(copies: (0..<10).map { copy("wd:\($0)", by: "camille") })

        var asked: Int = 0
        let kept: [NetworkPopularityEntry] = ten.podium(.works) { _ in
            asked += 1
            return true
        }

        #expect(two.podium(.works).isEmpty)
        #expect(ten.podium(.works).count == NetworkPopularity.podiumLimit)
        #expect(kept.count == NetworkPopularity.podiumLimit)
        #expect(asked == NetworkPopularity.podiumLimit)
    }

    @Test
    func `holders come the one who added it last first`() throws {
        let ranking: NetworkPopularity = popularity(copies: [
            copy("wd:lucioles", by: "camille", daysAgo: 5),
            copy("wd:lucioles", by: "remi", daysAgo: 1)
        ])

        let entry: NetworkPopularityEntry = try #require(ranking.works.first)
        #expect(entry.holderIds == ["remi", "camille"])
    }
}
