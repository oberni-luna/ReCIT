//
//  AppClipSignOut.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 01/01/2027.
//

import Foundation

/// Carries a sign-out of the app to the App Clip, whose session is its own (ADR 0008).
///
/// The app cannot reach the App Clip's cookies, and inventaire.io cannot revoke them: the app
/// leaves a note in the App Group, and the App Clip forgets its session when it reads it. One way
/// only, and never a word about who signed out.
struct AppClipSignOut {
    private static let requestedKey: String = "AppClipSignOut.isRequested"

    private let appClipKey: String
    private let suite: String

    init(
        appClipKey: String = Env.production.appClipKeychainKey,
        suite: String = AppClipHandoff.appGroup
    ) {
        self.appClipKey = appClipKey
        self.suite = suite
    }

    /// The app's side: deletes the App Clip's keychain entry, which the next launch of the app would
    /// import, and asks the App Clip to forget the rest.
    func request() {
        UserDefaults(suiteName: suite)?.set(true, forKey: Self.requestedKey)
        Keychain.delete(key: appClipKey)
    }

    /// The App Clip's side: whether the app signed out since the last call. Answers `true` once.
    func take() -> Bool {
        guard
            let defaults = UserDefaults(suiteName: suite),
            defaults.bool(forKey: Self.requestedKey)
        else {
            return false
        }
        defaults.removeObject(forKey: Self.requestedKey)
        return true
    }
}
