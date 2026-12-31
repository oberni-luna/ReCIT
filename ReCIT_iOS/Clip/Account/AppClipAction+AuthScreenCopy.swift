//
//  AppClipAction+AuthScreenCopy.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

extension AppClipAction {
    private var createAccountLabel: LocalizedStringKey {
        switch self {
        case .addToInventory: "app_clip.account.inventory.create"
        }
    }

    private var signInLabel: LocalizedStringKey {
        switch self {
        case .addToInventory: "app_clip.account.inventory.sign_in"
        }
    }

    /// What « Créer un compte » says when this action is what asks for the account.
    func createAccountCopy(for book: AppClipBook) -> AuthScreenCopy {
        .init(
            lead: lead(for: book),
            coverURL: book.coverURL,
            submit: createAccountLabel,
            footnote: "app_clip.account.create.footnote"
        )
    }

    /// What « Se connecter » says when this action is what asks for the account.
    func signInCopy(for book: AppClipBook) -> AuthScreenCopy {
        .init(
            lead: lead(for: book),
            coverURL: book.coverURL,
            submit: signInLabel,
            footnote: "app_clip.account.sign_in.footnote"
        )
    }

    private func lead(for book: AppClipBook) -> LocalizedStringKey {
        switch self {
        case .addToInventory: "app_clip.account.inventory.lead \(book.displayTitle)"
        }
    }
}
