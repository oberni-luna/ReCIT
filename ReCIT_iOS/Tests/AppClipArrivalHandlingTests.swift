//
//  AppClipArrivalHandlingTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 31/12/2026.
//

import Foundation
import SwiftUI
import Testing
import UIKit
@testable import ReCIT_iOS

/// The arrival over the tabs of an app whose store was already synced by an earlier installation.
@MainActor
@Suite
struct AppClipArrivalHandlingTests {
    private let suite: String = "app-clip-arrival-\(UUID().uuidString)"

    @Test
    func `the book waits for this session's sync, whatever an earlier one had read`() async throws {
        let url: URL = try #require(URL(string: "https://link.exlibris.lunabee.ovh/entity/\(AppClipFixture.editionURI)"))
        AppClipHandoff(link: url).save(inSuite: suite)
        defer { AppClipHandoff.clear(inSuite: suite) }
        let arrival: AppClipArrivalModel = .init(
            apiService: AppClipFixture.service(),
            suite: suite,
            loadImage: { _ in },
            sleep: { _ in try await Task.sleep(for: .seconds(600)) }
        )
        let syncStatus: SyncStatusStore = .init(defaults: try #require(UserDefaults(suiteName: suite)))
        let window: UIWindow = .init(frame: .init(x: 0, y: 0, width: 390, height: 844))
        window.rootViewController = UIHostingController(rootView: screen(arrival: arrival, syncStatus: syncStatus))
        window.isHidden = false
        defer { window.isHidden = true }

        try await Task.sleep(for: .milliseconds(300))
        #expect(arrival.phase == .waiting)

        syncStatus.markMyInventorySyncEnded(try #require(syncStatus.beginRefresh()))
        for _ in 0..<100 where arrival.phase == .waiting {
            try await Task.sleep(for: .milliseconds(50))
        }
        #expect(arrival.phase == .opening)
    }

    private func screen(
        arrival: AppClipArrivalModel,
        syncStatus: SyncStatusStore
    ) -> some View {
        let api: MockAPIService = .init()
        let authModel: AuthModel = .init(
            authService: .init(
                config: .init(keychainKey: suite),
                cookieStorage: .sharedCookieStorage(forGroupContainerIdentifier: suite),
                session: MockURLProtocol.makeSession { _ in throw URLError(.notConnectedToInternet) }
            )
        )
        authModel.isAuthenticated = true
        let myUser: User = Fixture.user(id: "me")
        myUser.lastInventorySync = 1
        let userModel: UserModel = .init(apiService: api)
        userModel.myUser = myUser
        return Color.clear
            .modifier(AppClipArrivalHandling())
            .environment(arrival)
            .environment(authModel)
            .environment(userModel)
            .environment(InventoryModel(apiService: api))
            .environment(syncStatus)
    }
}
