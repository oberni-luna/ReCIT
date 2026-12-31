//
//  AppClipBookReaderTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@MainActor
@Suite
struct AppClipBookReaderTests {
    private let api: MockAPIService = AppClipFixture.service()

    private var reader: AppClipBookReader {
        .init(apiService: api)
    }

    private var endpoints: [String] {
        api.recordedRequests.map(\.endpoint)
    }

    @Test
    func `an ISBN link reads its edition in one request`() async throws {
        let book: AppClipBook = try await reader.book(forLinkedURI: AppClipFixture.editionURI)

        #expect(book == AppClipFixture.book)
        #expect(endpoints.count == 1)
        #expect(endpoints.first?.hasPrefix("/api/entities/by-uris?uris=\(AppClipFixture.editionURI)&") == true)
    }

    @Test
    func `an edition without a cover has no cover address`() async throws {
        let bare: MockAPIService = .init()
        bare.stub("by-uris", json: AppClipFixture.entities(#"{"uri":"inv:1","type":"edition","labels":{"mul":"Nu"},"claims":{}}"#))

        let book: AppClipBook = try await AppClipBookReader(apiService: bare).book(forLinkedURI: "inv:1")

        #expect(book.coverURL == nil)
        #expect(book.workURIs.isEmpty)
    }

    @Test
    func `an edition without a title has none, and shows one in the reader's language`() async throws {
        let bare: MockAPIService = .init()
        bare.stub("by-uris", json: AppClipFixture.entities(#"{"uri":"inv:1","type":"edition","labels":{},"claims":{}}"#))

        let book: AppClipBook = try await AppClipBookReader(apiService: bare).book(forLinkedURI: "inv:1")

        #expect(book.title == nil)
        #expect(book.displayTitle == String(localized: "book.untitled"))
        #expect(["Sans titre", "Untitled"].contains(book.displayTitle))
        #expect(AppClipFixture.book.displayTitle == "Le jardin")
    }

    @Test
    func `a work link opens its best edition`() async throws {
        let book: AppClipBook = try await reader.book(forLinkedURI: AppClipFixture.workURI)

        #expect(book == AppClipFixture.book)
        #expect(endpoints.count == 4)
        #expect(endpoints[1].contains("reverse-claims?property=wdt:P629&value=\(AppClipFixture.workURI)"))
    }

    @Test
    func `a work without an edition is an unknown book`() async {
        let bare: MockAPIService = .init()
        bare.stub("by-uris", json: AppClipFixture.entities(AppClipFixture.work))
        bare.stub("reverse-claims", json: #"{"uris":[]}"#)

        await #expect(throws: AppClipFailure.unknownBook) {
            try await AppClipBookReader(apiService: bare).book(forLinkedURI: AppClipFixture.workURI)
        }
    }

    @Test
    func `a person is not a book`() async {
        await #expect(throws: AppClipFailure.unsupportedLink) {
            try await reader.book(forLinkedURI: AppClipFixture.authorURI)
        }
    }

    @Test
    func `a uri inventaire knows nothing under is an unknown book`() async {
        let bare: MockAPIService = .init()
        bare.stub("by-uris", json: #"{"entities":{}}"#)

        await #expect(throws: AppClipFailure.unknownBook) {
            try await AppClipBookReader(apiService: bare).book(forLinkedURI: "isbn:9780000000019")
        }
    }

    @Test(
        arguments: [
            (NetworkError.transport(underlying: URLError(.notConnectedToInternet)), AppClipFailure.unreachable),
            (.badStatus(code: 500, message: nil), .unreachable),
            (.badStatus(code: 429, message: nil), .unreachable),
            (.badStatus(code: 400, message: "invalid isbn"), .unknownBook),
            (.badStatus(code: 404, message: nil), .unknownBook)
        ]
    )
    func `a request that fails says whether asking again may help`(
        error: NetworkError,
        expected: AppClipFailure
    ) async {
        let failing: MockAPIService = .init()
        failing.stub("by-uris", error: error)

        await #expect(throws: expected) {
            try await AppClipBookReader(apiService: failing).book(forLinkedURI: AppClipFixture.editionURI)
        }
        #expect(expected.canRetry == (expected == .unreachable))
    }

    @Test
    func `the summary is the edition's own when it has one`() async {
        #expect(await reader.summary(of: AppClipFixture.book) == "Un hiver dans un jardin.")
        #expect(endpoints.count == 1)
    }

    @Test
    func `the summary falls back on the work's, then on none`() async {
        let bare: MockAPIService = .init()
        bare.stub("summaries?uri=\(AppClipFixture.editionURI)", json: #"{"summaries":[]}"#)

        #expect(await AppClipBookReader(apiService: bare).summary(of: AppClipFixture.book) == nil)

        bare.stub(
            "summaries?uri=\(AppClipFixture.workURI)",
            json: """
            {"summaries":[{"key":"frwiki","name":"Wikipédia","lang":"fr","link":"https://test.local",\
            "sitelink":{"title":"Le jardin","lang":"fr"}}]}
            """
        )
        bare.stub("wp-extract?lang=fr", json: #"{"extract":"Un roman.","url":"https://test.local"}"#)

        #expect(await AppClipBookReader(apiService: bare).summary(of: AppClipFixture.book) == "Un roman.")
    }

    @Test
    func `the authors are those of the work`() async {
        let authors: [AppClipAuthor] = await reader.authors(of: AppClipFixture.book)

        #expect(authors == [.init(uri: AppClipFixture.authorURI, name: "Ada Exemple", imageURL: "https://test.local/img/ada")])
    }

    @Test
    func `authors that cannot be read are none`() async {
        #expect(await AppClipBookReader(apiService: MockAPIService()).authors(of: AppClipFixture.book).isEmpty)
    }

    @Test(arguments: ["camille", "Camille", "CAMILLE"])
    func `the sender is found in any case`(username: String) async {
        let sender: AppClipSender? = await reader.sender(username: username)

        #expect(sender == .init(id: "reader-1", username: "Camille", avatarURL: "https://test.local/img/users/camille"))
    }

    @Test
    func `an unknown sender, or one that cannot be asked for, is none`() async {
        #expect(await reader.sender(username: "personne") == nil)
        #expect(await AppClipBookReader(apiService: MockAPIService()).sender(username: "camille") == nil)
    }
}
