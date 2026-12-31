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
    /// What was done with the book, its friend request settled. Each action is done once per opening.
    var doneActions: Set<AppClipAction> = []
    /// The account the last action touched waits for, if any.
    var accountRequest: AppClipAccountRequest?
    var failure: AppClipActionFailure?
    /// What to say of the last action done, until it has been read.
    var confirmation: AppClipConfirmation?
    /// What became of the friend request, once it has been settled.
    var friendRequest: AppClipFriendRequestOutcome?

    /// Whether something was done with the book.
    var hasActed: Bool {
        doneActions.isEmpty == false
    }

    /// Whether the switch still means something: the request leaves with the first action.
    var offersFriendRequest: Bool {
        hasActed == false
    }

    /// Whether the sender has a request of mine waiting.
    var isFriendRequestWaiting: Bool {
        friendRequest == .sent || friendRequest == .alreadySent
    }

    /// What the confirmation says of the friend request: the action it left with, and no other.
    var confirmedFriendRequest: AppClipFriendRequestOutcome? {
        doneActions.count == 1 ? friendRequest : nil
    }

    /// The actions `book` still has a button for: neither done, nor meaningless for it.
    func actions(for book: AppClipBook) -> [AppClipAction] {
        AppClipAction.allCases.filter { action in
            doneActions.contains(action) == false && (action != .addToRecommendations || book.listableWorkURI != nil)
        }
    }

    /// Whether nothing is left to do with `book`, nor to say of what was done.
    func isSettled(for book: AppClipBook) -> Bool {
        actions(for: book).isEmpty && confirmation == nil && failure == nil
    }

    /// Whether `action` may start.
    func isOpen(
        to action: AppClipAction,
        for book: AppClipBook
    ) -> Bool {
        runningAction == nil && actions(for: book).contains(action)
    }

    /// Files as done what `confirmation` says.
    mutating func finish(_ confirmation: AppClipConfirmation) {
        doneActions.insert(confirmation.action)
        self.confirmation = confirmation
        runningAction = nil
    }
}
