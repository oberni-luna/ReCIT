//
//  BookInventoryAddition.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 20/12/2026.
//

import LBSnackBar
import SwiftData
import SwiftUI

/// Adds an edition to my inventory, from the book's « … » menu and from the book screen's
/// « Ajouter à l'inventaire » button. Not optimistic: the copy is stored once inventaire.io has
/// created it, and the screen shows it from the store; the SnackBar says how it went.
@MainActor
struct BookInventoryAddition {
    let inventoryModel: InventoryModel
    let userModel: UserModel
    let syncStatus: SyncStatusStore
    let modelContext: ModelContext
    let snackBar: SnackBarAction

    /// Whether the book screen and the « … » menu offer to add `edition`. Never while my user is
    /// unknown: nothing then tells my copy from someone else's.
    func isOffered(for edition: Edition) -> Bool {
        guard let myUser = userModel.myUser else { return false }
        let isInStore: Bool = edition.items.contains { $0.isStillInTheStore && $0.ownerId == myUser._id }
        let rule: BookAdditionRule = .init(
            isFirstSyncRunning: inventoryModel.firstSyncProgress[myUser._id] != nil,
            hasBeenSynced: myUser.lastInventorySync != nil,
            hasSyncEnded: syncStatus.hasMyInventorySyncEnded,
            ownsCopy: isInStore || inventoryModel.isKnownHeld(editionURI: edition.uri, userID: myUser._id),
            isBeingAdded: isAdding(edition)
        )
        return rule.isOffered
    }

    /// Whether `edition` is being added right now, from here or from elsewhere.
    func isAdding(_ edition: Edition) -> Bool {
        inventoryModel.editionsBeingAdded.contains(edition.uri)
    }

    /// Adds a copy of `edition`, unless inventaire.io already has one of mine or cannot say.
    func add(_ edition: Edition) async {
        guard let myUser = userModel.myUser else {
            show(String(localized: "edition.error.no_user"))
            return
        }

        do {
            let outcome: BookAdditionOutcome = try await inventoryModel.addBook(
                editionURI: edition.uri,
                forUser: myUser,
                modelContext: modelContext
            )
            switch outcome {
            case .added: show(String(localized: "edition.added_to_inventory"))
            case .alreadyHeld: show(String(localized: "edition.already_in_inventory"))
            case .ignored: break
            }
        } catch {
            snackBar.show { SnackBarView.error(error) }
        }
    }

    private func show(_ title: String) {
        snackBar.show {
            SnackBarView(title: title, onDismiss: nil)
        }
    }
}
