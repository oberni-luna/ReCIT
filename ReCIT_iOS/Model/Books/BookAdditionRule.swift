//
//  BookAdditionRule.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// Whether « Ajouter à l'inventaire » is offered for a book. A copy missing from the store says
/// nothing until my inventory has been synced once. An offer is no proof that I have no copy:
/// inventaire.io is asked before one is created.
nonisolated struct BookAdditionRule: Equatable, Sendable {
    /// Whether the book screen and the « … » menu offer to add the book.
    let isOffered: Bool

    /// - Parameters:
    ///   - isFirstSyncRunning: whether the first sync of my inventory is running. It may have
    ///     landed already: the store says so before an open screen has its books.
    ///   - hasBeenSynced: whether a sync of my inventory has ever landed.
    ///   - hasSyncEnded: whether a sync of my inventory has ended since the session opened,
    ///     landed or not.
    ///   - ownsCopy: whether the store holds a copy of mine, or inventaire.io has said I have one.
    ///   - isBeingAdded: whether the book is being added right now.
    init(
        isFirstSyncRunning: Bool,
        hasBeenSynced: Bool,
        hasSyncEnded: Bool,
        ownsCopy: Bool,
        isBeingAdded: Bool
    ) {
        let isInventoryRead: Bool = isFirstSyncRunning == false && (hasBeenSynced || hasSyncEnded)
        isOffered = isInventoryRead && ownsCopy == false && isBeingAdded == false
    }
}
