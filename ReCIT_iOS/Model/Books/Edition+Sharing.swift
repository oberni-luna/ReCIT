//
//  Edition+Sharing.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 31/12/2026.
//

import Foundation

extension Edition {
    /// The copy a link to this edition names: of `owner`'s copies still in the store, the first by
    /// id that can be borrowed. `items` has no order, and `owner` may have several copies.
    func borrowableCopy(from owner: User?) -> InventoryItem? {
        items
            .filter { $0.isStillInTheStore && $0.isBorrowable(from: owner) }
            .min { $0._id < $1._id }
    }
}
