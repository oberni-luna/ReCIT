//
//  NetworkList.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/12/2026.
//

import SwiftData
import SwiftUI

/// Réseau's list: the segmented control, then the sections of the segment shown, over the
/// blurred cover of « Le livre de la semaine », held at the top whatever the segment. It reads
/// the store for Activité (ADR 0001), so a sync redraws this list and not the navigation stack
/// around it.
struct NetworkList: View {
    let onCreateGroup: () -> Void

    /// A long press sliding along the palmarès holds the page still.
    @State private var isScrubbingShelf: Bool = false

    @Binding var segment: NetworkSegment
    @Binding var path: NavigationPath

    @Environment(UserModel.self) private var userModel: UserModel
    @Environment(GroupModel.self) private var groupModel: GroupModel

    @Query private var users: [User]
    @Query private var storedGroups: [StoredGroup]
    @Query(sort: \InventoryItem.created, order: .reverse) private var items: [InventoryItem]
    @Query private var lists: [EntityList]
    @Query private var works: [Work]

    /// What Activité draws, read once from the store, its featured cover tinting every segment;
    /// `nil` while I have neither friends nor groups.
    private var activityFeed: NetworkActivityFeed? {
        let myUserId: String? = userModel.myUser?._id
        let friends: [User] = users.filter { $0._id != myUserId && $0.relation == .friend }
        let groups: [ReaderGroup] = groupModel.myGroups(from: storedGroups).mine
        guard friends.isEmpty == false || groups.isEmpty == false else { return nil }
        return .init(
            friends: friends,
            groups: groups,
            items: items,
            lists: lists,
            works: works,
            myUserId: myUserId
        )
    }

    init(
        segment: Binding<NetworkSegment>,
        path: Binding<NavigationPath>,
        onCreateGroup: @escaping () -> Void
    ) {
        _segment = segment
        _path = path
        self.onCreateGroup = onCreateGroup
    }

    var body: some View {
        let feed: NetworkActivityFeed? = activityFeed

        List {
            Section {
                Picker("network.segment", selection: $segment) {
                    ForEach(NetworkSegment.allCases, id: \.self) { segment in
                        Text(segment.title)
                            .tag(segment)
                    }
                }
                .pickerStyle(.segmented)
                .labelsHidden()
                .accessibilityIdentifier(AccessibilityID.segment)
            }
            .listRowBackground(Color.clear)
            .listRowInsets()

            switch segment {
            case .activity:
                NetworkActivityView(feed: feed, path: $path)
                    .textCase(nil)
            case .friends:
                FriendsSegmentView(path: $path)
                    .textCase(nil)
            case .groups:
                GroupsSegmentView(path: $path, onCreate: onCreateGroup)
                    .textCase(nil)
            }
        }
        .background(alignment: .top) {
            ActivityBackdrop(imageUrl: feed?.featured(at: .now)?.imageUrl)
        }
        .applyListBackground(segment.listBackground)
        .scrollDisabled(isScrubbingShelf)
        .onPreferenceChange(ActivityShelfScrubbingKey.self) { isScrubbingShelf = $0 }
    }
}

private extension NetworkList {
    enum AccessibilityID {
        static let segment: String = "e2e.network.segment"
    }
}

#Preview(traits: .modifier(ActivityPreviewStore())) {
    @Previewable @State var segment: NetworkSegment = .activity
    @Previewable @State var path: NavigationPath = .init()
    NavigationStack {
        NetworkList(segment: $segment, path: $path) { }
            .navigationTitle("nav.network")
    }
}
