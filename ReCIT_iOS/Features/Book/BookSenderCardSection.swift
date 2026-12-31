//
//  BookSenderCardSection.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 31/12/2026.
//

import LBSnackBar
import SwiftData
import SwiftUI

/// The book screen's header, and the « Partagé par » card of the stored reader `senderId` names.
/// Without a card while there is no such reader, or nothing to say of them (`SenderCardState`).
struct BookSenderCardSection<Header: View>: View {
    private let header: Header

    @Query private var senders: [User]

    @Binding private var entityDestination: NavigationDestination?

    @Environment(\.modelContext) private var modelContext: ModelContext
    @Environment(\.snackBar) private var snackBar: SnackBarAction
    @Environment(SyncStatusStore.self) private var syncStatus: SyncStatusStore
    @Environment(UserModel.self) private var userModel: UserModel

    private var sender: User? {
        senders.first(where: \.isStillInTheStore)
    }

    /// What the card says, `nil` while there is none to show.
    private var cardState: SenderCardState? {
        guard let sender else { return nil }
        return .init(
            senderId: sender._id,
            myUserId: userModel.myUser?._id,
            relation: sender.relation,
            relationsAreSynced: syncStatus.hasCompletedFirstSync(.community)
        )
    }

    init(
        senderId: String?,
        entityDestination: Binding<NavigationDestination?>,
        @ViewBuilder header: () -> Header
    ) {
        let senderId: String = senderId ?? ""
        _senders = Query(filter: #Predicate { $0._id == senderId })
        _entityDestination = entityDestination
        self.header = header()
    }

    var body: some View {
        Section {
            if let sender, let state = cardState {
                SenderCard(sender.username, avatarURL: sender.avatarURLValue) {
                    if state == .canBeAdded {
                        Button("invitation.add") {
                            befriend(sender)
                        }
                        .textStyle(.action300)
                        .foregroundStyle(.foregroundTinted)
                        .accessibilityIdentifier(AccessibilityID.add)
                    }
                }
                .requestSent(state == .requestSent)
                .onOpenProfile {
                    entityDestination = .user(user: sender)
                }
            }
        } header: {
            header
        }
        // An empty section still keeps its distance from the next one: without a card, what follows
        // sits under the title as on any other book screen.
        .listSectionSpacing(cardState == nil ? .custom(0) : .default)
    }

    private func befriend(_ sender: User) {
        withAnimation {
            InvitationAnswer(userModel: userModel, modelContext: modelContext, snackBar: snackBar)
                .befriend(sender)
        }
    }
}

private extension BookSenderCardSection {
    enum AccessibilityID {
        static var add: String { "e2e.book.sender.add" }
    }
}

#Preview("Sans carte") {
    List {
        BookSenderCardSection(senderId: nil, entityDestination: .constant(nil)) {
            Text(verbatim: "Le chaos qui vient")
        }
    }
    .environment(SyncStatusStore())
    .environment(UserModel(apiService: APIService(env: .production)))
    .modelContainer(for: User.self, inMemory: true)
}
