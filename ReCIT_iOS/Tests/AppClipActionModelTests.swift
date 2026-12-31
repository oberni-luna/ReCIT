//
//  AppClipActionModelTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@MainActor
@Suite
struct AppClipActionModelTests {
    private static let unreachable: NetworkError = .transport(underlying: URLError(.timedOut))
    private static let sessionGone: NetworkError = .badStatus(code: 401, message: nil)
    private static let addition: [String] = ["GET /api/user", "GET /api/items/by-user-and-entities", "POST /api/items"]
    private static let confirmation: AppClipConfirmation = .init(
        action: .addToInventory,
        bookTitle: AppClipFixture.title
    )

    // MARK: - The book

    @Test
    func `a signed-in reader adds the book, then asks its sender`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()

        await fixture.model.perform(.addToInventory)

        #expect(fixture.calls == Self.addition + ["GET /api/relations", "POST /api/relations/request"])
        #expect(fixture.model.progress == .init(doneActions: [.addToInventory], confirmation: Self.confirmation, friendRequest: .sent))
        #expect(fixture.model.progress.offersFriendRequest == false)
        #expect(fixture.model.progress.isFriendRequestWaiting)
    }

    @Test
    func `the copy is mine, of the edition, inventoried and seen by friends`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()

        await fixture.model.perform(.addToInventory)

        let holds: String = try #require(fixture.api.recordedRequests.map(\.endpoint).first { $0.contains(AppClipActionFixture.holds) })
        #expect(holds == "/api/items/by-user-and-entities?user=me&uris=\(AppClipFixture.editionURI)&limit=1")
        let item: NewItemDTO = try JSONDecoder().decode(NewItemDTO.self, from: try #require(fixture.api.sentPayloads.first))
        #expect(item.entity == AppClipFixture.editionURI)
        #expect(item.transaction == "inventorying")
        #expect(item.visibility == ["friends"])
        #expect(item.shelves.isEmpty)
    }

    @Test
    func `a book already held is confirmed without a second copy`() async throws {
        let fixture: AppClipActionFixture = .init(copies: 1)
        try await fixture.open()

        await fixture.model.perform(.addToInventory)

        #expect(fixture.calls.contains("POST /api/items") == false)
        #expect(fixture.model.progress.confirmation == Self.confirmation)
        #expect(fixture.model.progress.friendRequest == .sent)
    }

    @Test
    func `nothing is added while my copies cannot be read`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()
        fixture.api.onFetch = { endpoint in
            if endpoint.contains(AppClipActionFixture.holds) {
                fixture.api.restub(AppClipActionFixture.holds, json: "{}")
            }
        }

        await fixture.model.perform(.addToInventory)

        #expect(fixture.api.sentPayloads.isEmpty)
        #expect(fixture.model.progress == .init(failure: .unconfirmed))
        #expect(fixture.model.progress.offersFriendRequest)
    }

    @Test
    func `a lost answer says so, and trying again looks for the copy first`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()
        fixture.api.onSend = { _ in throw Self.unreachable }

        await fixture.model.perform(.addToInventory)
        #expect(fixture.model.progress == .init(failure: .unreachable))
        #expect(fixture.model.progress.isOpen(to: .addToInventory, for: try #require(fixture.clip.book)))
        #expect(AppClipHandoff.load(fromSuite: fixture.suite)?.hasActed == false)

        fixture.api.onSend = nil
        fixture.api.restub(AppClipActionFixture.holds, json: #"{"items":[],"total":1}"#)
        await fixture.model.perform(.addToInventory)

        #expect(fixture.calls.count { $0 == "POST /api/items" } == 1)
        #expect(fixture.model.progress == .init(doneActions: [.addToInventory], confirmation: Self.confirmation, friendRequest: .sent))
    }

    @Test
    func `a second touch while the first runs does nothing`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()
        fixture.api.holdSend = { index in
            guard index == 0 else { return }
            #expect(fixture.model.progress.runningAction == .addToInventory)
            await fixture.model.perform(.addToInventory)
        }

        await fixture.model.perform(.addToInventory)

        #expect(fixture.calls.count { $0 == "POST /api/items" } == 1)
        #expect(fixture.calls.count { $0 == "GET /api/user" } == 1)
        #expect(fixture.model.progress.runningAction == nil)
    }

    @Test
    func `the book added, only the inventory is done with`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()
        await fixture.model.perform(.addToInventory)
        let calls: [String] = fixture.calls
        let progress: AppClipProgress = fixture.model.progress

        await fixture.model.perform(.addToInventory)

        #expect(fixture.calls == calls)
        #expect(fixture.model.progress == progress)
        #expect(progress.actions(for: try #require(fixture.clip.book)) == [.addToRecommendations])
    }

    @Test
    func `the confirmation read, the action stays done`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()
        await fixture.model.perform(.addToInventory)

        fixture.model.dismissConfirmation()

        #expect(fixture.model.progress == .init(doneActions: [.addToInventory], friendRequest: .sent))
    }

    // MARK: - The friend request

    @Test(
        arguments: [
            (AppClipActionFixture.relations(otherRequested: ["reader-1"]), ["POST /api/relations/accept"], AppClipFriendRequestOutcome.accepted),
            (AppClipActionFixture.relations(friends: ["reader-1"]), [], .unneeded),
            (AppClipActionFixture.relations(userRequested: ["reader-1"]), [], .alreadySent)
        ]
    )
    func `the request follows where the two readers stand`(
        relations: String,
        writes: [String],
        outcome: AppClipFriendRequestOutcome
    ) async throws {
        let fixture: AppClipActionFixture = .init(relations: relations)
        try await fixture.open()

        await fixture.model.perform(.addToInventory)

        #expect(fixture.calls.filter { $0.hasPrefix("POST /api/relations") } == writes)
        #expect(fixture.model.progress.friendRequest == outcome)
    }

    @Test
    func `the request names the sender`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()

        await fixture.model.perform(.addToInventory)

        let payload: RelationActionPayload = try JSONDecoder().decode(
            RelationActionPayload.self,
            from: try #require(fixture.api.sentPayloads.last)
        )
        #expect(payload.user == "reader-1")
    }

    @Test
    func `the switch turned off asks nobody`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()
        fixture.clip.isFriendRequestWanted = false

        await fixture.model.perform(.addToInventory)

        #expect(fixture.calls == Self.addition)
        #expect(fixture.model.progress == .init(doneActions: [.addToInventory], confirmation: Self.confirmation))
    }

    @Test(arguments: [true, false])
    func `the switch turned during the add is obeyed`(isWanted: Bool) async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()
        fixture.clip.isFriendRequestWanted = !isWanted
        fixture.api.holdSend = { index in
            if index == 0 { fixture.clip.isFriendRequestWanted = isWanted }
        }

        await fixture.model.perform(.addToInventory)

        #expect(fixture.calls.contains("POST /api/relations/request") == isWanted)
        #expect(fixture.model.progress.friendRequest == (isWanted ? .sent : nil))
    }

    @Test(arguments: [true, false])
    func `another link's switch does not decide for the first one`(isWanted: Bool) async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()
        fixture.clip.isFriendRequestWanted = isWanted
        fixture.api.holdSend = { index in
            guard index == 0 else { return }
            try await fixture.open("entity/\(AppClipFixture.workURI)?from=Camille")
            fixture.clip.isFriendRequestWanted = !isWanted
        }

        await fixture.model.perform(.addToInventory)

        #expect(fixture.calls.contains("POST /api/relations/request") == isWanted)
    }

    @Test
    func `a link without a sender asks nobody`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open("entity/\(AppClipFixture.editionURI)")

        await fixture.model.perform(.addToInventory)

        #expect(fixture.calls == Self.addition)
    }

    @Test
    func `my own link asks nobody`() async throws {
        let fixture: AppClipActionFixture = .init()
        fixture.api.restub("/api/user", json: #"{"_id":"reader-1","username":"Camille"}"#)
        try await fixture.open()

        await fixture.model.perform(.addToInventory)

        #expect(fixture.calls == Self.addition)
        #expect(fixture.model.progress.friendRequest == .unneeded)
    }

    @Test
    func `a refused request leaves the book confirmed, alone`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()
        fixture.api.onSend = { index in
            if index == 1 { throw NetworkError.badStatus(code: 500, message: nil) }
        }

        await fixture.model.perform(.addToInventory)

        #expect(fixture.model.progress == .init(doneActions: [.addToInventory], confirmation: Self.confirmation))
    }

    // MARK: - The account

    @Test
    func `without a session the action waits for an account, then runs by itself`() async throws {
        let fixture: AppClipActionFixture = .init(isSignedIn: false)
        try await fixture.open()

        await fixture.model.perform(.addToInventory)
        #expect(fixture.model.progress.accountRequest == .init(action: .addToInventory, opensOnSignIn: false))
        #expect(fixture.calls.isEmpty)

        fixture.authModel.isAuthenticated = true
        await fixture.model.resume()

        #expect(fixture.model.progress == .init(doneActions: [.addToInventory], confirmation: Self.confirmation, friendRequest: .sent))
    }

    @Test
    func `closing the account screen gives the action up`() async throws {
        let fixture: AppClipActionFixture = .init(isSignedIn: false)
        try await fixture.open()
        await fixture.model.perform(.addToInventory)

        fixture.model.dismissAccountRequest()
        fixture.authModel.isAuthenticated = true
        await fixture.model.resume()

        #expect(fixture.model.progress == .init())
        #expect(fixture.calls.isEmpty)
    }

    @Test
    func `a session that is over is forgotten, and asked for once`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()
        fixture.api.onSend = { _ in throw Self.sessionGone }

        await fixture.model.perform(.addToInventory)
        #expect(fixture.authModel.isAuthenticated == false)
        #expect(fixture.model.progress == .init(accountRequest: .init(action: .addToInventory, opensOnSignIn: true)))

        fixture.authModel.isAuthenticated = true
        await fixture.model.resume()
        #expect(fixture.authModel.isAuthenticated)
        #expect(fixture.model.progress == .init(failure: .unconfirmed))
    }

    // MARK: - Another link

    @Test
    func `another link starts afresh, and keeps the session`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()
        await fixture.model.perform(.addToInventory)

        try await fixture.open("entity/\(AppClipFixture.workURI)?from=Camille")

        #expect(fixture.model.progress == .init())
        #expect(fixture.model.progress.isOpen(to: .addToInventory, for: try #require(fixture.clip.book)))
        #expect(fixture.authModel.isAuthenticated)
        #expect(AppClipHandoff.load(fromSuite: fixture.suite)?.hasActed == false)
    }

    @Test
    func `the same link opened again once done may be acted on again`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()
        await fixture.model.perform(.addToInventory)

        try await fixture.open()

        #expect(fixture.model.progress == .init())
        #expect(fixture.model.progress.isOpen(to: .addToInventory, for: try #require(fixture.clip.book)))
    }

    @Test
    func `an answer that comes after another link is not shown on it`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()
        fixture.api.holdSend = { index in
            if index == 0 { try await fixture.open("entity/\(AppClipFixture.workURI)") }
        }

        await fixture.model.perform(.addToInventory)

        #expect(fixture.model.progress == .init())
        #expect(AppClipHandoff.load(fromSuite: fixture.suite)?.hasActed == false)
    }

    @Test
    func `the same link opened again after another is a new opening`() async throws {
        let fixture: AppClipActionFixture = .init(isSignedIn: false)
        try await fixture.open()
        await fixture.model.perform(.addToInventory)

        try await fixture.open("groups/polar")
        #expect(fixture.model.progress == .init())
        try await fixture.open()

        #expect(fixture.model.progress == .init())
    }

    // MARK: - The App Group

    @Test
    func `the action done is left for the app`() async throws {
        let fixture: AppClipActionFixture = .init()
        try await fixture.open()
        #expect(AppClipHandoff.load(fromSuite: fixture.suite)?.hasActed == false)

        await fixture.model.perform(.addToInventory)

        #expect(AppClipHandoff.load(fromSuite: fixture.suite)?.hasActed == true)
    }
}
