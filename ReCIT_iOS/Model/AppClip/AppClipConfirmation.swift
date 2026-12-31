//
//  AppClipConfirmation.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// What was done, and with which book.
struct AppClipConfirmation: Equatable, Sendable {
    let action: AppClipAction
    let bookTitle: String

    var message: LocalizedStringResource {
        switch action {
        case .addToRecommendations: "app_clip.confirmation.recommendations \(bookTitle)"
        case .addToInventory: "app_clip.confirmation.inventory \(bookTitle)"
        }
    }
}
