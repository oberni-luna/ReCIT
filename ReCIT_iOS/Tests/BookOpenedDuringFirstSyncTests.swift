//
//  BookOpenedDuringFirstSyncTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import SwiftData
import Testing
@testable import ReCIT_iOS

/// A book opened from an `isbn:` link, which inventaire.io answers with the `inv:` edition my copy
/// is filed under, while my first inventory sync has not brought that copy yet.
@MainActor
@Suite
struct BookOpenedDuringFirstSyncTests {
    private static let linkedURI: String = "isbn:9780000000002"
    private static let canonicalURI: String = "inv:0123456789abcdef0123456789abcdef"

    @Test
    func `the book opened from its isbn is the edition my copy hangs from`() async throws {
        let context: ModelContext = try TestStore.makeContext()
        let myUser: User = try storedUser(in: context)
        let api: MockAPIService = service()
        try await InventoryModel(apiService: api).syncInventory(forUser: myUser, modelContext: context)

        let edition: Edition = try await openedEdition(api: api, context: context)

        #expect(edition.uri == Self.canonicalURI)
        #expect(edition.items.map(\._id) == ["item-1"])
        #expect(try context.fetchCount(FetchDescriptor<Edition>()) == 1)
    }

    @Test
    func `the open book finds my copy once the sync has brought it`() async throws {
        let context: ModelContext = try TestStore.makeContext()
        let myUser: User = try storedUser(in: context)
        let api: MockAPIService = service()
        let edition: Edition = try await openedEdition(api: api, context: context)
        #expect(edition.items.isEmpty)

        try await InventoryModel(apiService: api).syncInventory(forUser: myUser, modelContext: context)

        #expect(myUser.lastInventorySync != nil)
        #expect(edition.items.map(\._id) == ["item-1"])
    }

    private func openedEdition(
        api: MockAPIService,
        context: ModelContext
    ) async throws -> Edition {
        let viewModel: BookViewModel = .init(anchor: .edition(uri: Self.linkedURI))
        await viewModel.load(entityModel: .init(apiService: api), modelContext: context)
        guard case let .loaded(edition) = viewModel.viewState else {
            throw NetworkError.badResponse
        }
        return edition
    }

    private func storedUser(in context: ModelContext) throws -> User {
        let user: User = Fixture.user(id: "me")
        user.lastInventorySync = nil
        context.insert(user)
        try context.save()
        return user
    }

    private func service() -> MockAPIService {
        let api: MockAPIService = .init()
        api.stub("by-uris?uris=\(Self.linkedURI)", json: """
        {"entities":{"\(Self.canonicalURI)":{"uri":"\(Self.canonicalURI)","type":"edition","originalLang":"fr",\
        "labels":{"fromclaims":"Le jardin"},"claims":{"wdt:P629":["wd:Q100"]}}},\
        "redirects":{"\(Self.linkedURI)":"\(Self.canonicalURI)"}}
        """)
        api.stub("uris=wd:Q100&", json: AppClipFixture.entities(AppClipFixture.work))
        api.stub("uris=wd:Q200&", json: AppClipFixture.entities(AppClipFixture.author))
        api.stub("inventory-view", json: """
        {"worksTree":{"author":{"wd:Q200":["wd:Q100"]},"genre":{},"owner":{}},\
        "workUriItemsMap":{"wd:Q100":["item-1"]},"totalItems":1}
        """)
        api.stub("ids=item-1", json: """
        {"items":[{"_id":"item-1","_rev":"1","entity":"\(Self.canonicalURI)","transaction":"inventorying",\
        "visibility":["friends"],"owner":"me","created":1700000000000,"snapshot":{"entity:title":"Le jardin"}}],\
        "total":1,"offset":0}
        """)
        return api
    }
}
