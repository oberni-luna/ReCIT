//
//  BookInventoryAdditionTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import LBSnackBar
import SwiftData
import SwiftUI
import Testing
@testable import ReCIT_iOS

/// What the book screen's button and the « … » menu both go through.
@MainActor
@Suite
struct BookInventoryAdditionTests {
    private static let editionURI: String = "inv:0123456789abcdef0123456789abcdef"

    @Test
    func `offered only once the sync has ended, or landed`() throws {
        let context: ModelContext = try TestStore.makeContext()
        let edition: Edition = try storedEdition(in: context)
        let syncStatus: SyncStatusStore = try makeSyncStatus()
        let addition: BookInventoryAddition = try makeAddition(api: .init(), syncStatus: syncStatus, context: context)

        #expect(addition.isOffered(for: edition) == false)

        syncStatus.markMyInventorySyncEnded(try #require(syncStatus.beginRefresh()))
        #expect(addition.isOffered(for: edition))
    }

    @Test
    func `synced, offered until my copy is there, whoever else has one`() throws {
        let context: ModelContext = try TestStore.makeContext()
        let edition: Edition = try storedEdition(in: context)
        let addition: BookInventoryAddition = try makeAddition(
            api: .init(),
            syncStatus: makeSyncStatus(),
            context: context,
            lastInventorySync: 1
        )
        context.insert(Fixture.inventoryItem(id: "item-2", ownerId: "friend", edition: edition))
        #expect(addition.isOffered(for: edition))

        context.insert(Fixture.inventoryItem(id: "item-1", ownerId: "me", edition: edition))
        #expect(addition.isOffered(for: edition) == false)
    }

    @Test
    func `my user unknown, the book is not offered`() throws {
        let context: ModelContext = try TestStore.makeContext()
        let edition: Edition = try storedEdition(in: context)
        context.insert(Fixture.inventoryItem(id: "item-1", ownerId: "me", edition: edition))
        let syncStatus: SyncStatusStore = try makeSyncStatus()
        let addition: BookInventoryAddition = try makeAddition(api: .init(), syncStatus: syncStatus, context: context)
        addition.userModel.myUser = nil
        syncStatus.markMyInventorySyncEnded(try #require(syncStatus.beginRefresh()))

        #expect(addition.isOffered(for: edition) == false)
    }

    @Test(arguments: [nil, 1])
    func `a copy inventaire.io already has is not made twice, synced or not`(lastInventorySync: Double?) async throws {
        let api: MockAPIService = .init()
        api.stub("by-user-and-entities", json: #"{"items":[],"total":1}"#)

        try await add(through: api, lastInventorySync: lastInventorySync)

        #expect(api.recordedRequests.map(\.endpoint) == [
            "/api/items/by-user-and-entities?user=me&uris=\(Self.editionURI)&limit=1"
        ])
    }

    @Test
    func `a copy inventaire.io already has withdraws the offer, until sign-out`() async throws {
        let api: MockAPIService = .init()
        api.stub("by-user-and-entities", json: #"{"items":[],"total":1}"#)
        let context: ModelContext = try TestStore.makeContext()
        let edition: Edition = try storedEdition(in: context)
        let addition: BookInventoryAddition = try makeAddition(
            api: api,
            syncStatus: makeSyncStatus(),
            context: context,
            lastInventorySync: 1
        )
        #expect(addition.isOffered(for: edition))

        await addition.add(edition)
        #expect(addition.isOffered(for: edition) == false)

        addition.inventoryModel.forgetHeldEditions()
        #expect(addition.isOffered(for: edition))
    }

    @Test
    func `once my copy is removed, the book is offered again`() async throws {
        let api: MockAPIService = .init()
        api.stub("by-user-and-entities", json: #"{"items":[],"total":1}"#)
        api.stub("/api/items/delete", json: #"{"ok":true}"#)
        let context: ModelContext = try TestStore.makeContext()
        let edition: Edition = try storedEdition(in: context)
        let addition: BookInventoryAddition = try makeAddition(
            api: api,
            syncStatus: makeSyncStatus(),
            context: context,
            lastInventorySync: 1
        )
        await addition.add(edition)
        let copy: InventoryItem = Fixture.inventoryItem(id: "item-1", ownerId: "me", edition: edition)
        context.insert(copy)
        try context.save()

        try await addition.inventoryModel.removeItem(copy, modelContext: context)

        #expect(addition.isOffered(for: edition))
    }

    @Test(arguments: [nil, 1])
    func `no answer means no copy is made, synced or not`(lastInventorySync: Double?) async throws {
        let api: MockAPIService = .init()
        api.stub("by-user-and-entities", error: NetworkError.badResponse)

        try await add(through: api, lastInventorySync: lastInventorySync)

        #expect(api.recordedRequests.map(\.method) == ["GET"])
    }

    @Test(arguments: [nil, 1])
    func `a book I do not have is added, synced or not`(lastInventorySync: Double?) async throws {
        let api: MockAPIService = .init()
        api.stub("by-user-and-entities", json: #"{"items":[],"total":0}"#)

        try await add(through: api, lastInventorySync: lastInventorySync)

        #expect(api.recordedRequests.map(\.method) == ["GET", "POST"])
    }

    @Test
    func `a book known by its isbn is looked for under the uri copies are filed under`() async throws {
        let api: MockAPIService = .init()
        api.stub("by-uris?uris=isbn:9780000000002", json: """
        {"entities":{"\(Self.editionURI)":{"uri":"\(Self.editionURI)","type":"edition","labels":{},"claims":{}}}}
        """)
        api.stub("by-user-and-entities", json: #"{"items":[],"total":1}"#)

        try await add("isbn:9780000000002", through: api, lastInventorySync: 1)

        #expect(api.recordedRequests.last?.endpoint == "/api/items/by-user-and-entities?user=me&uris=\(Self.editionURI)&limit=1")
    }

    @Test
    func `a second add of the same book is ignored, and the offer withheld meanwhile`() async throws {
        let api: MockAPIService = .init()
        api.stub("by-user-and-entities", json: #"{"items":[],"total":0}"#)
        stubCreation(api)
        let context: ModelContext = try TestStore.makeContext()
        let edition: Edition = try storedEdition(in: context)
        let addition: BookInventoryAddition = try makeAddition(
            api: api,
            syncStatus: makeSyncStatus(),
            context: context,
            lastInventorySync: 1
        )
        var offersMeanwhile: [Bool] = []
        api.holdSend = { _ in
            offersMeanwhile.append(addition.isOffered(for: edition))
            await addition.add(edition)
        }

        await addition.add(edition)

        #expect(offersMeanwhile == [false])
        #expect(api.recordedRequests.map(\.method) == ["GET", "POST"])
        #expect(addition.isAdding(edition) == false)
    }

    private func add(
        _ editionURI: String = editionURI,
        through api: MockAPIService,
        lastInventorySync: Double? = nil
    ) async throws {
        stubCreation(api)
        let context: ModelContext = try TestStore.makeContext()
        let edition: Edition = try storedEdition(editionURI, in: context)
        let syncStatus: SyncStatusStore = try makeSyncStatus()
        syncStatus.markMyInventorySyncEnded(try #require(syncStatus.beginRefresh()))
        let addition: BookInventoryAddition = try makeAddition(
            api: api,
            syncStatus: syncStatus,
            context: context,
            lastInventorySync: lastInventorySync
        )
        await addition.add(edition)
    }

    private func stubCreation(_ api: MockAPIService) {
        api.stub(
            "/api/items",
            json: """
            {"item":{"_id":"item-1","_rev":"1-a","entity":"\(Self.editionURI)",\
            "transaction":"inventorying","owner":"me","created":1,"snapshot":{"entity:title":"Le jardin"}}}
            """
        )
    }

    private func makeAddition(
        api: MockAPIService,
        syncStatus: SyncStatusStore,
        context: ModelContext,
        lastInventorySync: Double? = nil
    ) throws -> BookInventoryAddition {
        let myUser: User = Fixture.user(id: "me")
        myUser.lastInventorySync = lastInventorySync
        context.insert(myUser)
        try context.save()
        let userModel: UserModel = .init(apiService: api)
        userModel.myUser = myUser
        return .init(
            inventoryModel: .init(apiService: api),
            userModel: userModel,
            syncStatus: syncStatus,
            modelContext: context,
            snackBar: EnvironmentValues().snackBar
        )
    }

    private func makeSyncStatus() throws -> SyncStatusStore {
        .init(defaults: try #require(UserDefaults(suiteName: "test.bookAddition.\(UUID().uuidString)")))
    }

    private func storedEdition(
        _ uri: String = editionURI,
        in context: ModelContext
    ) throws -> Edition {
        let edition: Edition = Fixture.edition(uri: uri, title: "Le jardin")
        context.insert(edition)
        try context.save()
        return edition
    }
}
