//
//  AppClipFriendRequestOutcome.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// What became of the friend request the « Partagé par » card offers.
enum AppClipFriendRequestOutcome: Equatable, Sendable {
    /// The request left, and waits for the sender.
    case sent
    /// The sender had asked first, and their request is accepted.
    case accepted
    /// The request was already waiting for the sender.
    case alreadySent
    /// Nobody to ask: the sender is a friend already, or is me.
    case unneeded
}
