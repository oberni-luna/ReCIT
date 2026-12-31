//
//  BookSenderSection.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftData
import SwiftUI

/// The first section of a book screen opened by a link that names its sender: the screen's header,
/// and the « Partagé par » card under it once the sender is known and my relations have landed.
/// The section stays without a card when the link is mine, when inventaire.io knows no such reader
/// and when it cannot be asked.
struct BookSenderSection<Header: View>: View {
    private let username: String
    private let header: Header

    @State private var senderId: String?

    @Binding private var entityDestination: NavigationDestination?

    @Environment(\.modelContext) private var modelContext: ModelContext
    @Environment(SyncStatusStore.self) private var syncStatus: SyncStatusStore
    @Environment(UserModel.self) private var userModel: UserModel

    private var relationsAreSynced: Bool {
        syncStatus.hasCompletedFirstSync(.community)
    }

    init(
        username: String,
        entityDestination: Binding<NavigationDestination?>,
        @ViewBuilder header: () -> Header
    ) {
        self.username = username
        _entityDestination = entityDestination
        self.header = header()
    }

    var body: some View {
        BookSenderCardSection(
            senderId: senderId,
            entityDestination: $entityDestination
        ) {
            header
                .task(id: relationsAreSynced) {
                    await resolveSender()
                }
        }
    }

    private func resolveSender() async {
        guard relationsAreSynced, senderId == nil else { return }
        let resolvedId: String? = (try? await userModel.getOrFetchUser(username: username, modelContext: modelContext))?._id
        withAnimation {
            senderId = resolvedId
        }
    }
}

#Preview("Relations pas encore lues") {
    List {
        BookSenderSection(username: "camille", entityDestination: .constant(nil)) {
            Text(verbatim: "Le chaos qui vient")
        }
    }
    .environment(SyncStatusStore())
    .environment(UserModel(apiService: APIService(env: .production)))
    .modelContainer(for: User.self, inMemory: true)
}
