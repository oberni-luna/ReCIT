//
//  NetworkList.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/12/2026.
//

import SwiftData
import SwiftUI

/// Réseau's list: the segmented control, then the sections of the segment shown, over the
/// blurred cover of « Le livre du mois », held at the top whatever the segment. Activité is
/// worked out off the main actor by `NetworkActivityModel` while the list is on screen, again
/// after each burst of saves.
struct NetworkList: View {
    let onCreateGroup: () -> Void

    /// A long press sliding along the palmarès holds the page still.
    @State private var isScrubbingShelf: Bool = false
    @State private var activity: NetworkActivityModel = .init()

    @Binding var segment: NetworkSegment
    @Binding var path: NavigationPath

    @Environment(UserModel.self) private var userModel: UserModel
    @Environment(GroupModel.self) private var groupModel: GroupModel
    @Environment(\.modelContext) private var modelContext: ModelContext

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
                NetworkActivityView(state: activity.state, path: $path)
                    .textCase(nil)
            case .friends:
                FriendsSegmentView(path: $path)
                    .textCase(nil)
            case .groups:
                GroupsSegmentView(path: $path, onCreate: onCreateGroup)
                    .textCase(nil)
            }

            if #unavailable(iOS 26.0) {
                NetworkCountFooter()
            }
        }
        .background(alignment: .top) {
            ActivityBackdrop(imageUrl: activity.content?.featured?.imageUrl)
        }
        .applyListBackground(segment.listBackground)
        .scrollDisabled(isScrubbingShelf)
        .onPreferenceChange(ActivityShelfScrubbingKey.self) { isScrubbingShelf = $0 }
        .task {
            await activity.follow(in: modelContext, userModel: userModel, groupModel: groupModel)
        }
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
