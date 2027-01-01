//
//  AppClipAccountSheet.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// The account an action needs, over the book: the app's own signed-out screen, whose bar says
/// which book it is for and why.
struct AppClipAccountSheet: View {
    private static let forgotPasswordURL: URL? = .init(string: "https://inventaire.io/login/forgot-password")

    private let request: AppClipAccountRequest
    private let book: AppClipBook

    @Environment(\.dismiss) private var dismiss: DismissAction
    @Environment(\.openURL) private var openURL: OpenURLAction
    @Environment(AuthModel.self) private var authModel: AuthModel
    @Environment(CoverWallModel.self) private var coverWall: CoverWallModel

    init(
        _ request: AppClipAccountRequest,
        book: AppClipBook
    ) {
        self.request = request
        self.book = book
    }

    var body: some View {
        AuthWallView(
            authModel: authModel,
            coverWall: coverWall,
            isLinkWaiting: false,
            reason: .init(
                sentence: request.action.accountReason(for: book),
                coverURL: book.coverURL,
                onClose: { dismiss() }
            ),
            openingOn: request.opensOnSignIn ? .signIn : nil,
            onForgotPassword: askForResetLink
        )
        .presentationDetents([.large])
        // Only the bar's cross closes it: a swipe would lose what is typed. No handle, then, which
        // would promise one.
        .presentationDragIndicator(.hidden)
        .interactiveDismissDisabled()
        // As `AuthFlowView` pins it: this screen is green in both system appearances.
        .preferredColorScheme(.dark)
    }

    /// On inventaire.io's own page: the App Clip has no screen for it.
    private func askForResetLink() {
        if let url = Self.forgotPasswordURL {
            openURL(url)
        }
    }
}

#Preview("Accueil") {
    AppClipAccountSheet(.init(action: .addToInventory, opensOnSignIn: false), book: .mock())
        .environment(AuthModel(authService: .init(config: .init(keychainKey: "preview"))))
        .environment(CoverWallModel(apiService: APIService(env: .production, session: .cookieless)))
}

#Preview("Se connecter") {
    AppClipAccountSheet(.init(action: .addToInventory, opensOnSignIn: true), book: .mock())
        .environment(AuthModel(authService: .init(config: .init(keychainKey: "preview"))))
        .environment(CoverWallModel(apiService: APIService(env: .production, session: .cookieless)))
}
