//
//  NetworkMembers.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/12/2026.
//

import Foundation

/// The readers Activité follows, read from the store: my friends, and the groups I belong to.
@MainActor
struct NetworkMembers {
    let friends: [User]
    let groups: [ReaderGroup]

    var isEmpty: Bool { friends.isEmpty && groups.isEmpty }

    init(
        users: [User],
        storedGroups: [StoredGroup],
        myUserId: String?,
        groupModel: GroupModel
    ) {
        friends = users.filter { $0._id != myUserId && $0.relation == .friend }
        groups = groupModel.myGroups(from: storedGroups).mine
    }
}
