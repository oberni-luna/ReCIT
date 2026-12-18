//
//  EntityList+Group.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import Foundation

extension EntityList {
    /// The group a list of « Dans mon réseau » is labelled with: the first of my groups, by name,
    /// whose admins or members include its maker. inventaire.io sends a list seen through a group
    /// without its `group:` key, so the group is the one I share with the maker.
    ///
    /// - Parameters:
    ///   - myUserId: The signed-in reader's id.
    ///   - friendsById: My friends, by id. A friend's list shows the friend, never a group.
    ///   - groups: The groups I belong to.
    /// - Returns: The group, or `nil` for one of my lists, a friend's, or a stranger's.
    func sharedGroup(
        myUserId: String?,
        friendsById: [String: User],
        groups: [ReaderGroup]
    ) -> ReaderGroup? {
        guard let creatorId, creatorId != myUserId, friendsById[creatorId] == nil else { return nil }
        return groups
            .filter { $0.memberIds.contains(creatorId) }
            .min { $0.name.localizedStandardCompare($1.name) == .orderedAscending }
    }
}
