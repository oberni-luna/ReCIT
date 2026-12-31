//
//  AppClipActionFixture.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
@testable import ReCIT_iOS

/// The App Clip opened on the invented book of `AppClipFixture`, sent by « Camille », with an
/// inventaire.io that answers the signed-in reader `me`. Nothing leaves the test: its own keychain
/// key, cookie jar and App Group suite.
@MainActor
final class AppClipActionFixture {
    static let holds: String = "by-user-and-entities"
    static let nobody: String = relations()

    let clip: AppClipModel = .init(reader: .init(apiService: AppClipFixture.service()))
    let api: MockAPIService = .init()
    let authModel: AuthModel
    let model: AppClipActionModel
    let suite: String = "test.appClipAction.\(UUID().uuidString)"

    /// The writes and reads made in the reader's name, in order, without their query.
    var calls: [String] {
        api.recordedRequests.map { "\($0.method) \($0.endpoint.prefix { $0 != "?" })" }
    }

    init(
        isSignedIn: Bool = true,
        copies: Int = 0,
        relations: String = nobody
    ) {
        let key: String = suite
        authModel = .init(
            authService: .init(
                config: .init(keychainKey: key),
                cookieStorage: .sharedCookieStorage(forGroupContainerIdentifier: key),
                session: MockURLProtocol.makeSession { _ in throw URLError(.notConnectedToInternet) }
            )
        )
        authModel.isAuthenticated = isSignedIn
        model = .init(
            clip: clip,
            authModel: authModel,
            writer: .init(apiService: api),
            recommendationService: .init(apiService: api),
            appGroup: suite
        )
        api.stub("/api/user", json: #"{"_id":"me","username":"alix"}"#)
        api.stub(Self.holds, json: #"{"items":[],"total":\#(copies)}"#)
        api.stub("/api/relations/", json: #"{"ok":true}"#)
        api.stub("/api/relations", json: relations)
        api.stub(
            "/api/items",
            json: """
            {"item":{"_id":"item-1","_rev":"1-a","entity":"\(AppClipFixture.editionURI)",\
            "transaction":"inventorying","owner":"me","created":1,"snapshot":{"entity:title":"Le jardin"}}}
            """
        )
    }

    deinit {
        UserDefaults.standard.removePersistentDomain(forName: suite)
        Keychain.delete(key: suite)
    }

    nonisolated static func relations(
        friends: [String] = [],
        userRequested: [String] = [],
        otherRequested: [String] = []
    ) -> String {
        #"{"friends":\#(friends),"userRequested":\#(userRequested),"otherRequested":\#(otherRequested),"network":[]}"#
    }

    /// Touches `action` without waiting for its end: it has gone as far as it can when this returns.
    func touch(_ action: AppClipAction) async -> Task<Void, Never> {
        let task: Task<Void, Never> = .init { await model.perform(action) }
        for _ in 0..<100 { await Task.yield() }
        return task
    }

    func open(_ path: String = "entity/\(AppClipFixture.editionURI)?from=Camille") async throws {
        guard let url = URL(string: "https://link.exlibris.lunabee.ovh/\(path)") else { throw URLError(.badURL) }
        AppClipHandoff.open(url, inSuite: suite)
        clip.open(url, isDone: model.progress.hasActed)
        await clip.load()
    }
}
