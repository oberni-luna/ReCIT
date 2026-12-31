//
//  AppClipAction.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// What may be done with the shared book from the App Clip, in the order it is offered. Every
/// action needs an account.
enum AppClipAction: CaseIterable, Hashable, Sendable {
    case addToRecommendations
    case addToInventory
}
