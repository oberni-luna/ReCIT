//
//  NetworkActivityDigestCacheTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 21/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

struct NetworkActivityDigestCacheTests {
    private let cache: NetworkActivityDigestCache = .init(
        fileURL: URL.temporaryDirectory.appending(path: "network-activity-digest-\(UUID().uuidString).json")
    )

    private let digest: NetworkActivityDigest = {
        let entry: NetworkPopularityEntry = .init(
            uri: "wd:Q123",
            holderIds: ["zoe", "leo"],
            copyCount: 2,
            listCount: 1,
            latest: .init(timeIntervalSinceReferenceDate: 800_000_000)
        )
        let work: NetworkActivityDigest.Entity = .init(
            kind: .works,
            entry: entry,
            rank: 1,
            title: "Les Vagues",
            subtitle: "Virginia Woolf",
            imageUrl: "/img/entities/cover.jpg",
            editionUri: "isbn:9782070368099"
        )
        return .init(
            featured: work,
            featuredInterval: .init(
                start: .init(timeIntervalSinceReferenceDate: 797_000_000),
                duration: 30 * 24 * 3600
            ),
            latestBookIds: ["item-1", "item-2"],
            hasMoreLatestBooks: true,
            podiumWorks: [work],
            podiumAuthors: [],
            recentLists: [
                .init(listId: "list-1", owner: .friend("zoe")),
                .init(listId: "list-2", owner: .group("polars"))
            ],
            hasMoreRecentLists: false
        )
    }()

    @Test
    func `reads back the digest it kept`() async {
        await cache.save(digest, for: "me")

        #expect(await cache.digest(for: "me") == digest)
        await cache.clear()
    }

    @Test
    func `keeps nothing for another reader`() async {
        await cache.save(digest, for: "me")

        #expect(await cache.digest(for: "someone-else") == nil)
        await cache.clear()
    }

    @Test
    func `forgets the digest once cleared`() async {
        await cache.save(digest, for: "me")
        await cache.clear()

        #expect(await cache.digest(for: "me") == nil)
    }

    @Test
    func `reads nothing when nothing was kept`() async {
        #expect(await cache.digest(for: "me") == nil)
    }
}
