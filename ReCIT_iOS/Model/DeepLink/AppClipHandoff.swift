//
//  AppClipHandoff.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// What the App Clip leaves the app installed after it, in the App Group they share: the link it
/// was opened with, and whether the reader acted on it. Never a secret, never who they are: the
/// session travels through the keychain.
nonisolated struct AppClipHandoff: Equatable, Sendable {
    /// The App Group both targets claim in their entitlements.
    static let appGroup: String = "group.studio.lunabee.nouveau-recit"

    private static let linkKey: String = "AppClipHandoff.link"
    private static let hasActedKey: String = "AppClipHandoff.hasActed"

    let link: URL
    /// Whether something was done with the link's book, which takes an account: today, adding it
    /// to the inventory or to a list. Absent from what an earlier build left, and then `false`.
    var hasActed: Bool = false

    static func load(fromSuite suite: String = appGroup) -> AppClipHandoff? {
        guard
            let defaults = UserDefaults(suiteName: suite),
            let link = defaults.url(forKey: linkKey)
        else {
            return nil
        }
        return .init(link: link, hasActed: defaults.bool(forKey: hasActedKey))
    }

    /// Keeps the link the App Clip has just been opened with. The one already kept stays as it
    /// is, with what was done of it.
    static func open(
        _ link: URL,
        inSuite suite: String = appGroup
    ) {
        guard load(fromSuite: suite)?.link != link else { return }
        AppClipHandoff(link: link).save(inSuite: suite)
    }

    /// Records that the reader acted on `link`'s book, unless another link has come since.
    static func markActed(
        on link: DeepLink,
        inSuite suite: String = appGroup
    ) {
        guard var handoff = load(fromSuite: suite), DeepLink(url: handoff.link) == link else { return }
        handoff.hasActed = true
        handoff.save(inSuite: suite)
    }

    static func clear(inSuite suite: String = appGroup) {
        let defaults: UserDefaults? = .init(suiteName: suite)
        defaults?.removeObject(forKey: linkKey)
        defaults?.removeObject(forKey: hasActedKey)
    }

    func save(inSuite suite: String = Self.appGroup) {
        let defaults: UserDefaults? = .init(suiteName: suite)
        defaults?.set(link, forKey: Self.linkKey)
        defaults?.set(hasActed, forKey: Self.hasActedKey)
    }
}
