//
//  UserRelation+Invitation.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 21/12/2026.
//

extension UserRelation {
    /// Whether a Lien d'invitation still has something to offer: not friends yet, and no request
    /// of mine waiting. A request of theirs counts: « Ajouter à mes ami·es » then makes the
    /// friendship at once.
    var isOpenToInvitation: Bool {
        switch self {
        case .none, .requestReceived:
            true
        case .friend, .requestSent:
            false
        }
    }
}
