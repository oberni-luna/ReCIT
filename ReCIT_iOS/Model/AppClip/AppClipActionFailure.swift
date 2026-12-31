//
//  AppClipActionFailure.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// Why an action is not known to have gone through. Doing it again is always safe.
enum AppClipActionFailure: Equatable, Sendable {
    /// inventaire.io did not answer: it may have received the action, or not.
    case unreachable
    /// inventaire.io answered something other than « done ».
    case unconfirmed

    init(_ error: any Error) {
        if case NetworkError.transport = error {
            self = .unreachable
        } else {
            self = .unconfirmed
        }
    }

    var message: String.LocalizationValue {
        switch self {
        case .unreachable: "app_clip.failure.unreachable.message"
        case .unconfirmed: "app_clip.action.failure.unconfirmed"
        }
    }
}
