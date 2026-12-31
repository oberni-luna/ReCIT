//
//  AppClipProgress.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// How far the actions on one opened book have got.
struct AppClipProgress: Equatable, Sendable {
    var runningAction: AppClipAction?
    /// The account the last action touched waits for, if any.
    var accountRequest: AppClipAccountRequest?
    var failure: AppClipActionFailure?
    var isBookInInventory: Bool = false
    /// What became of the friend request, once it has been settled.
    var friendRequest: AppClipFriendRequestOutcome?

    /// Whether the switch still means something: the request leaves with the first action.
    var offersFriendRequest: Bool {
        isBookInInventory == false && friendRequest == nil
    }

    /// Whether the sender has a request of mine waiting.
    var isFriendRequestWaiting: Bool {
        friendRequest == .sent || friendRequest == .alreadySent
    }
}
