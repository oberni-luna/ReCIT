//
//  AppClipHandoff.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// What the App Clip leaves the app installed after it, in the App Group they share: the link it
/// was opened with. Never a secret: the session travels through the keychain.
nonisolated struct AppClipHandoff: Equatable, Sendable {
    /// The App Group both targets claim in their entitlements.
    static let appGroup: String = "group.studio.lunabee.nouveau-recit"

    private static let linkKey: String = "AppClipHandoff.link"

    let link: URL

    static func load(fromSuite suite: String = appGroup) -> AppClipHandoff? {
        guard let link = UserDefaults(suiteName: suite)?.url(forKey: linkKey) else { return nil }
        return .init(link: link)
    }

    static func clear(inSuite suite: String = appGroup) {
        UserDefaults(suiteName: suite)?.removeObject(forKey: linkKey)
    }

    func save(inSuite suite: String = Self.appGroup) {
        UserDefaults(suiteName: suite)?.set(link, forKey: Self.linkKey)
    }
}
