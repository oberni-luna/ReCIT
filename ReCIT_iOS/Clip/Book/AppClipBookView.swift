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

    /// Whether Apple's banner offers the app, from the first action done. Closed by the reader, it
    /// does not come back.
    @State private var isAppOffered: Bool = false

    @Environment(\.accessibilityReduceMotion) private var isMotionReduced: Bool
    @Environment(AppClipModel.self) private var model: AppClipModel
    @Environment(AppClipActionModel.self) private var actionModel: AppClipActionModel
    @Environment(AuthModel.self) private var authModel: AuthModel

    private var accountRequest: Binding<AppClipAccountRequest?> {
        .init {
            actionModel.progress.accountRequest
        } set: { request in
            guard request == nil else { return }
            actionModel.dismissAccountRequest()
        }
    }

    /// Apple's banner covers whatever is open over the book: it steps aside for the account sheet, and
    /// comes back after it.
    private var appOffer: Binding<Bool> {
        .init {
            isAppOffered && actionModel.progress.accountRequest == nil
        } set: { isPresented in
            guard actionModel.progress.accountRequest == nil else { return }
            isAppOffered = isPresented
        }
    }

    private var animation: Animation? {
        isMotionReduced ? nil : .default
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
                    .padding(.top, .large)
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
        .formActionBar(isPresented: isAppOffered || actionModel.progress.isSettled(for: book) == false) {
            AppClipActionsBar(book, isAppOffered: isAppOffered)
        }
        .appStoreOverlay(isPresented: appOffer) {
            SKOverlay.AppClipConfiguration(position: .bottomRaised)
        }
        .sheet(item: accountRequest) { request in
            AppClipAccountSheet(request, book: book)
        }
        .onChange(of: authModel.isAuthenticated) { _, isAuthenticated in
            guard isAuthenticated else { return }
            Task { await actionModel.resume() }
        }
        .onChange(of: actionModel.progress.hasActed) { _, hasActed in
            isAppOffered = hasActed
        }
        .task(id: actionModel.progress.confirmation) {
            guard
                actionModel.progress.confirmation != nil,
                (try? await Task.sleep(for: Metrics.confirmationDuration)) != nil
            else {
                return
            }
            actionModel.dismissConfirmation()
        }
        .animation(animation, value: actionModel.progress)
        .animation(animation, value: isAppOffered)
        .animation(.default, value: model.sender)
        .animation(.default, value: model.summary)
        .animation(.default, value: model.authors)
    }
}

private extension AppClipBookView {
    enum Metrics {
        static let confirmationDuration: Duration = .seconds(5)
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
                writer: .init(apiService: APIService(env: .production)),
                recommendationService: .init(apiService: APIService(env: .production))
            )
        )
}
