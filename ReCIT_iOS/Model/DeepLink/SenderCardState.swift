//
//  SenderCardState.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

/// What the « Partagé par » card says of the reader who sent a book's link, or `nil` when there is
/// no card: the link is my own, or my relations have not landed yet, when everyone reads as a
/// stranger. The link proves nothing about who sent it, so no state changes a relation by itself.
nonisolated enum SenderCardState: Equatable, Sendable {
    /// Not friends: « Ajouter à mes ami·es », which accepts their request when they sent me one.
    case canBeAdded
    /// My request is waiting for their answer: « Demande envoyée ».
    case requestSent
    /// Friends: the name alone.
    case friend

    /// - Parameters:
    ///   - senderId: The id of the reader the link names.
    ///   - myUserId: My id, `nil` while unknown.
    ///   - relation: Where I stand with them.
    ///   - relationsAreSynced: Whether `relation` can be trusted.
    init?(
        senderId: String,
        myUserId: String?,
        relation: UserRelation,
        relationsAreSynced: Bool
    ) {
        guard let myUserId, senderId != myUserId, relationsAreSynced else { return nil }
        self = switch relation {
        case .none, .requestReceived:
            .canBeAdded
        case .requestSent:
            .requestSent
        case .friend:
            .friend
        }
    }
}
