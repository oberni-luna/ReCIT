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
    let modelContext: ModelContext
    let snackBar: SnackBarAction

    func add(_ edition: Edition) async {
        guard let myUser = userModel.myUser else {
            show(String(localized: "edition.error.no_user"))
            return
        }

        do {
            _ = try await inventoryModel.postNewItem(
                modelContext: modelContext,
                entityUri: edition.uri,
                transaction: NewItemDTO.additionTransaction,
                visibility: NewItemDTO.additionVisibility,
                forUser: myUser
            )
            show(String(localized: "edition.added_to_inventory"))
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
