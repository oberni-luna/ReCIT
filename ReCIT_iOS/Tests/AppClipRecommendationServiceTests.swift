//
//  AppClipRecommendationServiceTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@MainActor
@Suite
struct AppClipRecommendationServiceTests {
    private let api: MockAPIService = .init()

    private var service: AppClipRecommendationService {
        .init(apiService: api)
    }

    /// The methods of the writes, in order.
    private var writes: [String] {
        api.recordedRequests.map(\.method).filter { $0 != "GET" }
    }

    @Test(
        arguments: [
            "Recommandations",
            "Recommendations",
            "RECOMMANDATIONS",
            "recommendations",
            "  Récommandations "
        ]
    )
    func `the list is known by either name, however it is written`(name: String) async throws {
        api.stubLists([AppClipActionFixture.essays, AppClipActionFixture.list("mine", named: name)])

        try await service.add(AppClipFixture.workURI, readerID: "me")

        #expect(writes == ["PUT"])
        let payload: AddToListDTO = try JSONDecoder().decode(AddToListDTO.self, from: try #require(api.sentPayloads.first))
        #expect(payload.id == "mine")
        #expect(payload.uris == [AppClipFixture.workURI])
    }

    @Test(
        arguments: [
            [("z", "Recommandations"), ("a", "Recommendations")],
            [("a", "Recommendations"), ("z", "RECOMMANDATIONS")]
        ]
    )
    func `of two names the first one is taken, in any order they come`(lists: [(id: String, name: String)]) async throws {
        api.stubLists(lists.map { AppClipActionFixture.list($0.id, named: $0.name) })

        #expect(try await listAddedTo() == "z")
    }

    @Test(arguments: [["a", "b"], ["b", "a"]])
    func `of two lists of one name the first id is taken`(ids: [String]) async throws {
        api.stubLists(ids.map { AppClipActionFixture.list($0, named: "Recommandations") })

        #expect(try await listAddedTo() == "a")
    }

    @Test
    func `without one it is created, of works and seen as the app's form would have it`() async throws {
        api.stubLists(
            [
                AppClipActionFixture.essays,
                AppClipActionFixture.list("authors", named: "Recommandations", type: "author"),
                AppClipActionFixture.list("other", named: "Mes recommandations")
            ]
        )

        try await service.add(AppClipFixture.workURI, readerID: "me")

        #expect(writes == ["POST", "PUT"])
        let created: NewListDTO = try JSONDecoder().decode(NewListDTO.self, from: try #require(api.sentPayloads.first))
        #expect(created.id == nil)
        #expect(created.name == String(localized: "app_clip.recommendations.list_name"))
        #expect(created.description.isEmpty)
        #expect(created.type == "work")
        #expect(created.visibility == ListVisibility.newList.attributes.map(\.rawValue))
        let added: AddToListDTO = try JSONDecoder().decode(AddToListDTO.self, from: try #require(api.sentPayloads.last))
        #expect(added.id == "created")
    }

    @Test(arguments: ["fr", "en"])
    func `the name a list is created with is one it is found by`(language: String) async throws {
        let path: String = try #require(Bundle.main.path(forResource: language, ofType: "lproj"))
        let bundle: Bundle = try #require(.init(path: path))
        let name: String = bundle.localizedString(forKey: "app_clip.recommendations.list_name", value: nil, table: nil)
        api.stubLists([AppClipActionFixture.list("mine", named: name)])

        #expect(try await listAddedTo() == "mine")
    }

    @Test
    func `a work it already holds is not sent again`() async throws {
        api.stubLists(
            [AppClipActionFixture.list("reco", named: "Recommandations", holding: [AppClipFixture.workURI])]
        )

        try await service.add(AppClipFixture.workURI, readerID: "me")

        #expect(writes.isEmpty)
    }

    @Test
    func `the lists are read to their end before one is created`() async throws {
        api.stub("&offset=1", json: AppClipActionFixture.lists([AppClipActionFixture.recommendations], total: 2))
        api.stub(AppClipActionFixture.myLists, json: AppClipActionFixture.lists([AppClipActionFixture.essays], total: 2))
        api.stubLists([])

        #expect(try await listAddedTo() == "reco")
        #expect(writes == ["PUT"])
    }

    @Test
    func `lists that cannot all be read create nothing`() async {
        api.stub(AppClipActionFixture.myLists, json: AppClipActionFixture.lists([AppClipActionFixture.essays], total: 5))
        api.stubLists([])

        await #expect(throws: NetworkError.self) {
            try await service.add(AppClipFixture.workURI, readerID: "me")
        }

        #expect(writes.isEmpty)
        #expect(api.recordedRequests.count == 2)
    }

    private func listAddedTo() async throws -> String {
        try await service.add(AppClipFixture.workURI, readerID: "me")
        return try JSONDecoder().decode(AddToListDTO.self, from: try #require(api.sentPayloads.last)).id
    }
}
