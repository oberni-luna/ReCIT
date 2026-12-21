//
//  User.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 21/08/2025.
//

import Foundation
import SwiftData

public struct Coordinates: Codable, Equatable {
    let latitude: Double
    let longitude: Double
}

@Model
public class User: Identifiable, Equatable {
    @Attribute(.unique) var _id: String
    var _rev: String
    var username: String
    var email: String?
    var position: Coordinates?
    var avatarURLValue: String?
    var lastItemAdded: Double = 0
    var itemCount: Int = 0
    /// When the account was opened, in milliseconds, or `nil` if the server has not said.
    ///
    /// Optional for the same reason as `relationRawValue` below: a lightweight migration does
    /// not write a Swift default into the rows already in the store, so a non-optional property
    /// added here would trap on the first read of every existing install.
    var created: Double?
    /// The few lines the reader wrote about themself, or `nil` if the server has not said.
    /// Optional for the reason `created` is.
    var bio: String?
    /// Timestamp (ms) of the last successful inventory sync, or `nil` if this
    /// user's inventory has never been synced. Used to show a syncing placeholder
    /// instead of an ambiguous empty inventory.
    var lastInventorySync: Double?
    /// Backing store for `relation`, and the reason it is a `String?` rather than the enum.
    ///
    /// SwiftData does not write a property's Swift default into the store when a lightweight
    /// migration adds that property to an existing database: the rows already there get a NULL,
    /// and the next read force-casts it to the enum and traps with « Could not cast value of
    /// type 'Swift.Optional<Any>' to 'UserRelation' ». Every install that predates issue 0083
    /// crashed on the first save after launch. An optional raw value is legally NULL, so the
    /// old rows load, and `relation` turns the missing value into `.none` — which is also what
    /// the next `GET /api/relations` would have written anyway.
    private var relationRawValue: String?

    /// Where I stand with this reader, as of the last `GET /api/relations`. Server state,
    /// rewritten whole at every sync — see `UserRelation`. Never merged from a user payload:
    /// `/api/users/by-ids` knows nothing of relations, and a sparse answer must not demote a
    /// friend to a stranger.
    ///
    /// Computed, so it is not itself persisted — filter and sort in Swift, never in a
    /// `#Predicate`, which can only see `relationRawValue`.
    var relation: UserRelation {
        get { relationRawValue.flatMap(UserRelation.init(rawValue:)) ?? UserRelation.none }
        set { relationRawValue = newValue.rawValue }
    }
    @Relationship(deleteRule: .cascade, inverse: \InventoryItem.owner) var items: [InventoryItem] = []

    init(
        _id: String,
        _rev: String,
        username: String,
        email: String?,
        position: Coordinates?,
        avatarURLValue: String?,
        itemCount: Int,
        lastItemAdded: Double = 0,
        created: Double? = nil,
        bio: String? = nil
    ) {
        self._id = _id
        self._rev = _rev
        self.username = username
        self.email = email
        self.position = position
        self.avatarURLValue = avatarURLValue
        self.itemCount = itemCount
        self.lastItemAdded = lastItemAdded
        self.created = created
        self.bio = bio
    }

    /// The day the account was opened, for a view to format. `nil` when the server has not said
    /// — which is what makes the cell draw one line rather than invent a date.
    var createdDate: Date? {
        created.map { Date(timeIntervalSince1970: $0 / 1000) }
    }

    public static func == (lhs: User, rhs: User) -> Bool {
        lhs._id == rhs._id && lhs._rev == rhs._rev
    }

    /// Merges a freshly fetched user into this one, in place.
    ///
    /// The merge used to be gated on `_rev` changing, and so never ran: inventaire's user
    /// payloads (`/api/user`, `/api/users/by-ids`) carry no `_rev` at all, so both sides read
    /// `""` and every sync was a no-op. A user stored once was frozen for good — which is why
    /// the profile's item count stayed put even across a relaunch, and why `lastItemAdded`
    /// never moved, leaving `InventoryModel.syncInventory` convinced there was nothing new to
    /// fetch after the first sync.
    ///
    /// Fields the server omits are left alone (ADR 0001): a sparse payload must not wipe good
    /// local data. `itemCount` and `lastItemAdded` are always written, because an absent
    /// snapshot genuinely means "no items visible to you".
    public func update(with user: User) {
        if user._rev.isEmpty == false {
            self._rev = user._rev
        }
        self.username = user.username
        if let email = user.email {
            self.email = email
        }
        if let position = user.position {
            self.position = position
        }
        if let avatarURLValue = user.avatarURLValue {
            self.avatarURLValue = avatarURLValue
        }
        if let created = user.created {
            self.created = created
        }
        if let bio = user.bio {
            self.bio = bio
        }
        self.itemCount = user.itemCount
        self.lastItemAdded = user.lastItemAdded
    }

    /// `picture` goes through the rule `APIService.absoluteImageUrl` applies to every other image
    /// (`AbsoluteImageURL`): an `/img/...` path is put after `baseUrl`, an absolute url is kept.
    /// It used to be glued after `baseUrl` whatever its shape. An empty `picture` is no picture,
    /// so the avatar falls back to initials instead of fetching the bare base url.
    convenience init(userDTO: UserDTO, baseUrl: String) {
        let position: Coordinates? = if let positionArray = userDTO.position, positionArray.count == 2 {
            Coordinates(latitude: positionArray[0], longitude: positionArray[1])
        } else { nil }
        let picture: String? = userDTO.picture.flatMap { $0.isEmpty ? nil : $0 }

        self.init(
            _id: userDTO._id,
            _rev: userDTO._rev ?? "",
            username: userDTO.username,
            email: userDTO.email,
            position: position,
            avatarURLValue: AbsoluteImageURL.resolve(picture, baseUrl: baseUrl),
            itemCount: userDTO.snapshot?.values.map { $0.`items:count` }.max() ?? 0,
            lastItemAdded: userDTO.snapshot?.values.map { $0.`items:last-add` ?? 0 }.max() ?? 0,
            created: userDTO.created,
            bio: userDTO.bio
        )
    }
}

extension User {
    static func mock(
        id: String = "user-1",
        rev: String = "1",
        username: String = "maxlath",
        email: String? = nil,
        position: Coordinates? = nil,
        avatarURLValue: String? = nil,
        itemCount: Int = 0,
        lastItemAdded: Double = 0,
        created: Double? = nil,
        bio: String? = nil,
        relation: UserRelation = .none
    ) -> User {
        let user: User = .init(
            _id: id,
            _rev: rev,
            username: username,
            email: email,
            position: position,
            avatarURLValue: avatarURLValue,
            itemCount: itemCount,
            lastItemAdded: lastItemAdded,
            created: created,
            bio: bio
        )
        user.relation = relation
        return user
    }
}
