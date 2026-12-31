//
//  NetworkPopularityEntry.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import Foundation

/// A work or an author as the network scores it.
nonisolated struct NetworkPopularityEntry: Identifiable, Codable, Equatable, Sendable {
    /// The work's or the author's uri.
    let uri: String
    /// The friends who hold it, the one who added it last first.
    let holderIds: [String]
    /// One per friend holding the work; summed over their works for an author.
    let copyCount: Int
    /// One per network list citing the work; summed over their works for an author.
    let listCount: Int
    /// When its last copy or list element was added.
    let latest: Date

    var id: String { uri }

    var score: Int {
        copyCount + listCount
    }
}
