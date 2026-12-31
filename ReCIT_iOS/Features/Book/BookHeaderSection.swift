//
//  BookHeaderSection.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftData
import SwiftUI

/// The top of the book screen: the cover and the title, then the summary and the authors. When the
/// link that opened the screen names its sender, the « Partagé par » card comes between the two.
struct BookHeaderSection: View {
    let edition: Edition
    let tags: [String]
    /// The username of who sent the link the screen was opened by.
    let senderUsername: String?

    @Binding var entityDestination: NavigationDestination?

    var body: some View {
        if let senderUsername {
            BookSenderSection(
                username: senderUsername,
                entityDestination: $entityDestination
            ) {
                header
            }

            Section {
                summaryAndAuthors
            }
        } else {
            Section {
                summaryAndAuthors
            } header: {
                header
            }
        }
    }

    private var header: some View {
        EntityHeaderView(
            title: edition.title,
            subtitle: edition.subtitle,
            imageUrl: edition.image
        )
    }

    @ViewBuilder
    private var summaryAndAuthors: some View {
        EntitySummaryView(
            entityUri: edition.uri,
            otherEntityUri: edition.works.first?.uri,
            tags: tags
        )

        EntityAuthorsView(
            authors: edition.authors.sorted(by: { $0.name < $1.name }),
            entityDestination: $entityDestination
        )
    }
}

#Preview {
    List {
        BookHeaderSection(
            edition: .init(
                uri: "isbn:9782070360024",
                title: "L'Étranger",
                lang: "fr",
                authorNames: ["Albert Camus"]
            ),
            tags: ["roman"],
            senderUsername: nil,
            entityDestination: .constant(nil)
        )
    }
    .applyListBackground(.backgroundForm)
    .environment(EntityModel(apiService: APIService(env: .production)))
    .environment(InventoryModel(apiService: APIService(env: .production)))
    .environment(UserModel(apiService: APIService(env: .production)))
    .modelContainer(for: [Edition.self, User.self, WpExtract.self], inMemory: true)
}
