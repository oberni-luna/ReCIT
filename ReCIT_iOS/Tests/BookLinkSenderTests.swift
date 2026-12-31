//
//  BookLinkSenderTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Testing
@testable import ReCIT_iOS

/// Who sent a book's link, from the link to the Fiche livre it opens.
@MainActor
@Suite
struct BookLinkSenderTests {
    private static let uri: String = "isbn:9782070360024"
    private static let book: NavigationDestination = .book(anchor: .edition(uri: uri))

    @Test
    func `a book opened by a link carries its sender`() throws {
        let edition: NavigationDestination = try #require(.init(linkedISBN: Self.uri))
        let work: NavigationDestination = try #require(.init(linkedEntity: .mock(uri: "wd:Q1", type: "work")))

        #expect(senderUsername(of: edition.sent(by: "ada_l")) == "ada_l")
        #expect(senderUsername(of: work.sent(by: "ada_l")) == "ada_l")
    }

    @Test
    func `an author opened by a link says nothing of its sender`() {
        #expect(NavigationDestination.author(uri: "wd:Q535").sent(by: "ada_l") == .author(uri: "wd:Q535"))
    }

    @Test
    func `the same book opened without a link is another opening and has no sender`() {
        #expect(senderUsername(of: Self.book) == nil)
        #expect(Self.book.sent(by: "ada_l") != Self.book)
        #expect(Self.book.sent(by: "ada_l") != Self.book.sent(by: "grace_h"))
        #expect(Self.book.sent(by: nil) == Self.book)
    }

    @Test
    func `the sender follows the book pushed on Recherche`() throws {
        let router: TabRouter = .init()

        #expect(router.open(Self.book.sent(by: "ada_l"), on: .search, isModalUp: false) == nil)

        let pushed: NavigationDestination = try #require(router.consumePendingLink(for: .search))
        #expect(senderUsername(of: pushed) == "ada_l")
    }

    @Test
    func `the sender follows the book in a link sheet`() {
        let router: TabRouter = .init()

        let sheet: LinkSheetContent? = router.open(Self.book.sent(by: "ada_l"), on: .search, isModalUp: true)

        #expect(sheet == .destination(Self.book.sent(by: "ada_l"), tab: .search))
    }

    @Test
    func `a book link waiting for my user keeps its sender`() {
        let router: TabRouter = .init()
        let link: DeepLink = .entity(uri: Self.uri, from: "ada_l")

        #expect(router.receive(link, isMyUserKnown: false) == nil)

        #expect(router.takeWaitingLink() == link)
    }

    private func senderUsername(of destination: NavigationDestination) -> String? {
        guard case let .book(_, senderUsername) = destination else { return nil }
        return senderUsername
    }
}
