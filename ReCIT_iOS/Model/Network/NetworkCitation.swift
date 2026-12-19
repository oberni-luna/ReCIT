//
//  NetworkCitation.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import Foundation

/// A work in a list of my network, as the score reads it: the list, who made it, and when the
/// work was added to it.
nonisolated struct NetworkCitation: Equatable, Sendable {
    let workUri: String
    let listId: String
    let creatorId: String
    let created: Date
}
