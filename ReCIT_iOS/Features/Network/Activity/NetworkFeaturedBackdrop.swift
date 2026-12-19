//
//  NetworkFeaturedBackdrop.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/12/2026.
//

import SwiftData
import SwiftUI

/// The cover of « Le livre de la semaine », blurred behind every segment of Réseau, whichever
/// is shown: read from the store as Activité reads it, so Ami·es and Groupes carry it too.
/// Nothing when no book is featured.
struct NetworkFeaturedBackdrop: View {
    @Environment(UserModel.self) private var userModel: UserModel
    @Environment(GroupModel.self) private var groupModel: GroupModel

    @Query private var users: [User]
    @Query private var storedGroups: [StoredGroup]
    @Query(sort: \InventoryItem.created, order: .reverse) private var items: [InventoryItem]
    @Query private var lists: [EntityList]
    @Query private var works: [Work]

    var body: some View {
        let myUserId: String? = userModel.myUser?._id
        let members: NetworkMembers = .init(
            users: users,
            storedGroups: storedGroups,
            myUserId: myUserId,
            groupModel: groupModel
        )

        ActivityBackdrop(
            imageUrl: members.isEmpty ? nil : NetworkActivityFeed(
                friends: members.friends,
                groups: members.groups,
                items: items,
                lists: lists,
                works: works,
                myUserId: myUserId
            )
            .featured(at: .now)?
            .imageUrl
        )
    }
}

#Preview(traits: .modifier(ActivityPreviewStore())) {
    NetworkFeaturedBackdrop()
}
