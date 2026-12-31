//
//  InventoryItem+Sharing.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

extension InventoryItem {
    /// Whether the copy is `owner`'s, to lend, and seen by someone else: what a link to the book
    /// needs to name it. A copy without a visibility key counts as seen by its owner alone.
    func isBorrowable(from owner: User?) -> Bool {
        ownerId == owner?._id && transaction == .lending && visibility.isEmpty == false
    }
}
