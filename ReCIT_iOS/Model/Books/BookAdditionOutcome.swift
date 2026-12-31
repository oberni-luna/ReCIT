//
//  BookAdditionOutcome.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 31/12/2026.
//

import Foundation

/// How adding a book to my inventory ended, when nothing failed.
enum BookAdditionOutcome: Equatable, Sendable {
    /// inventaire.io has created my copy.
    case added
    /// inventaire.io already had a copy of mine: none was created.
    case alreadyHeld
    /// The same book was already being added: nothing was asked.
    case ignored
}
