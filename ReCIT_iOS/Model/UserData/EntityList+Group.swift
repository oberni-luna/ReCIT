//
//  EntityList+Group.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import Foundation

extension EntityList {
    /// Whom a list of « Dans mon réseau » is shown under: the friend who made it, else the first
    /// of my groups, by name, whose admins or members include its maker. inventaire.io sends a
    /// list seen through a group without its `group:` key, so the group is the one I share with
    /// the maker.
    ///
    /// - Parameters:
    ///   - myUserId: The signed-in reader's id.
    ///   - friendsById: My friends, by id. A friend's list shows the friend, never a group.
    ///   - groups: The groups I belong to.
    /// - Returns: The owner, or `nil` for one of my lists or a stranger's.
    func networkOwner(
        myUserId: String?,
        friendsById: [String: User],
        groups: [ReaderGroup]
    ) -> NetworkListOwner? {
        friendCreator(myUserId: myUserId, friendsById: friendsById).map(NetworkListOwner.friend)
            ?? sharedGroup(myUserId: myUserId, groups: groups).map(NetworkListOwner.group)
    }

    private func sharedGroup(
        myUserId: String?,
        groups: [ReaderGroup]
    ) -> ReaderGroup? {
        guard let creatorId, creatorId != myUserId else { return nil }
        return groups
            .filter { $0.role(of: creatorId)?.belongs == true }
            .min { $0.name.localizedStandardCompare($1.name) == .orderedAscending }
    }
}
