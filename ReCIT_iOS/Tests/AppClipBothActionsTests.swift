//
//  AppClipBothActionsTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@MainActor
@Suite
struct AppClipBothActionsTests {
    private static let friendRequest: String = "POST /api/relations/request"
    private static let refusal: NetworkError = .badStatus(code: 500, message: nil)

    @Test
    func `the inventory then the recommendations, and one friend request`() async throws {
        let fixture: AppClipActionFixture = .init()
        fixture.stubLists(AppClipActionFixture.recommendations)
        try await fixture.open()

        await fixture.model.perform(.addToInventory)
        #expect(fixture.model.progress.confirmedFriendRequest == .sent)
        await fixture.model.perform(.addToRecommendations)

        try expectBothDone(in: fixture, lastAction: .addToRecommendations)
    }

    @Test
    func `the recommendations then the inventory, and one friend request`() async throws {
        let fixture: AppClipActionFixture = .init()
        fixture.stubLists(AppClipActionFixture.recommendations)
        try await fixture.open()

        await fixture.model.perform(.addToRecommendations)
        #expect(fixture.model.progress.confirmedFriendRequest == .sent)
        await fixture.model.perform(.addToInventory)

        try expectBothDone(in: fixture, lastAction: .addToInventory)
    }

    @Test
    func `both done, nothing is left to do`() async throws {
        let fixture: AppClipActionFixture = .init()
        fixture.stubLists(AppClipActionFixture.recommendations)
        try await fixture.open()
        await fixture.model.perform(.addToInventory)
        await fixture.model.perform(.addToRecommendations)
        let calls: [String] = fixture.calls
        let progress: AppClipProgress = fixture.model.progress
        let book: AppClipBook = try #require(fixture.clip.book)

        await fixture.model.perform(.addToInventory)
        await fixture.model.perform(.addToRecommendations)

        #expect(fixture.calls == calls)
        #expect(fixture.model.progress == progress)
        #expect(progress.isSettled(for: book) == false)
        fixture.model.dismissConfirmation()
        #expect(fixture.model.progress.isSettled(for: book))
    }

    @Test
    func `the second action refused says why, and keeps its button`() async throws {
        let fixture: AppClipActionFixture = .init()
        fixture.stubLists(AppClipActionFixture.recommendations)
        try await fixture.open()
        await fixture.model.perform(.addToRecommendations)
        fixture.api.onSend = { _ in throw Self.refusal }

        await fixture.model.perform(.addToInventory)

        let progress: AppClipProgress = fixture.model.progress
        #expect(progress.failure != nil)
        #expect(progress.confirmation == nil)
        #expect(progress.doneActions == [.addToRecommendations])
        #expect(progress.actions(for: try #require(fixture.clip.book)) == [.addToInventory])
        #expect(progress.isFriendRequestWaiting)

        fixture.api.onSend = nil
        await fixture.model.perform(.addToInventory)
        try expectBothDone(in: fixture, lastAction: .addToInventory)
    }

    @Test
    func `a friend request not wanted with the first action does not leave with the second`() async throws {
        let fixture: AppClipActionFixture = .init()
        fixture.stubLists(AppClipActionFixture.recommendations)
        try await fixture.open()
        fixture.clip.isFriendRequestWanted = false
        await fixture.model.perform(.addToInventory)
        fixture.clip.isFriendRequestWanted = true

        await fixture.model.perform(.addToRecommendations)

        #expect(fixture.model.progress.doneActions == [.addToInventory, .addToRecommendations])
        #expect(fixture.calls.contains(Self.friendRequest) == false)
    }

    @Test
    func `the same link opened again offers both actions again`() async throws {
        let fixture: AppClipActionFixture = .init()
        fixture.stubLists(AppClipActionFixture.recommendations)
        try await fixture.open()
        await fixture.model.perform(.addToInventory)
        await fixture.model.perform(.addToRecommendations)

        try await fixture.open()

        #expect(fixture.model.progress == .init())
        #expect(fixture.model.progress.actions(for: try #require(fixture.clip.book)) == AppClipAction.allCases)
    }

    private func expectBothDone(
        in fixture: AppClipActionFixture,
        lastAction: AppClipAction
    ) throws {
        let progress: AppClipProgress = fixture.model.progress
        #expect(progress.doneActions == [.addToInventory, .addToRecommendations])
        #expect(progress.confirmation == .init(action: lastAction, bookTitle: AppClipFixture.title))
        #expect(progress.confirmedFriendRequest == nil)
        #expect(progress.isFriendRequestWaiting)
        #expect(progress.actions(for: try #require(fixture.clip.book)).isEmpty)
        #expect(fixture.calls.count { $0 == Self.friendRequest } == 1)
    }
}
