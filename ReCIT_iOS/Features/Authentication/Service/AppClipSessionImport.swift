//
//  AppClipSessionImport.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import OSLog
import Security

/// Brings the session opened in the App Clip into the app installed after it (ADR 0008).
///
/// The App Clip writes its cookies under a key of its own, which the system lets the app read once
/// installed. Run before `AuthService` is built: the session it moves is then the one
/// `AuthService` restores, in place of any session an earlier install left under the app's key.
struct AppClipSessionImport {
    enum Outcome: Equatable {
        /// The App Clip left no session.
        case absent
        /// The App Clip's session is now the app's.
        case imported
        /// The App Clip's entry was unreadable, expired or named nobody.
        case discarded
        /// The keychain refused the write; the App Clip's entry waits for the next launch.
        case failed(status: OSStatus)
    }

    private static let logger: Logger = .init(subsystem: "asso.recits", category: "appClip")

    private let appClipKey: String
    private let config: AuthService.Config

    init(
        from appClipKey: String = Env.production.appClipKeychainKey,
        into config: AuthService.Config
    ) {
        self.appClipKey = appClipKey
        self.config = config
    }

    @discardableResult
    func run() -> Outcome {
        let outcome: Outcome = importSession()
        Self.logger.info("App Clip session import: \(String(describing: outcome), privacy: .public)")
        return outcome
    }

    private func importSession() -> Outcome {
        guard let data = Keychain.load(key: appClipKey) else { return .absent }

        guard holdsAUserSession(data) else {
            Keychain.delete(key: appClipKey)
            return .discarded
        }

        let status: OSStatus = Keychain.saveOrUpdate(key: config.keychainKey, data: data)
        guard status == errSecSuccess else { return .failed(status: status) }

        Keychain.delete(key: appClipKey)
        return .imported
    }

    private func holdsAUserSession(_ data: Data) -> Bool {
        let classes: [AnyClass] = [NSArray.self, HTTPCookie.self]
        let cookies: [HTTPCookie]? = try? NSKeyedUnarchiver.unarchivedObject(
            ofClasses: classes,
            from: data
        ) as? [HTTPCookie]
        let now: Date = .init()
        let current: [HTTPCookie] = (cookies ?? []).filter { cookie in
            config.sessionCookieNames.contains(cookie.name) && cookie.expiresDate.map { $0 > now } ?? true
        }
        return SessionCookie.namesAUser(current.map(\.value))
    }
}
