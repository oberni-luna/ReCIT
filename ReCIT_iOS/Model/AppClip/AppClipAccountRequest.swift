//
//  AppClipAccountRequest.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// The account an action waits for: once a session opens, `action` runs by itself.
struct AppClipAccountRequest: Hashable, Identifiable, Sendable {
    let action: AppClipAction
    /// Whether « Se connecter » comes first: there was an account, whose session is over.
    let opensOnSignIn: Bool

    var id: Self { self }
}
