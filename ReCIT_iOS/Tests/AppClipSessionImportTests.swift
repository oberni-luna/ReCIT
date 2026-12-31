//
//  AppClipSessionImportTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@Suite
@MainActor
struct AppClipSessionImportTests {
    /// One test's own two keychain keys and cookie jar.
    @MainActor
    private struct Fixture {
        let appClipKey: String
        let config: AuthService.Config
        let cookieStorage: HTTPCookieStorage

        func runImport() -> AppClipSessionImport.Outcome {
            AppClipSessionImport(from: appClipKey, into: config).run()
        }

        func makeAuthService() -> AuthService {
            .init(config: config, cookieStorage: cookieStorage)
        }
    }

    private static let sessionName: String = "inventaire:session"
    private static let signatureName: String = "inventaire:session.sig"
    /// `{"user":"00000000000000000000000000000001","timestamp":1}`, a reader other than
    /// `SessionCookieTests.userSession`'s.
    private static let oldSession: String =
        Data(#"{"user":"00000000000000000000000000000001","timestamp":1}"#.utf8).base64EncodedString()

    @Test
    func `without an App Clip entry, the app's session is untouched`() throws {
        try withFixture { fixture in
            let old: Data = try archive(session(Self.oldSession))
            Keychain.saveOrUpdate(key: fixture.config.keychainKey, data: old)

            #expect(fixture.runImport() == .absent)
            #expect(Keychain.load(key: fixture.config.keychainKey) == old)
        }
    }

    @Test
    func `without any entry, nobody is signed in`() {
        withFixture { fixture in
            #expect(fixture.runImport() == .absent)
            #expect(Keychain.load(key: fixture.config.keychainKey) == nil)
            #expect(fixture.makeAuthService().isLoggedIn() == false)
        }
    }

    @Test
    func `the App Clip's session becomes the app's, and its entry goes`() throws {
        try withFixture { fixture in
            try leaveAppClipSession(SessionCookieTests.userSession, in: fixture)

            #expect(fixture.runImport() == .imported)
            #expect(Keychain.load(key: fixture.appClipKey) == nil)
            #expect(fixture.makeAuthService().isLoggedIn())
            #expect(jarSessions(of: fixture) == [SessionCookieTests.userSession])
        }
    }

    @Test
    func `the next launch keeps the imported session`() throws {
        try withFixture { fixture in
            try leaveAppClipSession(SessionCookieTests.userSession, in: fixture)
            _ = fixture.runImport()
            _ = fixture.makeAuthService()

            #expect(fixture.runImport() == .absent)
            #expect(fixture.makeAuthService().isLoggedIn())
            #expect(jarSessions(of: fixture) == [SessionCookieTests.userSession])
        }
    }

    @Test
    func `an old session of the app gives way, in the keychain and in the jar`() throws {
        try withFixture { fixture in
            let old: [HTTPCookie] = try session(Self.oldSession)
            Keychain.saveOrUpdate(key: fixture.config.keychainKey, data: try archive(old))
            old.forEach(fixture.cookieStorage.setCookie)
            try leaveAppClipSession(SessionCookieTests.userSession, in: fixture)

            #expect(fixture.runImport() == .imported)
            _ = fixture.makeAuthService()

            #expect(jarSessions(of: fixture) == [SessionCookieTests.userSession])
            #expect(try keychainSessions(of: fixture) == [SessionCookieTests.userSession])
        }
    }

    @Test
    func `an unreadable entry is deleted, and the app's session stays`() throws {
        try withFixture { fixture in
            Keychain.saveOrUpdate(key: fixture.appClipKey, data: Data("not an archive".utf8))

            try expectDiscarded(in: fixture)
        }
    }

    @Test
    func `an anonymous session is deleted, and the app's session stays`() throws {
        try withFixture { fixture in
            try leaveAppClipSession(SessionCookieTests.anonymousSession, in: fixture)

            try expectDiscarded(in: fixture)
        }
    }

    @Test
    func `an expired session is deleted, and the app's session stays`() throws {
        try withFixture { fixture in
            try leaveAppClipSession(SessionCookieTests.userSession, expires: .distantPast, in: fixture)

            try expectDiscarded(in: fixture)
        }
    }

    private func withFixture(_ body: (Fixture) throws -> Void) rethrows {
        let id: String = UUID().uuidString
        let fixture: Fixture = .init(
            appClipKey: "test.appClip.\(id)",
            config: .init(keychainKey: "test.app.\(id)"),
            cookieStorage: .sharedCookieStorage(forGroupContainerIdentifier: "test.appClip.\(id)")
        )
        defer {
            Keychain.delete(key: fixture.appClipKey)
            Keychain.delete(key: fixture.config.keychainKey)
            fixture.cookieStorage.cookies?.forEach(fixture.cookieStorage.deleteCookie)
        }
        try body(fixture)
    }

    private func expectDiscarded(in fixture: Fixture) throws {
        let old: Data = try archive(session(Self.oldSession))
        Keychain.saveOrUpdate(key: fixture.config.keychainKey, data: old)

        #expect(fixture.runImport() == .discarded)
        #expect(Keychain.load(key: fixture.appClipKey) == nil)
        #expect(Keychain.load(key: fixture.config.keychainKey) == old)
    }

    private func leaveAppClipSession(
        _ value: String,
        expires: Date = .distantFuture,
        in fixture: Fixture
    ) throws {
        Keychain.saveOrUpdate(key: fixture.appClipKey, data: try archive(session(value, expires: expires)))
    }

    /// The cookie pair a sign-in leaves, as inventaire.io sets it.
    private func session(_ value: String, expires: Date = .distantFuture) throws -> [HTTPCookie] {
        try [Self.sessionName: value, Self.signatureName: "signature-of-\(value)"].map { name, value in
            try #require(
                HTTPCookie(properties: [
                    .name: name,
                    .value: value,
                    .domain: "inventaire.io",
                    .path: "/",
                    .expires: expires
                ])
            )
        }
    }

    private func archive(_ cookies: [HTTPCookie]) throws -> Data {
        try NSKeyedArchiver.archivedData(withRootObject: cookies, requiringSecureCoding: true)
    }

    private func jarSessions(of fixture: Fixture) -> [String] {
        (fixture.cookieStorage.cookies ?? []).filter { $0.name == Self.sessionName }.map(\.value)
    }

    private func keychainSessions(of fixture: Fixture) throws -> [String] {
        let data: Data = try #require(Keychain.load(key: fixture.config.keychainKey))
        let cookies: [HTTPCookie] = try #require(
            NSKeyedUnarchiver.unarchivedObject(ofClasses: [NSArray.self, HTTPCookie.self], from: data) as? [HTTPCookie]
        )
        return cookies.filter { $0.name == Self.sessionName }.map(\.value)
    }
}
