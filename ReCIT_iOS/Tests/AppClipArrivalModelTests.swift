//
//  AppClipArrivalModelTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@MainActor
@Suite
struct AppClipArrivalModelTests {
    private let suite: String = "app-clip-arrival-\(UUID().uuidString)"

    private var leftLink: URL? {
        AppClipHandoff.load(fromSuite: suite)?.link
    }

    @Test
    func `the App Clip's link waits for the end of my first sync, then opens`() throws {
        let link: DeepLink = try leaveLink()
        let model: AppClipArrivalModel = makeModel()
        #expect(model.phase == .waiting)
        #expect(model.link == link)
        #expect(model.hasArrivedWithLink)

        model.stopWaiting(isMyUserKnown: true)

        #expect(model.phase == .opening)
        #expect(leftLink != nil, "nothing is cleared before the book has been asked for")
    }

    @Test
    func `the App Group is emptied once the book has been asked for, and the next launch is normal`() throws {
        let link: DeepLink = try leaveLink()
        let model: AppClipArrivalModel = makeModel()
        model.stopWaiting(isMyUserKnown: true)

        model.didOpen(link)

        #expect(model.phase == .over)
        #expect(model.link == nil)
        #expect(leftLink == nil)
        let nextLaunch: AppClipArrivalModel = makeModel()
        #expect(nextLaunch.phase == .over)
        #expect(nextLaunch.hasArrivedWithLink == false)
    }

    @Test
    func `the book opened once does not clear what came after it`() throws {
        let link: DeepLink = try leaveLink()
        let model: AppClipArrivalModel = makeModel()
        model.didOpen(link)
        try leaveLink("https://link.exlibris.lunabee.ovh/entity/wd:Q191949")

        model.didOpen(link)

        #expect(leftLink != nil)
    }

    @Test
    func `another link opening leaves the App Clip's`() throws {
        try leaveLink()
        let model: AppClipArrivalModel = makeModel()

        model.didOpen(.user(username: "camille"))

        #expect(model.phase == .waiting)
        #expect(leftLink != nil)
    }

    @Test
    func `without my user, the screen goes and the link is kept for the next launch`() throws {
        let link: DeepLink = try leaveLink()
        let model: AppClipArrivalModel = makeModel()

        model.stopWaiting(isMyUserKnown: false)

        #expect(model.phase == .over)
        #expect(model.link == link)
        #expect(makeModel().phase == .waiting)
    }

    @Test
    func `my user read after the screen has gone, the link opens and is cleared`() throws {
        let link: DeepLink = try leaveLink()
        let model: AppClipArrivalModel = makeModel()
        model.stopWaiting(isMyUserKnown: false)

        model.didOpen(link)

        #expect(leftLink == nil)
    }

    @Test
    func `a wait past its limit opens the book`() async throws {
        try leaveLink()
        var waited: [Duration] = []
        let model: AppClipArrivalModel = makeModel { waited.append($0) }

        await model.enforceLimit { true }

        #expect(waited == [.seconds(10)])
        #expect(model.phase == .opening)
    }

    @Test
    func `a wait past its limit without my user leaves the tabs`() async throws {
        try leaveLink()
        let model: AppClipArrivalModel = makeModel()

        await model.enforceLimit { false }

        #expect(model.phase == .over)
        #expect(leftLink != nil)
    }

    @Test
    func `a book that takes too long to find leaves the tabs, and opens later`() async throws {
        let link: DeepLink = try leaveLink()
        let model: AppClipArrivalModel = makeModel()
        model.stopWaiting(isMyUserKnown: true)

        await model.enforceLimit { true }

        #expect(model.phase == .over)
        #expect(leftLink != nil)
        model.didOpen(link)
        #expect(leftLink == nil)
    }

    @Test
    func `the limit of a phase already ended changes nothing`() async throws {
        try leaveLink()
        let holder: Holder = .init()
        let model: AppClipArrivalModel = makeModel { _ in holder.model?.stopWaiting(isMyUserKnown: true) }
        holder.model = model

        await model.enforceLimit { true }

        #expect(model.phase == .opening)
    }

    @Test
    func `a sign-out while waiting keeps the wait for the next session`() async throws {
        let link: DeepLink = try leaveLink()
        let model: AppClipArrivalModel = makeModel { _ in throw CancellationError() }

        await model.enforceLimit { false }

        #expect(model.phase == .waiting)
        #expect(model.link == link)
    }

    @Test
    func `a link opened at the same launch takes the App Clip's place`() throws {
        try leaveLink()
        let model: AppClipArrivalModel = makeModel()
        let router: TabRouter = .init(waitingLink: model.link)
        let received: DeepLink = .user(username: "camille")

        #expect(router.receive(received, canOpenLinks: false) == nil)
        model.receive(received)

        #expect(router.takeWaitingLink() == received)
        #expect(router.takeWaitingLink() == nil)
        #expect(model.phase == .over)
        #expect(leftLink == nil)
    }

    @Test
    func `the App Clip's own link opened again waits like it`() throws {
        let link: DeepLink = try leaveLink()
        let model: AppClipArrivalModel = makeModel()

        model.receive(link)

        #expect(model.phase == .waiting)
        #expect(leftLink != nil)
    }

    @Test
    func `what is no Ex-libris link is cleared at launch`() throws {
        AppClipHandoff(link: try #require(URL(string: "https://example.com/entity/isbn:9780000000002"))).save(inSuite: suite)

        let model: AppClipArrivalModel = makeModel()

        #expect(model.phase == .over)
        #expect(model.link == nil)
        #expect(leftLink == nil)
    }

    @Test
    func `nothing left by an App Clip is a launch as any other`() async {
        let api: MockAPIService = AppClipFixture.service()
        let model: AppClipArrivalModel = makeModel(api: api)

        model.stopWaiting(isMyUserKnown: true)
        await model.enforceLimit { true }
        await model.loadCover()

        #expect(model.phase == .over)
        #expect(model.hasArrivedWithLink == false)
        #expect(api.recordedRequests.isEmpty)
    }

    @Test
    func `the cover shows once its image is there`() async throws {
        try leaveLink()
        var loaded: [URL] = []
        let model: AppClipArrivalModel = makeModel(loadImage: { loaded.append($0) })

        await model.loadCover()

        #expect(model.coverURL?.absoluteString == AppClipFixture.book.coverURL)
        #expect(loaded == [model.coverURL])
    }

    @Test
    func `a cover that cannot be loaded leaves no room for it`() async throws {
        try leaveLink()
        let model: AppClipArrivalModel = makeModel(loadImage: { _ in throw URLError(.notConnectedToInternet) })

        await model.loadCover()

        #expect(model.coverURL == nil)
        #expect(model.phase == .waiting)
    }

    @discardableResult
    private func leaveLink(
        _ address: String = "https://link.exlibris.lunabee.ovh/entity/\(AppClipFixture.editionURI)?from=camille"
    ) throws -> DeepLink {
        let url: URL = try #require(URL(string: address))
        AppClipHandoff(link: url).save(inSuite: suite)
        return try #require(DeepLink(url: url))
    }

    private func makeModel(
        api: MockAPIService? = nil,
        loadImage: @escaping (URL) async throws -> Void = { _ in },
        sleep: @escaping (Duration) async throws -> Void = { _ in }
    ) -> AppClipArrivalModel {
        .init(
            apiService: api ?? AppClipFixture.service(),
            suite: suite,
            loadImage: loadImage,
            sleep: sleep
        )
    }
}

private extension AppClipArrivalModelTests {
    /// Hands the model to the closure it is built with.
    final class Holder {
        var model: AppClipArrivalModel?
    }
}
