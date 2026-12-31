//
//  AppClipBookView.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import StoreKit
import SwiftUI

/// The Fiche livre, lightened: the cover and the title, who shared the book, then its summary and
/// its authors, on the app's own grounds and cards. Readable without an account.
struct AppClipBookView: View {
    private let book: AppClipBook

    /// Whether Apple's banner offers the app, once an action is over. The reader may close it.
    @State private var isAppOffered: Bool = false

    @Environment(AppClipModel.self) private var model: AppClipModel
    @Environment(AppClipActionModel.self) private var actionModel: AppClipActionModel
    @Environment(AuthModel.self) private var authModel: AuthModel

    private var hasActed: Bool {
        actionModel.progress.isBookInInventory && actionModel.progress.runningAction == nil
    }

    private var accountRequest: Binding<AppClipAccountRequest?> {
        .init {
            actionModel.progress.accountRequest
        } set: { request in
            if request == nil { actionModel.dismissAccountRequest() }
        }
    }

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
        .formActionBar {
            AppClipActionsBar()
                .padding(.bottom, isAppOffered ? Metrics.storeBannerHeight : .zero)
        }
        .appStoreOverlay(isPresented: $isAppOffered) {
            SKOverlay.AppClipConfiguration(position: .bottom)
        }
        .sheet(item: accountRequest) { request in
            AppClipAccountSheet(request, book: book)
        }
        .onChange(of: authModel.isAuthenticated) { _, isAuthenticated in
            guard isAuthenticated else { return }
            Task { await actionModel.resume() }
        }
        .onChange(of: hasActed, initial: true) { _, hasActed in
            isAppOffered = hasActed
        }
        .animation(.default, value: actionModel.progress)
        .animation(.default, value: isAppOffered)
        .animation(.default, value: model.sender)
        .animation(.default, value: model.summary)
        .animation(.default, value: model.authors)
    }
}

private extension AppClipBookView {
    enum Metrics {
        /// What Apple's banner covers at the foot of the screen, over the safe area.
        static let storeBannerHeight: CGFloat = 140
    }

    enum AccessibilityID {
        static let summary: String = "appClip.book.summary"
        static let author: String = "appClip.book.author"
    }
}

#Preview {
    let clip: AppClipModel = .init(
        reader: .init(apiService: APIService(env: .production, session: .cookieless))
    )
    let auth: AuthModel = .init(authService: .init(config: .init(keychainKey: "preview")))
    AppClipBookView(.mock())
        .environment(clip)
        .environment(auth)
        .environment(
            AppClipActionModel(
                clip: clip,
                authModel: auth,
                writer: .init(apiService: APIService(env: .production))
            )
        )
}
