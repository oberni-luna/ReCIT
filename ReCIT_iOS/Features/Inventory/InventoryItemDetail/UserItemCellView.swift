//
//  UserItemCellView.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 16/01/2026.
//

import SwiftUI

struct UserItemCellView: View {
    @Environment(UserModel.self) private var userModel
    @Environment(InventoryModel.self) private var inventoryModel

    @Bindable var item: InventoryItem

    var body: some View {
        // Same guard as `InventoryCell`, for the same reason: this row reads `item.transaction`
        // and `item.details` off an item it does not own, and a sync can take that item away
        // under it. See `PersistentModel+StillInTheStore` and issue 0065.
        if item.isStillInTheStore, let owner = item.owner {
            othersItemCellView(owner: owner)
        }
    }

    @ViewBuilder
    func othersItemCellView(owner: User) -> some View {
        VStack(alignment: .leading, spacing: .small) {
            HStack(alignment: .center, spacing: .small) {
                AvatarThumbnail(.reader(username: owner.username), imageUrl: owner.avatarURLValue)
                VStack(alignment: .leading, spacing: .small) {
                    Text(owner.username)
                        .textStyle(.content400Bold)
                        .foregroundStyle(.foregroundDefault)

                    // Neither ever wraps: the tag goes under the date when both do not fit on a line.
                    ViewThatFits(in: .horizontal) {
                        HStack(alignment: .firstTextBaseline, spacing: .small) {
                            UserItemSinceDate(date: item.created)
                            UserItemTransactionTag(transaction: item.transaction)
                        }
                        VStack(alignment: .leading, spacing: .xSmall) {
                            UserItemSinceDate(date: item.created)
                            UserItemTransactionTag(transaction: item.transaction)
                        }
                    }
                }
            }
            if !item.details.isEmpty {
                Text(item.details)
                    .textStyle(.content300)
                    .foregroundStyle(.foregroundDefault)
            }
        }
    }
}
