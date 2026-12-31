//
//  AppClipAction+AuthScreenCopy.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

extension AppClipAction {
    /// What « Créer un compte » says when this action is what asks for the account.
    func createAccountCopy(for book: AppClipBook) -> AuthScreenCopy {
        .init(
            lead: lead(for: book),
            coverURL: book.coverURL,
            submit: "app_clip.account.create_and_add",
            footnote: "app_clip.account.create.footnote"
        )
    }

    /// What « Se connecter » says when this action is what asks for the account.
    func signInCopy(for book: AppClipBook) -> AuthScreenCopy {
        .init(
            lead: lead(for: book),
            coverURL: book.coverURL,
            submit: "app_clip.account.sign_in_and_add",
            footnote: "app_clip.account.sign_in.footnote"
        )
    }

    private func lead(for book: AppClipBook) -> LocalizedStringKey {
        switch self {
        case .addToRecommendations: "app_clip.account.recommendations.lead \(book.displayTitle)"
        case .addToInventory: "app_clip.account.inventory.lead \(book.displayTitle)"
        }
    }
}
