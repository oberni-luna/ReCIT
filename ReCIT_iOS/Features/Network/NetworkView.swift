//
//  NetworkView.swift
//  ReCIT_iOS
//
//  The Réseau tab — frames `A1` and `A2` of the `Réseau · Onglet & Groupes` Figma pass.
//
//  The network used to sit in the middle of the Profil, between the transactions and the
//  sign-out row, where an invitation pushed everything else down and nothing in the tab bar said
//  it had arrived. It now has a tab of its own, split by a segmented control: Amis, which is what
//  the Profil carried, moved as it was; and Groupes, inventaire.io's other way of sharing books.
//
//  **One list, two sets of sections.** The picker is the list's first row rather than a bar
//  above it, so the large title still collapses with the scroll the way it does on every other
//  tab. See PRD 0016.
//

import SwiftUI

struct NetworkView: View {
    @State private var path: NavigationPath = .init()
    @State private var segment: NetworkSegment = .activity
    @State private var isCreatingGroup: Bool = false

    @Environment(UserModel.self) private var userModel: UserModel

    var body: some View {
        NavigationStack(path: $path) {
            NetworkList(segment: $segment, path: $path) {
                isCreatingGroup = true
            }
            .onAppear { segment.screenSignpost.emit() }
            .onChange(of: segment) { segment.screenSignpost.emit() }
            .navigationTitle("nav.network")
            .networkCountSubtitle()
            .toolbar { toolbarContent }
            .navigationDestination(for: NavigationDestination.self) { destination in
                destination.viewForDestination($path)
            }
            .sheet(isPresented: $isCreatingGroup) {
                CreateGroupView { groupId in
                    path.append(NavigationDestination.group(id: groupId))
                }
            }
        }
        .hidesTabBarWhenPushed(on: path)
        .opensPendingLink(on: .community, path: $path)
    }

    /// The « + » offers what the segment is about: finding or inviting a friend on Ami·es,
    /// joining or creating a group on Groupes, all four on Activité. Placed as a confirmation
    /// action, as on the Lists tab, which draws it prominent.
    @ToolbarContentBuilder
    private var toolbarContent: some ToolbarContent {
        ProfileToolbarItem()
        ToolbarItem(placement: .confirmationAction) {
            Menu("action.add", systemImage: "plus") {
                if segment.offersFriendActions {
                    Button("network.find_friend", systemImage: "magnifyingglass") {
                        path.append(NavigationDestination.addFriends)
                    }
                    .accessibilityIdentifier(AccessibilityID.findFriend)
                    if let myUser = userModel.myUser {
                        DeepLinkShareLink.invite(from: myUser)
                            .title("network.invite_friend", systemImage: "square.and.arrow.up")
                            .accessibilityIdentifier(AccessibilityID.inviteFriend)
                    }
                }
                if segment.offersGroupActions {
                    Button("groups.find", systemImage: "person.3") {
                        path.append(NavigationDestination.findGroups)
                    }
                    .accessibilityIdentifier(AccessibilityID.joinGroup)
                    Button("groups.create", systemImage: "plus") {
                        isCreatingGroup = true
                    }
                    .accessibilityIdentifier(AccessibilityID.createGroup)
                }
            }
            .accessibilityIdentifier(AccessibilityID.addMenu)
        }
    }
}

private extension NetworkView {
    enum AccessibilityID {
        static let addMenu: String = "e2e.network.addMenu"
        static let findFriend: String = "e2e.network.findFriend"
        static let inviteFriend: String = "e2e.network.inviteFriend"
        static let joinGroup: String = "e2e.network.joinGroup"
        static let createGroup: String = "e2e.network.createGroup"
    }
}
