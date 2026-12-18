//
//  ListsTabSections.swift
//  ReCIT_iOS
//
//  What the Lists tab shows, from everything the store holds: « Mes listes », by name, then
//  « Dans mon réseau », my friends' lists and those of my groups' members, mixed, the most
//  recently changed first — what they have just done, as « Chez mes amis » in Recherche.
//
//  A friend is a reader whose relation is `.friend`, and their lists show them even when we share
//  a group; a member's show the group (`sharedGroup`). A stranger whose profile I opened, or a
//  member of a group I left, has lists in the store too, and they stay out. The search keeps the
//  lists whose name holds the text, in both sections.
//

import Foundation

struct ListsTabSections {
    let mine: [EntityList]
    let network: [NetworkListEntry]

    var isEmpty: Bool {
        mine.isEmpty && network.isEmpty
    }

    init(
        lists: [EntityList],
        myUserId: String?,
        friends: [User],
        groups: [ReaderGroup] = [],
        searchText: String = ""
    ) {
        let stored: [EntityList] = lists.filter(\.isStillInTheStore)
        let matching: [EntityList] = if searchText.isEmpty {
            stored
        } else {
            stored.filter { $0.name.localizedStandardContains(searchText) }
        }
        let friendsById: [String: User] = User.byId(friends)

        mine = matching
            .filter { $0.isCreated(byMe: myUserId) }
            .sorted { $0.name.localizedStandardCompare($1.name) == .orderedAscending }
        network = matching
            .compactMap { list in
                let owner: NetworkListOwner? = list.friendCreator(myUserId: myUserId, friendsById: friendsById).map { .friend($0) }
                    ?? list.sharedGroup(myUserId: myUserId, friendsById: friendsById, groups: groups).map { .group($0) }
                return owner.map { NetworkListEntry(list: list, owner: $0) }
            }
            .sorted { $0.list.lastChanged > $1.list.lastChanged }
    }
}
