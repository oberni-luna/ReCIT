//
//  NewItemDTO+Addition.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

extension NewItemDTO {
    /// What a book enters the inventory as, wherever it is added from: inventoried, and seen by
    /// my friends.
    static let additionTransaction: TransactionType = .inventorying
    static let additionVisibility: [VisibilityAttributes] = [.friends]

    /// A copy nobody has written anything on yet.
    init(
        entity: String,
        transaction: TransactionType = Self.additionTransaction,
        visibility: [VisibilityAttributes] = Self.additionVisibility
    ) {
        self.init(
            entity: entity,
            details: nil,
            notes: nil,
            transaction: transaction.rawValue,
            visibility: visibility.map(\.rawValue),
            shelves: []
        )
    }
}
