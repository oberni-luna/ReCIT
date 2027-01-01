//
//  AccountField.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 01/01/2027.
//

/// A field of the account form.
enum AccountField: Hashable, Sendable {
    case username
    case email
    case password

    /// The field the keyboard's return key goes to, or `nil` on the last one.
    func next(in tab: AccountTab) -> AccountField? {
        switch self {
        case .username: tab == .createAccount ? .email : .password
        case .email: .password
        case .password: nil
        }
    }
}
