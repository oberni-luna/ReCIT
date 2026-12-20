//
//  NetworkPopularity.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import Foundation

/// How much a work, or an author, circulates in my network: one point per friend who holds the
/// work, whatever their number of copies or editions, and one per network list citing it. An
/// author scores the sum of their works. My copies and my lists never count.
///
/// Pure: the Activité segment hands it plain values read from the store, and draws À la une and
/// the palmarès from what comes back.
nonisolated struct NetworkPopularity: Sendable {
    /// How far back À la une looks.
    static let featuredWindow: TimeInterval = 30 * 24 * 60 * 60
    /// The score under which À la une says nothing.
    static let featuredMinimumScore: Int = 2
    /// The number of ranked entries under which the palmarès says nothing.
    static let podiumMinimumCount: Int = 3
    /// The number of spines on the plank.
    static let podiumLimit: Int = 8

    /// Every work held or cited, all time, best first.
    let works: [NetworkPopularityEntry]
    /// Every author of a work held or cited, all time, best first.
    let authors: [NetworkPopularityEntry]

    private let copies: [NetworkCopy]
    private let citations: [NetworkCitation]

    /// - Parameters:
    ///   - copies: My friends' copies, one per work of their edition.
    ///   - citations: The works of my network's lists.
    ///   - authorUrisByWork: The authors of each work, by work uri. A work missing here gives its
    ///     author nothing.
    ///   - myUserId: The signed-in reader, whose copies and lists are left out.
    init(
        copies: [NetworkCopy],
        citations: [NetworkCitation],
        authorUrisByWork: [String: [String]],
        myUserId: String?
    ) {
        self.copies = copies.filter { $0.ownerId != myUserId }
        self.citations = citations.filter { $0.creatorId != myUserId }
        works = Self.rankWorks(copies: self.copies, citations: self.citations)
        authors = Self.rankAuthors(works: works, authorUrisByWork: authorUrisByWork)
    }

    /// The days À la une counts: the last `featuredWindow`, up to `now`.
    static func featuredInterval(endingAt now: Date) -> DateInterval {
        .init(start: now.addingTimeInterval(-featuredWindow), end: now)
    }

    private static func rankWorks(
        copies: [NetworkCopy],
        citations: [NetworkCitation]
    ) -> [NetworkPopularityEntry] {
        let copiesByWork: [String: [NetworkCopy]] = .init(grouping: copies, by: \.workUri)
        let citationsByWork: [String: [NetworkCitation]] = .init(grouping: citations, by: \.workUri)
        let uris: Set<String> = Set(copiesByWork.keys).union(citationsByWork.keys)

        return ranked(uris.map { uri in
            let workCopies: [NetworkCopy] = copiesByWork[uri] ?? []
            let workCitations: [NetworkCitation] = citationsByWork[uri] ?? []
            let holderIds: [String] = holders(of: workCopies)
            let dates: [Date] = workCopies.map(\.created) + workCitations.map(\.created)
            return .init(
                uri: uri,
                holderIds: holderIds,
                copyCount: holderIds.count,
                listCount: Set(workCitations.map(\.listId)).count,
                latest: dates.max() ?? .distantPast
            )
        })
    }

    private static func rankAuthors(
        works: [NetworkPopularityEntry],
        authorUrisByWork: [String: [String]]
    ) -> [NetworkPopularityEntry] {
        let worksByAuthor: [String: [NetworkPopularityEntry]] = works.reduce(into: [:]) { result, work in
            for authorUri in Set(authorUrisByWork[work.uri] ?? []) {
                result[authorUri, default: []].append(work)
            }
        }

        return ranked(worksByAuthor.map { uri, authorWorks in
            let newestFirst: [NetworkPopularityEntry] = authorWorks.sorted { $0.latest > $1.latest }
            return .init(
                uri: uri,
                holderIds: distinct(newestFirst.flatMap(\.holderIds)),
                copyCount: authorWorks.map(\.copyCount).reduce(0, +),
                listCount: authorWorks.map(\.listCount).reduce(0, +),
                latest: newestFirst.first?.latest ?? .distantPast
            )
        })
    }

    /// Best score first; a tie goes to the most recently added, then to the uri, so the order
    /// never moves between two readings of the same store.
    private static func ranked(_ entries: [NetworkPopularityEntry]) -> [NetworkPopularityEntry] {
        entries.sorted { lhs, rhs in
            if lhs.score != rhs.score { return lhs.score > rhs.score }
            if lhs.latest != rhs.latest { return lhs.latest > rhs.latest }
            return lhs.uri < rhs.uri
        }
    }

    /// Each owner once, the one who added a copy last first.
    private static func holders(of copies: [NetworkCopy]) -> [String] {
        let latestByOwner: [String: Date] = .init(
            copies.map { ($0.ownerId, $0.created) },
            uniquingKeysWith: max
        )
        return latestByOwner
            .sorted { lhs, rhs in
                lhs.value != rhs.value ? lhs.value > rhs.value : lhs.key < rhs.key
            }
            .map(\.key)
    }

    private static func distinct(_ ids: [String]) -> [String] {
        var seen: Set<String> = []
        return ids.filter { seen.insert($0).inserted }
    }

    /// The palmarès: the first `podiumLimit` entries `isShown` keeps, or none under
    /// `podiumMinimumCount`.
    func podium(
        _ kind: NetworkPopularityKind,
        keeping isShown: (NetworkPopularityEntry) -> Bool = { _ in true }
    ) -> [NetworkPopularityEntry] {
        let ranking: [NetworkPopularityEntry] = switch kind {
        case .works: works
        case .authors: authors
        }
        var shown: [NetworkPopularityEntry] = []
        for entry in ranking where isShown(entry) {
            shown.append(entry)
            if shown.count == Self.podiumLimit { break }
        }
        guard shown.count >= Self.podiumMinimumCount else { return [] }
        return shown
    }

    /// À la une: the best work counting only what was added in the last `featuredWindow`, or
    /// `nil` under `featuredMinimumScore`.
    func featured(at now: Date) -> NetworkPopularityEntry? {
        let since: Date = Self.featuredInterval(endingAt: now).start
        let recent: [NetworkPopularityEntry] = Self.rankWorks(
            copies: copies.filter { $0.created >= since },
            citations: citations.filter { $0.created >= since }
        )
        guard let best = recent.first, best.score >= Self.featuredMinimumScore else { return nil }
        return best
    }
}
