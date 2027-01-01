//
//  AuthWallReason.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 01/01/2027.
//

import SwiftUI

/// Why an account is asked for, when it is for a book: said at the top of the wall, beside the
/// book's cover.
struct AuthWallReason {
    let sentence: LocalizedStringKey
    let coverURL: String?
    /// Gives up on the account and goes back to the book.
    let onClose: () -> Void
}
