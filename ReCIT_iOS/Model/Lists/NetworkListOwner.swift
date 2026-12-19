//
//  NetworkListOwner.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import Foundation

/// Whom a list of « Dans mon réseau » is shown under: the friend who made it, or, when its maker
/// is not my friend, the group I share with them.
nonisolated enum NetworkListOwner: Equatable {
    case friend(User)
    case group(ReaderGroup)

    /// What heads the list's row before the count: the friend's username, or the group's name.
    var name: String {
        switch self {
        case let .friend(friend): friend.username
        case let .group(group): group.name
        }
    }

    /// Whom the list is shown under, by id, for the digest that leaves the actor.
    var digest: NetworkActivityDigest.ListOwner {
        switch self {
        case let .friend(friend): .friend(friend._id)
        case let .group(group): .group(group.id)
        }
    }
}
