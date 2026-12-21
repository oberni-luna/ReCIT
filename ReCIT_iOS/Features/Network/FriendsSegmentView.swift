//
//  FriendsSegmentView.swift
//  ReCIT_iOS
//
//  Réseau › Amis — frame `A1`. The two sections the Profil used to carry, moved without being
//  redrawn: the invitations waiting on me, then my friends and the way to add more (feature
//  0018). With no friend yet, a painting stands under the invitations instead (#193). Sections
//  only, so it slots under the segmented control of `NetworkView`'s list.
//

import SwiftUI
import SwiftData

struct FriendsSegmentView: View {
    @Environment(UserModel.self) private var userModel
    @Environment(SyncStatusStore.self) private var syncStatus

    @Query(sort: \User.username) private var allUsers: [User]

    @Binding var path: NavigationPath

    /// `relation == .friend`, not "every user that is not me": the store also holds the owners
    /// met in a transaction, the readers looked up in the search and the members of my groups.
    private var friends: [User] {
        allUsers.filter { $0._id != userModel.myUser?._id && $0.relation == .friend }
    }

    /// The readers waiting on an answer from me. inventaire.io notifies nobody, so an
    /// invitation is only ever discovered by opening the app — which is why it is the first
    /// thing under the segmented control, and what the tab's badge counts.
    private var invitations: [User] {
        allUsers.filter { $0.relation == .requestReceived }
    }

    var body: some View {
        if invitations.isEmpty == false {
            Section {
                ForEach(invitations) { invitation in
                    InvitationRowView(user: invitation) {
                        path.append(NavigationDestination.user(user: invitation))
                    }
                }

                // The rest of the waiting — the requests I sent — lives one screen away,
                // since it has nothing to be answered here.
                NavigationLink(value: NavigationDestination.invitations) {
                    Text("network.invitations.all")
                        .textStyle(.action300)
                        .foregroundStyle(.foregroundTinted)
                }
                .accessibilityIdentifier("e2e.profile.invitations")
            } header: {
                header("profile.invitations")
            }
        }

        if syncStatus.shouldShowPlaceholder(.community) {
            Section {
                SyncingInlineRow()
            } header: {
                header("network.friends")
            }
        } else if friends.isEmpty {
            PaintedEmptyStateSection(
                PaintedEmptyStateView(
                    .letter,
                    title: "empty_state.friends.title",
                    message: "empty_state.friends.message"
                )
                .primaryAction(
                    .init(
                        title: "empty_state.action.add_friends",
                        accessibilityIdentifier: AccessibilityID.addFriends
                    ) {
                        path.append(NavigationDestination.addFriends)
                    }
                )
                .secondaryShare(
                    userModel.myUser.map { .invite(username: $0.username) },
                    title: "empty_state.action.invite_friends",
                    subject: String(localized: "empty_state.friends.share.subject"),
                    accessibilityIdentifier: AccessibilityID.share
                )
            )
        } else {
            Section {
                ForEach(friends) { friend in
                    NavigationLink(value: NavigationDestination.user(user: friend)) {
                        UserCellView(user: friend)
                    }
                }
            } header: {
                header("network.friends \(friends.count)")
                    .accessibilityLabel(Text("network.friends.accessibility \(friends.count)"))
            }

            Section {
                NavigationLink(value: NavigationDestination.addFriends) {
                    Text("network.find_friend")
                        .networkActionStyle()
                }
                .accessibilityIdentifier(AccessibilityID.addFriends)

                if let myUser = userModel.myUser {
                    DeepLinkShareLink.invite(from: myUser)
                        .title("network.invite_friend")
                        .networkActionStyle()
                        .accessibilityIdentifier(AccessibilityID.inviteFriend)
                }
            }
        }
    }

    private func header(_ key: LocalizedStringKey) -> some View {
        Text(key)
            .textStyle(.action200)
            .foregroundStyle(.foregroundSecondary)
    }
}

private extension FriendsSegmentView {
    enum AccessibilityID {
        static let addFriends: String = "e2e.profile.addFriends"
        static let inviteFriend: String = "e2e.friends.inviteFriend"
        static let share: String = "e2e.friends.empty.share"
    }
}
