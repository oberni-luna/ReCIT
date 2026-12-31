//
//  AppClipRequest.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// One attempt at opening a link: a second link, or « Réessayer », makes another one, and what
/// answers the first is then dropped.
struct AppClipRequest: Equatable, Sendable {
    let link: DeepLink
    let attempt: Int
}
