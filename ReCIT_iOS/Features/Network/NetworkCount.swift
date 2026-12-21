//
//  NetworkCount.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 21/12/2026.
//

import Foundation

/// How many books and lists my network holds, mine included: what Réseau says under its title.
///
/// The books of my friends and of my groups' members are not in the store, their snapshot count
/// is: each of them adds their `itemCount`, once, however many groups we share. Mine come from
/// the caller, counted locally. The lists are those the Lists tab shows, mine and « Dans mon
/// réseau ».
nonisolated struct NetworkCount: Equatable, Sendable {
    let books: Int
    let lists: Int

    /// No book and no list: nothing to say.
    var isEmpty: Bool {
        books == 0 && lists == 0
    }

    /// - Parameters:
    ///   - myBooks: My own books.
    ///   - users: Every reader the store holds. Those neither friends nor members of one of
    ///     `groups` are left out, and so am I.
    ///   - groups: The groups I belong to.
    ///   - lists: Every list the store holds.
    ///   - myUserId: The signed-in reader.
    init(
        myBooks: Int,
        users: [User],
        groups: [ReaderGroup],
        lists: [EntityList],
        myUserId: String?
    ) {
        let stored: [User] = users.filter(\.isStillInTheStore)
        let friends: [User] = stored.filter { $0.relation == .friend }
        let members: Set<String> = .init(groups.flatMap(\.memberIds))
        let readers: [User] = stored.filter { user in
            user._id != myUserId && (user.relation == .friend || members.contains(user._id))
        }
        let sections: ListsTabSections = .init(
            lists: lists,
            myUserId: myUserId,
            friends: friends,
            groups: groups
        )

        books = myBooks + readers.reduce(0) { $0 + $1.itemCount }
        self.lists = sections.mine.count + sections.network.count
    }

    /// My books as Réseau counts them: the local store once my inventory has synced, because it
    /// follows every add and delete; my snapshot count before, the only figure there is yet.
    static func myBooks(
        myUser: User?,
        localCount: Int
    ) -> Int {
        guard let myUser, myUser.lastInventorySync == nil else { return localCount }

        return myUser.itemCount
    }
}
