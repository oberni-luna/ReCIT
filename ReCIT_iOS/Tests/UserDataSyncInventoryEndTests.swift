//
//  UserDataSyncInventoryEndTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import SwiftData
import Testing
@testable import ReCIT_iOS

@MainActor
@Suite
struct UserDataSyncInventoryEndTests {
    private let defaults: UserDefaults = .init(suiteName: "inventory-end-\(UUID().uuidString)") ?? .standard

    @Test
    func `my inventory has ended once it was tried, after my relations and before my lists`() async throws {
        let syncStatus: SyncStatusStore = .init(defaults: defaults)
        let mock: MockAPIService = .init()
        mock.stub("/api/user", json: #"{"_id":"me","username":"me"}"#)
        var endedAtRequest: [String: Bool] = [:]
        mock.onFetch = { endedAtRequest[String($0.prefix(14))] = syncStatus.hasMyInventorySyncEnded }

        try await run(mock, syncStatus: syncStatus)

        #expect(endedAtRequest["/api/relations"] == false)
        #expect(endedAtRequest["/api/items/inv"] == false)
        #expect(endedAtRequest["/api/lists/by-"] == true)
    }

    @Test
    func `my user out of reach ends my inventory too`() async throws {
        let syncStatus: SyncStatusStore = .init(defaults: defaults)
        let mock: MockAPIService = .init()
        mock.stub("/api/user", error: URLError(.notConnectedToInternet))

        try await run(mock, syncStatus: syncStatus)

        #expect(syncStatus.hasMyInventorySyncEnded)
    }

    @Test
    func `a sign-out starts over`() throws {
        let syncStatus: SyncStatusStore = .init(defaults: defaults)
        syncStatus.markMyInventorySyncEnded(try #require(syncStatus.beginRefresh()))
        #expect(syncStatus.hasMyInventorySyncEnded)

        syncStatus.reset()

        #expect(syncStatus.hasMyInventorySyncEnded == false)
    }

    @Test
    func `a run outlived by its session does not end the next one's sync`() async throws {
        let syncStatus: SyncStatusStore = .init(defaults: defaults)
        let mock: MockAPIService = .init()
        mock.stub("/api/user", json: #"{"_id":"me","username":"me"}"#)
        var nextClaim: SyncStatusStore.RefreshClaim?
        mock.onFetch = { endpoint in
            guard endpoint.hasPrefix("/api/items/inv") else { return }
            syncStatus.reset()
            nextClaim = syncStatus.beginRefresh()
        }

        try await run(mock, syncStatus: syncStatus)
        #expect(syncStatus.hasMyInventorySyncEnded == false)

        syncStatus.markMyInventorySyncEnded(try #require(nextClaim))
        #expect(syncStatus.hasMyInventorySyncEnded)
    }

    private func run(
        _ mock: MockAPIService,
        syncStatus: SyncStatusStore
    ) async throws {
        let sync: UserDataSync = .init(
            userModel: .init(apiService: mock),
            shelfModel: .init(apiService: mock),
            inventoryModel: .init(apiService: mock),
            transactionModel: .init(apiService: mock),
            groupModel: .init(apiService: mock, ledger: .init(defaults: defaults), defaults: defaults),
            listModel: .init(apiService: mock),
            syncStatus: syncStatus,
            errorReporter: .init(),
            onSessionGone: {}
        )
        await sync.run(
            claim: try #require(syncStatus.beginRefresh()),
            modelContext: try TestStore.makeContext()
        )
    }
}
