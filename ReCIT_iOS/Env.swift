//
//  Env.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 26/08/2025.
//

import Foundation

nonisolated enum Env: Sendable {
    case development
    case production

    public var apiBaseUrl: String {
        switch self {
        case .development:
            return "https://inventaire.io"
        case .production:
            return "https://inventaire.io"
        }
    }

    public var keychainKey: String {
        switch self {
        case .development:
            return "asso.recits.auth.cookies.dev"
        case .production:
            return "asso.recits.auth.cookies"
        }
    }

    /// Where the App Clip keeps its session: never the app's key, whose entry survives an
    /// uninstall and would hide the App Clip's.
    public var appClipKeychainKey: String {
        switch self {
        case .development:
            return "asso.recits.auth.cookies.clip.dev"
        case .production:
            return "asso.recits.auth.cookies.clip"
        }
    }
}
