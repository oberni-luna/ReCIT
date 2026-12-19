//
//  NetworkActivityView.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftData
import SwiftUI

/// Réseau › Activité: what moves among my friends and my groups — the work that circulates now,
/// my friends' latest books, the palmarès, and the newest lists. Sections only, like the two
/// other segments, so it slots under the segmented control of `NetworkView`'s list. Read from the
/// store through `@Query` (ADR 0001): nothing is fetched to draw it.
struct NetworkActivityView: View {
    @Binding var path: NavigationPath

    @Environment(UserModel.self) private var userModel: UserModel
    @Environment(GroupModel.self) private var groupModel: GroupModel
    @Environment(SyncStatusStore.self) private var syncStatus: SyncStatusStore

    @Query private var users: [User]
    @Query private var storedGroups: [StoredGroup]
    @Query(sort: \InventoryItem.created, order: .reverse) private var items: [InventoryItem]
    @Query private var lists: [EntityList]
    @Query private var works: [Work]

    var body: some View {
        let myUserId: String? = userModel.myUser?._id
        let members: NetworkMembers = .init(
            users: users,
            storedGroups: storedGroups,
            myUserId: myUserId,
            groupModel: groupModel
        )

        if syncStatus.shouldShowPlaceholder(.community) {
            Section {
                SyncingInlineRow()
            }
        } else if members.isEmpty {
            ActivityInvitationSection {
                path.append(NavigationDestination.addFriends)
            }
        } else {
            ActivitySections(
                feed: .init(
                    friends: members.friends,
                    groups: members.groups,
                    items: items,
                    lists: lists,
                    works: works,
                    myUserId: myUserId
                ),
                path: $path
            )
        }
    }
}

#Preview(traits: .modifier(ActivityPreviewStore())) {
    @Previewable @State var path: NavigationPath = .init()
    NavigationStack {
        List {
            NetworkActivityView(path: $path)
                .textCase(nil)
        }
        .applyListBackground(.backgroundDefault)
        .navigationTitle("nav.network")
    }
}
