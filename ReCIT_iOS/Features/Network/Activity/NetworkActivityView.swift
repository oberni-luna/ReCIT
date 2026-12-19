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
/// other segments, so it slots under the segmented control of `NetworkView`'s list, which reads
/// the store (ADR 0001) and hands the feed in: nothing is fetched to draw it.
struct NetworkActivityView: View {
    /// `nil` while I have neither friends nor groups.
    let feed: NetworkActivityFeed?

    @Binding var path: NavigationPath

    @Environment(SyncStatusStore.self) private var syncStatus: SyncStatusStore

    var body: some View {
        if syncStatus.shouldShowPlaceholder(.community) {
            Section {
                SyncingInlineRow()
            }
        } else if let feed {
            ActivitySections(feed: feed, path: $path)
        } else {
            ActivityInvitationSection {
                path.append(NavigationDestination.addFriends)
            }
        }
    }
}

#Preview(traits: .modifier(ActivityPreviewStore())) {
    @Previewable @Query(sort: \InventoryItem.created, order: .reverse) var items: [InventoryItem]
    @Previewable @Query var users: [User]
    @Previewable @Query var lists: [EntityList]
    @Previewable @Query var works: [Work]
    @Previewable @State var path: NavigationPath = .init()
    NavigationStack {
        List {
            NetworkActivityView(
                feed: .init(
                    friends: users.filter { $0.relation == .friend },
                    groups: [],
                    items: items,
                    lists: lists,
                    works: works,
                    myUserId: ActivityPreviewStore.myUserId
                ),
                path: $path
            )
            .textCase(nil)
        }
        .applyListBackground(.backgroundDefault)
        .navigationTitle("nav.network")
    }
}

#Preview("Sans réseau", traits: .modifier(ActivityPreviewStore())) {
    @Previewable @State var path: NavigationPath = .init()
    NavigationStack {
        List {
            NetworkActivityView(feed: nil, path: $path)
                .textCase(nil)
        }
        .applyListBackground(.backgroundDefault)
        .navigationTitle("nav.network")
    }
}
