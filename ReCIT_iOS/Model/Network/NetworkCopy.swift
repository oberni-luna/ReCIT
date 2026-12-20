//
//  NetworkCopy.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import Foundation

/// A copy of a work in a friend's inventory, as the score reads it. An edition of several works
/// makes one per work.
nonisolated struct NetworkCopy: Equatable, Sendable {
    let workUri: String
    let ownerId: String
    let created: Date
}
