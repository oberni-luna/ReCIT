//
//  TransactionModel+ReadStatus.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 02/01/2027.
//

import SwiftData

extension TransactionModel {
    /// Marks the whole Échange as read on the reader's side, here at once, then on inventaire.io.
    /// Nothing is sent when it is read already. A failure puts the dot back and says nothing:
    /// opening the Échange again asks again.
    @discardableResult
    func markAsRead(
        _ transaction: UserTransaction,
        by reader: User,
        modelContext: ModelContext
    ) -> Task<Void, Never>? {
        let readerId: String = reader._id
        let transactionId: String = transaction._id
        guard transaction.isRead(by: readerId) == false else { return nil }

        return optimistic(
            modelContext,
            subjects: [transaction],
            apply: { transaction.setRead(true, by: readerId) },
            revert: { transaction.setRead(false, by: readerId) },
            request: { [weak self] in
                try await self?.putAsRead(transactionId: transactionId)
            },
            reportsFailure: false
        )
    }
}
