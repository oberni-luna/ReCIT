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
    /// The cover of À la une, blurred behind Activité.
    @State private var activityBackdrop: String?
    /// A long press sliding along the palmarès holds the page still.
    @State private var isScrubbingShelf: Bool = false

    var body: some View {
        NavigationStack(path: $path) {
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
                    .accessibilityIdentifier("e2e.network.segment")
                }
                .listRowBackground(Color.clear)
                .listRowInsets()

                switch segment {
                case .activity:
                    NetworkActivityView(path: $path)
                        .textCase(nil)
                case .friends:
                    FriendsSegmentView(path: $path)
                        .textCase(nil)
                case .groups:
                    GroupsSegmentView(path: $path) {
                        isCreatingGroup = true
                    }
                    .textCase(nil)
                }
            }
            .background(alignment: .top) {
                if segment == .activity {
                    ActivityBackdrop(imageUrl: activityBackdrop)
                }
            }
            .applyListBackground(segment.listBackground)
            .scrollDisabled(isScrubbingShelf)
            .onPreferenceChange(ActivityBackdropKey.self) { activityBackdrop = $0 }
            .onPreferenceChange(ActivityShelfScrubbingKey.self) { isScrubbingShelf = $0 }
            .onAppear { segment.screenSignpost.emit() }
            .onChange(of: segment) { segment.screenSignpost.emit() }
            .navigationTitle("nav.network")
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

    /// The « + » follows the segment: a friend to find on one side, a group on the other, and
    /// nothing on Activité, which only shows. Placed as a confirmation action, as on the Lists
    /// tab, which draws it prominent.
    @ToolbarContentBuilder
    private var toolbarContent: some ToolbarContent {
        ProfileToolbarItem()
        if segment == .friends {
            ToolbarItem(placement: .confirmationAction) {
                Button("network.add_friends", systemImage: "plus") {
                    path.append(NavigationDestination.addFriends)
                }
                .accessibilityIdentifier("e2e.network.add")
            }
        } else if segment == .groups {
            ToolbarItem(placement: .confirmationAction) {
                Button("groups.create", systemImage: "plus") {
                    isCreatingGroup = true
                }
                .accessibilityIdentifier("e2e.network.createGroup")
            }
        }
    }
}
