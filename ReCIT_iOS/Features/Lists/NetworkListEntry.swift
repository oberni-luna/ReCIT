//
//  NetworkListEntry.swift
//  ReCIT_iOS
//
//  One row of « Dans mon réseau » in the Lists tab: a list of my network, and the friend who made
//  it or the group I share with its maker, which heads the row.
//

import SwiftData

nonisolated struct NetworkListEntry: Identifiable {
    let list: EntityList
    let owner: NetworkListOwner

    var id: PersistentIdentifier { list.id }
}
