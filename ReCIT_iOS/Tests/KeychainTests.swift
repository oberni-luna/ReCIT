//
//  KeychainTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import Security
import Testing
@testable import ReCIT_iOS

@Suite
struct KeychainTests {
    private static let old: Data = .init("old".utf8)
    private static let new: Data = .init("new".utf8)

    @Test
    func `the app is not an App Clip`() {
        #expect(Keychain.isAppClip == false)
    }

    @Test
    func `replacing an entry leaves the new data in a new item`() throws {
        try withKey { key in
            #expect(Keychain.saveOrUpdate(key: key, data: Self.old) == errSecSuccess)
            let before: Data = try persistentReference(of: key)

            #expect(Keychain.saveOrUpdate(key: key, data: Self.new, replacing: true) == errSecSuccess)

            #expect(Keychain.load(key: key) == Self.new)
            #expect(try persistentReference(of: key) != before)
        }
    }

    @Test
    func `replacing an absent entry adds it`() {
        withKey { key in
            #expect(Keychain.saveOrUpdate(key: key, data: Self.new, replacing: true) == errSecSuccess)
            #expect(Keychain.load(key: key) == Self.new)
        }
    }

    @Test
    func `by default, the app updates the same item in place`() throws {
        try withKey { key in
            #expect(Keychain.saveOrUpdate(key: key, data: Self.old) == errSecSuccess)
            let before: Data = try persistentReference(of: key)

            #expect(Keychain.saveOrUpdate(key: key, data: Self.new) == errSecSuccess)

            #expect(Keychain.load(key: key) == Self.new)
            #expect(try persistentReference(of: key) == before)
        }
    }

    private func withKey(_ body: (String) throws -> Void) rethrows {
        let key: String = "test.keychain.\(UUID().uuidString)"
        defer { Keychain.delete(key: key) }
        try body(key)
    }

    /// What names one keychain item for as long as it exists.
    private func persistentReference(of key: String) throws -> Data {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: key,
            kSecAttrAccount as String: key,
            kSecReturnPersistentRef as String: true
        ]
        var reference: AnyObject?
        #expect(SecItemCopyMatching(query as CFDictionary, &reference) == errSecSuccess)
        return try #require(reference as? Data)
    }
}
