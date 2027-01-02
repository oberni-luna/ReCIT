//
//  Transaction.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 09/02/2026.
//
import Foundation
import SwiftData

@Model
public class UserTransaction: Identifiable, Equatable, Hashable {
    @Attribute(.unique) var _id: String
    var _rev: String
    var item: InventoryItem
    var owner: User
    var requester: User
    var type: TransactionType
    var created: Date
    var state: TransactionState
    var actions: [TransactionAction]
    var readStatus: MessageReadStatus

    @Relationship(deleteRule: .cascade, inverse: \TransactionMessage.transaction) var messages: [TransactionMessage]

    var isCurrent: Bool {
        !state.isFinished(for: type)
    }

    var lastActionDate: Date {
        self.actions
            .sorted(by: { $0.timestamp < $1.timestamp })
            .last?.timestamp ?? created
    }

    init(_id: String, _rev: String, item: InventoryItem, owner: User, requester: User, type: TransactionType, created: Date, messages: [TransactionMessage], state: TransactionState, actions: [TransactionAction], readStatus: MessageReadStatus) {
        self._id = _id
        self._rev = _rev
        self.item = item
        self.owner = owner
        self.requester = requester
        self.type = type
        self.created = created
        self.messages = messages
        self.state = state
        self.actions = actions
        self.readStatus = readStatus
    }

    enum TransactionState: String, Codable, Hashable {
        case requested
        case accepted
        case confirmed
        case returned
        case declined
        case cancelled

        /// Whether a transaction of that type is over in this state: no further transition is
        /// possible and users can no longer act on it. Once confirmed, only a copy lent is still
        /// to come back: inventaire.io refuses `returned` on one given or sold.
        func isFinished(for type: TransactionType) -> Bool {
            switch self {
            case .returned, .declined, .cancelled:
                true
            case .confirmed:
                type != .lending
            case .requested, .accepted:
                false
            }
        }
    }

    struct TransactionAction: Codable, Equatable {
        var action: TransactionState
        var timestamp: Date
    }

    /// Per side, `true` once that side has read the transaction, as inventaire.io keeps it: each
    /// message and state change sets its author's side to `true` and the other one to `false`.
    struct MessageReadStatus: Codable, Equatable {
        var owner: Bool
        var requester: Bool
    }
}

extension UserTransaction {
    static func mock(
        id: String = "transaction-1",
        rev: String = "1",
        item: InventoryItem = .init(
            _id: "item-1",
            _rev: "1",
            transaction: .lending,
            visibility: [.public],
            ownerId: "camille",
            created: .init(timeIntervalSince1970: 0),
            updated: nil,
            busy: nil,
            edition: .init(uri: "isbn:9782070360024", title: "L'Étranger", lang: "fr", authorNames: ["Albert Camus"])
        ),
        owner: User = .init(
            _id: "camille",
            _rev: "1",
            username: "Camille",
            email: nil,
            position: nil,
            avatarURLValue: nil,
            itemCount: 0
        ),
        requester: User = .init(
            _id: "me",
            _rev: "1",
            username: "Moi",
            email: nil,
            position: nil,
            avatarURLValue: nil,
            itemCount: 0
        ),
        type: TransactionType = .lending,
        created: Date = .init(timeIntervalSince1970: 0),
        messages: [TransactionMessage] = [],
        state: TransactionState = .requested,
        actions: [TransactionAction] = [],
        readStatus: MessageReadStatus = .init(owner: true, requester: true)
    ) -> UserTransaction {
        .init(
            _id: id,
            _rev: rev,
            item: item,
            owner: owner,
            requester: requester,
            type: type,
            created: created,
            messages: messages,
            state: state,
            actions: actions,
            readStatus: readStatus
        )
    }
}
