//
//  AppClipSender.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// The reader who sent the link the App Clip was opened by.
struct AppClipSender: Equatable, Identifiable, Sendable {
    /// Their inventaire.io id, which a friend request names them by.
    let id: String
    let username: String
    let avatarURL: String?
}

extension AppClipSender {
    static func mock(
        id: String = "a3f1c2d4e5b60718293a4b5c6d7e8f90",
        username: String = "Camille",
        avatarURL: String? = nil
    ) -> AppClipSender {
        .init(id: id, username: username, avatarURL: avatarURL)
    }
}
