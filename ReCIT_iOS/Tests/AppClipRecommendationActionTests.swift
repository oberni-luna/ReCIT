//
//  AppClipRecommendationActionTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@MainActor
@Suite
struct AppClipRecommendationActionTests {
    private static let unreachable: NetworkError = .transport(underlying: URLError(.timedOut))
    private static let sessionGone: NetworkError = .badStatus(code: 401, message: nil)
    private static let friendRequest: String = "POST /api/relations/request"
    private static let confirmation: AppClipConfirmation = .init(
        action: .addToRecommendations,
        bookTitle: AppClipFixture.title
    )

    // MARK: - The list

    @Test
    func `one touch adds the work, then asks the sender`() async throws {
        let fixture: AppClipActionFixture = .init()
        fixture.stubLists(AppClipActionFixture.essays, AppClipActionFixture.recommendations)
        try await fixture.open()

        await fixture.model.perform(.addToRecommendations)

        #expect(
            fixture.calls == [
                "GET /api/user",
                "GET \(AppClipActionFixture.myLists)",
                AppClipActionFixture.addition,
                "GET /api/relations",
                Self.friendRequest
            ]
        )
        #expect(
            fixture.model.progress == .init(
                doneActions: [.addToRecommendations],
                confirmation: Self.confirmation,
                friendRequest: .sent
            )
        )
        #expect(AppClipHandoff.load(fromSuite: fixture.suite)?.hasActed == true)
    }

    @Test
    func `a work already recommended is confirmed all the same`() async throws {
        let fixture: AppClipActionFixture = .init()
        fixture.stubLists(
            AppClipActionFixture.list("reco", named: "Recommandations", holding: [AppClipFixture.workURI])
        )
        try await fixture.open()

        await fixture.model.perform(.addToRecommendations)

        #expect(fixture.calls.contains(AppClipActionFixture.addition) == false)
        #expect(fixture.model.progress.confirmation == Self.confirmation)
    }

    @Test
    func `nothing is created while my lists cannot be read`() async throws {
        let fixture: AppClipActionFixture = .init()
        fixture.api.stub(AppClipActionFixture.myLists, error: Self.unreachable)
        try await fixture.open()

        await fixture.model.perform(.addToRecommendations)

        #expect(fixture.api.sentPayloads.isEmpty)
        #expect(fixture.model.progress == .init(failure: .unreachable))
        #expect(AppClipHandoff.load(fromSuite: fixture.suite)?.hasActed == false)
    }

    @Test
    func `a second touch while the first runs does nothing`() async throws {
        let fixture: AppClipActionFixture = .init()
        fixture.stubLists(AppClipActionFixture.recommendations)
        try await fixture.open()
        fixture.api.holdSend = { index in
            guard index == 0 else { return }
            #expect(fixture.model.progress.runningAction == .addToRecommendations)
            await fixture.model.perform(.addToRecommendations)
            await fixture.model.perform(.addToInventory)
        }

        await fixture.model.perform(.addToRecommendations)

        #expect(fixture.calls.count { $0 == AppClipActionFixture.addition } == 1)
        #expect(fixture.calls.contains("POST /api/items") == false)
    }

    /// The list is created, then either the work's addition fails (`1`) or the creation's own answer
    /// is lost (`0`).
    @Test(arguments: [0, 1])
    func `a list left halfway is found again, not created twice`(lostSend: Int) async throws {
        let fixture: AppClipActionFixture = .init()
        fixture.stubLists()
        try await fixture.open()
        fixture.api.onSend = { index in
            if index == lostSend { throw Self.unreachable }
        }

        await fixture.model.perform(.addToRecommendations)
        #expect(fixture.model.progress == .init(failure: .unreachable))

        fixture.restubLists(AppClipActionFixture.list("created", named: "Recommandations"))
        await fixture.model.perform(.addToRecommendations)

        #expect(fixture.calls.count { $0 == AppClipActionFixture.creation } == 1)
        let added: AddToListDTO = try JSONDecoder().decode(AddToListDTO.self, from: try #require(fixture.api.sentPayloads.dropFirst(lostSend + 1).first))
        #expect(added.id == "created")
        #expect(fixture.model.progress.confirmation == Self.confirmation)
    }

    // MARK: - Two openings at once

    @Test
    func `the recommendations asked for on another link wait for the first ones`() async throws {
        let fixture: AppClipActionFixture = .init()
        fixture.stubLists()
        try await fixture.open()
        var second: Task<Void, Never>?
        fixture.api.holdSend = { index in
            guard index == 0 else { return }
            try await fixture.open("entity/\(AppClipFixture.workURI)")
            second = await fixture.touch(.addToRecommendations)
            #expect(fixture.model.progress.runningAction == .addToRecommendations)
            #expect(fixture.calls.count { $0 == "GET \(AppClipActionFixture.myLists)" } == 1)
            fixture.restubLists(AppClipActionFixture.list("created", named: "Recommandations"))
        }

        await fixture.model.perform(.addToRecommendations)
        await second?.value

        #expect(fixture.calls.count { $0 == AppClipActionFixture.creation } == 1)
        #expect(fixture.model.progress == .init(doneActions: [.addToRecommendations], confirmation: Self.confirmation))
    }

    @Test
    func `the book asked for again on its link opened again is added once`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()
        var second: Task<Void, Never>?
        fixture.api.holdSend = { index in
            guard index == 0 else { return }
            try await fixture.open("entity/\(AppClipFixture.workURI)")
            try await fixture.open()
            second = await fixture.touch(.addToInventory)
            #expect(fixture.model.progress.runningAction == .addToInventory)
            fixture.api.restub(AppClipActionFixture.holds, json: #"{"items":[],"total":1}"#)
        }

        await fixture.model.perform(.addToInventory)
        await second?.value

        #expect(fixture.calls.count { $0 == "POST /api/items" } == 1)
        #expect(fixture.model.progress.doneActions == [.addToInventory])
    }

    @Test(arguments: [true, false])
    func `while an action waits, another link's switch does not decide for it`(isWanted: Bool) async throws {
        let fixture: AppClipActionFixture = .init()
        fixture.stubLists(AppClipActionFixture.recommendations)
        try await fixture.open("entity/\(AppClipFixture.editionURI)")
        var waiting: Task<Void, Never>?
        fixture.api.holdSend = { index in
            guard index == 0 else { return }
            try await fixture.open("entity/\(AppClipFixture.workURI)?from=Camille")
            fixture.clip.isFriendRequestWanted = isWanted
            waiting = await fixture.touch(.addToRecommendations)
            try await fixture.open()
            fixture.clip.isFriendRequestWanted = !isWanted
        }

        await fixture.model.perform(.addToInventory)
        await waiting?.value

        #expect(fixture.calls.contains(AppClipActionFixture.addition))
        #expect(fixture.calls.contains(Self.friendRequest) == isWanted)
    }

    // MARK: - The buttons

    @Test
    func `the recommendations come first, then the inventory`() {
        let progress: AppClipProgress = .init()

        #expect(progress.actions(for: .mock(workURIs: ["wd:Q1"])) == [.addToRecommendations, .addToInventory])
    }

    @Test(arguments: [[], ["wd:Q1", "wd:Q2"]])
    func `an edition without exactly one work only goes to the inventory`(workURIs: [String]) {
        let book: AppClipBook = .mock(workURIs: workURIs)
        let progress: AppClipProgress = .init()

        #expect(progress.actions(for: book) == [.addToInventory])
        #expect(progress.isOpen(to: .addToRecommendations, for: book) == false)
    }

    @Test
    func `each confirmation names the book`() {
        let messages: [String] = AppClipAction.allCases.map { action in
            let confirmation: AppClipConfirmation = .init(action: action, bookTitle: "Le jardin")
            var message: LocalizedStringResource = confirmation.message
            message.locale = .init(identifier: "fr")
            return String(localized: message)
        }

        #expect(
            messages == [
                "«\u{202F}Le jardin\u{202F}» enregistré dans ta liste de recommandations",
                "«\u{202F}Le jardin\u{202F}» ajouté à ton inventaire"
            ]
        )
    }

    // MARK: - The account

    @Test
    func `without a session the action waits for an account, then runs by itself`() async throws {
        let fixture: AppClipActionFixture = .init(isSignedIn: false)
        fixture.stubLists(AppClipActionFixture.recommendations)
        try await fixture.open()

        await fixture.model.perform(.addToRecommendations)
        #expect(fixture.model.progress == .init(accountRequest: .init(action: .addToRecommendations, opensOnSignIn: false)))
        #expect(fixture.calls.isEmpty)

        fixture.authModel.isAuthenticated = true
        await fixture.model.resume()

        #expect(fixture.model.progress.confirmation == Self.confirmation)
    }

    @Test
    func `a session over while the lists are read asks to sign in, once`() async throws {
        let fixture: AppClipActionFixture = .init()
        fixture.api.stub(AppClipActionFixture.myLists, error: Self.sessionGone)
        try await fixture.open()

        await fixture.model.perform(.addToRecommendations)
        #expect(fixture.authModel.isAuthenticated == false)
        #expect(fixture.model.progress == .init(accountRequest: .init(action: .addToRecommendations, opensOnSignIn: true)))

        fixture.authModel.isAuthenticated = true
        await fixture.model.resume()
        #expect(fixture.authModel.isAuthenticated)
        #expect(fixture.model.progress == .init(failure: .unconfirmed))
    }
}
