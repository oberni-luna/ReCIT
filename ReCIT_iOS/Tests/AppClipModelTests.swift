//
//  AppClipModelTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@MainActor
@Suite
struct AppClipModelTests {
    private let api: MockAPIService = AppClipFixture.service()

    private func model(_ service: MockAPIService? = nil) -> AppClipModel {
        .init(reader: .init(apiService: service ?? api))
    }

    private func link(_ path: String) throws -> URL {
        try #require(URL(string: "https://link.exlibris.lunabee.ovh/\(path)"))
    }

    @Test
    func `a book link shows the book, its summary, its authors and its sender`() async throws {
        let model: AppClipModel = model()

        model.open(try link("entity/\(AppClipFixture.editionURI)?from=Camille"))
        #expect(model.state == .loading)
        await model.load()

        #expect(model.state == .loaded(AppClipFixture.book))
        #expect(model.summary == "Un hiver dans un jardin.")
        #expect(model.authors.map(\.name) == ["Ada Exemple"])
        #expect(model.sender?.username == "Camille")
        #expect(model.isFriendRequestWanted)
    }

    @Test
    func `a link without a sender asks for nobody`() async throws {
        let model: AppClipModel = model()

        model.open(try link("entity/\(AppClipFixture.editionURI)"))
        await model.load()

        #expect(model.sender == nil)
        #expect(api.recordedRequests.contains { $0.endpoint.contains("by-usernames") } == false)
    }

    @Test
    func `the book is on screen before its summary is asked for`() async throws {
        let model: AppClipModel = model()
        var stateAtSummary: AppClipState?
        api.onFetch = { endpoint in
            if endpoint.contains("summaries") { stateAtSummary = model.state }
        }

        model.open(try link("entity/\(AppClipFixture.editionURI)"))
        await model.load()

        #expect(stateAtSummary == .loaded(AppClipFixture.book))
    }

    @Test
    func `a summary, authors and a sender that fail leave the book`() async throws {
        let bare: MockAPIService = .init()
        bare.stub("by-uris?uris=\(AppClipFixture.editionURI)", json: AppClipFixture.entities(AppClipFixture.edition))
        let model: AppClipModel = model(bare)

        model.open(try link("entity/\(AppClipFixture.editionURI)?from=Camille"))
        await model.load()

        #expect(model.state == .loaded(AppClipFixture.book))
        #expect(model.summary == nil)
        #expect(model.authors.isEmpty)
        #expect(model.sender == nil)
    }

    @Test
    func `retrying after a failure reads the book again`() async throws {
        let failing: MockAPIService = .init()
        failing.stub("by-uris", error: NetworkError.transport(underlying: URLError(.notConnectedToInternet)))
        let model: AppClipModel = model(failing)

        model.open(try link("entity/\(AppClipFixture.editionURI)"))
        let first: AppClipRequest? = model.request
        await model.load()
        #expect(model.state == .failed(.unreachable))
        #expect(model.webURL?.absoluteString == "https://inventaire.io/entity/\(AppClipFixture.editionURI)")

        failing.restub("by-uris", json: AppClipFixture.entities(AppClipFixture.edition))
        model.retry()
        #expect(model.state == .loading)
        #expect(model.request != first)
        await model.load()
        #expect(model.state == .loaded(AppClipFixture.book))
    }

    @Test
    func `a second link replaces the first, whose late answer is dropped`() async throws {
        let model: AppClipModel = model()
        let second: URL = try link("entity/isbn:9780000000019")
        api.onFetch = { endpoint in
            if endpoint.contains(AppClipFixture.editionURI) { model.open(second) }
        }

        model.open(try link("entity/\(AppClipFixture.editionURI)?from=Camille"))
        await model.load()

        #expect(model.state == .loading)
        #expect(model.request?.link == DeepLink(url: second))
        #expect(model.sender == nil)
    }

    @Test
    func `another link forgets the choice made about the last sender`() async throws {
        let model: AppClipModel = model()
        model.open(try link("entity/\(AppClipFixture.editionURI)?from=Camille"))
        await model.load()
        model.isFriendRequestWanted = false

        model.open(try link("entity/\(AppClipFixture.editionURI)?from=Camille"))
        #expect(model.isFriendRequestWanted == false)
        #expect(model.state == .loaded(AppClipFixture.book))

        model.open(try link("entity/\(AppClipFixture.workURI)?from=Alix"))
        #expect(model.isFriendRequestWanted)
        #expect(model.sender == nil)
        #expect(model.state == .loading)
    }

    @Test(arguments: ["users/camille", "groups/polar", "lists/e5f6a7b8c9d0e1f2a3b4c5d6e7f8a9b0", "about"])
    func `a link to anything but an entity goes to its page on inventaire`(path: String) async throws {
        let model: AppClipModel = model()

        model.open(try link(path))
        await model.load()

        #expect(model.state == .failed(.unsupportedLink))
        #expect(model.webURL?.absoluteString == "https://inventaire.io/\(path)")
        #expect(api.recordedRequests.isEmpty)
    }

    @Test
    func `without a link, the last one opens again`() throws {
        let last: URL = try link("entity/\(AppClipFixture.editionURI)")
        let model: AppClipModel = model()

        model.openWithoutLink(lastLink: last)

        #expect(model.request?.link == DeepLink(url: last))
    }

    @Test
    func `without any link ever, the welcome leads to inventaire`() {
        let model: AppClipModel = model()

        model.openWithoutLink(lastLink: nil)

        #expect(model.state == .welcome)
        #expect(model.webURL?.absoluteString == "https://inventaire.io")
    }

    @Test
    func `a link that has come is not replaced by the last one`() throws {
        let model: AppClipModel = model()
        let current: URL = try link("entity/\(AppClipFixture.editionURI)")
        model.open(current)

        model.openWithoutLink(lastLink: try link("entity/\(AppClipFixture.workURI)"))

        #expect(model.request?.link == DeepLink(url: current))
    }
}
