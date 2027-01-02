//
//  UserTransaction+ReadStatus.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 06/11/2026.
//

extension UserTransaction {
    /// Read by the reader whose id is `userId`, on whichever side of the Échange they stand:
    /// the rule a tinted dot is drawn by, wherever one says an Échange waits to be read — on its
    /// row (`TransactionCellView`) and after « Échanges • N » on a friend's profile. Someone on
    /// neither side has nothing to read.
    func isRead(by userId: String?) -> Bool {
        if requester._id == userId {
            readStatus.requester
        } else if owner._id == userId {
            readStatus.owner
        } else {
            true
        }
    }

    /// Sets the side `userId` stands on, and leaves the other reader's alone.
    func setRead(
        _ isRead: Bool,
        by userId: String
    ) {
        if requester._id == userId {
            readStatus.requester = isRead
        } else if owner._id == userId {
            readStatus.owner = isRead
        }
    }
}
