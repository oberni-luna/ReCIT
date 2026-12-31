//
//  BookAddToInventorySection.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 20/12/2026.
//

import SwiftUI

/// « Ajouter à l'inventaire » on the book screen, under the summary and the authors, for an
/// edition nobody I know has: a section of its own, the primary button on the screen's ground.
/// It spins while `onAdd` runs, or while the book is being added from elsewhere.
struct BookAddToInventorySection: View {
    var isRunning: Bool = false
    let onAdd: () async -> Void

    var body: some View {
        Section {
            AsyncButton(
                action: onAdd,
                actionOptions: [.showProgressView, .disableButton],
                isRunning: isRunning,
                label: {
                    Text("action.add_to_inventory")
                        .frame(maxWidth: .infinity)
                }
            )
            .buttonStyle(.primary())
            .accessibilityIdentifier(AccessibilityID.add)
            .listRowInsets(.init())
            .listRowBackground(Color.clear)
        }
    }
}

private extension BookAddToInventorySection {
    enum AccessibilityID {
        static let add: String = "e2e.book.addToInventory.cta"
    }
}

#Preview {
    List {
        BookAddToInventorySection {
            try? await Task.sleep(for: .seconds(2))
        }
    }
    .applyListBackground(.backgroundForm)
}
