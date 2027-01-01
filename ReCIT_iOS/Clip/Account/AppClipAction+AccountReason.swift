//
//  AppClipAction+AccountReason.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 01/01/2027.
//

import SwiftUI

extension AppClipAction {
    /// Why the account screen is there, when this action is what asks for it.
    func accountReason(for book: AppClipBook) -> LocalizedStringKey {
        switch self {
        case .addToRecommendations: "app_clip.account.recommendations.lead \(book.displayTitle)"
        case .addToInventory: "app_clip.account.inventory.lead \(book.displayTitle)"
        }
    }
}
