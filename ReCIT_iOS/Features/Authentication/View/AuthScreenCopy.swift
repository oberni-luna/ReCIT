//
//  AuthScreenCopy.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// What an account screen says around its fields, which its caller may change: why the account is
/// asked for, and what the button then does.
struct AuthScreenCopy {
    /// The sentence over the fields.
    let lead: LocalizedStringKey
    /// The cover of the book the sentence is about, if any.
    var coverURL: String?
    /// The pinned button's label.
    let submit: LocalizedStringKey
    /// The small print under the button, if any.
    var footnote: LocalizedStringKey?
}

extension AuthScreenCopy {
    static var createAccount: AuthScreenCopy {
        .init(
            lead: "signup.subtitle",
            submit: "signup.button.create",
            footnote: "signup.footnote"
        )
    }

    static var signIn: AuthScreenCopy {
        .init(
            lead: "login.subtitle",
            submit: "login.button.signin"
        )
    }
}
