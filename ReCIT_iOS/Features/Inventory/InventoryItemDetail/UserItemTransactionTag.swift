//
//  UserItemTransactionTag.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 02/01/2027.
//

import SwiftUI

/// What a reader offers to do with their copy, as a tag on one line.
struct UserItemTransactionTag: View {
    let transaction: TransactionType

    var body: some View {
        transaction.label
            .labelStyle(.tag)
            .lineLimit(1)
    }
}

#Preview {
    UserItemTransactionTag(transaction: .inventorying)
}
