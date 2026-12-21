//
//  NetworkCountReader.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 21/12/2026.
//

import SwiftData
import SwiftUI

/// Reads « 1 236 livres • 17 listes » off the store and hands it to `content`, `nil` while my
/// network holds neither a book nor a list. The subtitle of Réseau and the foot of its list both
/// read it here, so they never disagree.
struct NetworkCountReader<Content: View>: View {
    private let myUser: User?
    private let content: (Text?) -> Content

    @Query private var myItems: [InventoryItem]
    @Query private var users: [User]
    @Query private var storedGroups: [StoredGroup]
    @Query private var lists: [EntityList]

    @Environment(GroupModel.self) private var groupModel: GroupModel

    init(
        myUser: User?,
        @ViewBuilder content: @escaping (Text?) -> Content
    ) {
        self.myUser = myUser
        self.content = content

        let ownerId: String = myUser?._id ?? ""
        _myItems = Query(filter: #Predicate { $0.ownerId == ownerId })
    }

    var body: some View {
        content(text)
    }

    private var count: NetworkCount {
        .init(
            myBooks: NetworkCount.myBooks(myUser: myUser, localCount: myItems.count),
            users: users,
            groups: groupModel.myGroups(from: storedGroups).mine,
            lists: lists,
            myUserId: myUser?._id
        )
    }

    private var text: Text? {
        let count: NetworkCount = count
        guard !count.isEmpty else { return nil }

        return Text("network.count \(count.books) \(count.lists)")
    }
}

#Preview(traits: .modifier(ActivityPreviewStore())) {
    NetworkCountReader(myUser: nil) { text in
        text ?? Text(verbatim: "—")
    }
}
