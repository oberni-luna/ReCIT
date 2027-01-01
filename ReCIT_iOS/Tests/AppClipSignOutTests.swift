//
//  AppClipSignOutTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 01/01/2027.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@Suite
@MainActor
struct AppClipSignOutTests {
    /// One test's own keychain entry and App Group.
    private let appClipKey: String = "test.appClipSignOut.\(UUID().uuidString)"

    private var signOut: AppClipSignOut {
        .init(appClipKey: appClipKey, suite: appClipKey)
    }

    @Test
    func `nothing is asked of the App Clip until the app signs out`() {
        withCleanUp {
            #expect(signOut.take() == false)
        }
    }

    @Test
    func `a sign-out is taken once`() {
        withCleanUp {
            signOut.request()

            #expect(signOut.take())
            #expect(signOut.take() == false)
        }
    }

    @Test
    func `a sign-out leaves the app no App Clip session to import`() {
        withCleanUp {
            Keychain.saveOrUpdate(key: appClipKey, data: Data("session".utf8))

            signOut.request()

            #expect(Keychain.load(key: appClipKey) == nil)
        }
    }

    @Test
    func `forgetting the session, as after deleting the account, reports a sign-out`() {
        withCleanUp {
            let authModel: AuthModel = .init(
                authService: .init(
                    config: .init(keychainKey: "\(appClipKey).app"),
                    cookieStorage: .sharedCookieStorage(forGroupContainerIdentifier: appClipKey)
                ),
                onSignOut: signOut.request
            )
            #expect(signOut.take() == false)

            authModel.forgetSession()

            #expect(signOut.take())
        }
    }

    private func withCleanUp(_ body: () -> Void) {
        defer {
            Keychain.delete(key: appClipKey)
            UserDefaults.standard.removePersistentDomain(forName: appClipKey)
        }
        body()
    }
}
