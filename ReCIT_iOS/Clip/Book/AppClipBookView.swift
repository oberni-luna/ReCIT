//
//  AppClipBookView.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// The Fiche livre, lightened: the cover and the title, who shared the book, then its summary and
/// its authors, on the app's own grounds and cards. Readable without an account.
struct AppClipBookView: View {
    private let book: AppClipBook

    @Environment(AppClipModel.self) private var model: AppClipModel

    private var hasDetails: Bool {
        model.summary != nil || model.authors.isEmpty == false
    }

    init(_ book: AppClipBook) {
        self.book = book
    }

    var body: some View {
        List {
            Group {
                Section {
                    if let sender = model.sender {
                        AppClipSenderRows(sender)
                    }
                } header: {
                    EntityHeaderView(
                        title: book.displayTitle,
                        subtitle: book.subtitle,
                        imageUrl: book.coverURL
                    )
                }
                // An empty section still keeps its distance from the next one: without a card, what
                // follows sits under the title, as in the app.
                .listSectionSpacing(model.sender == nil ? .custom(0) : .default)

                if hasDetails {
                    Section {
                        if let summary = model.summary {
                            EntitySummaryText(summary)
                                .accessibilityIdentifier(AccessibilityID.summary)
                        }

                        ForEach(model.authors) { author in
                            EntityAuthorLabel(author.name, imageUrl: author.imageURL)
                                .foregroundStyle(.foregroundDefault)
                                .accessibilityElement(children: .combine)
                                .accessibilityIdentifier(AccessibilityID.author)
                        }
                    }
                }
            }
            .listRowBackground(DesignSystem.Color.backgroundFormCell.color)
            .textCase(nil)
        }
        .applyListBackground(.backgroundForm)
        .readableContentMargins()
        .animation(.default, value: model.sender)
        .animation(.default, value: model.summary)
        .animation(.default, value: model.authors)
    }
}

private extension AppClipBookView {
    enum AccessibilityID {
        static let summary: String = "appClip.book.summary"
        static let author: String = "appClip.book.author"
    }
}

#Preview {
    AppClipBookView(.mock())
        .environment(AppClipModel(reader: .init(apiService: APIService(env: .production, session: .cookieless))))
}
