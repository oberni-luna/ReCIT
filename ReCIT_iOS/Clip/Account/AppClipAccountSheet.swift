//
//  AppClipAccountSheet.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// The account an action needs, over the book: « Créer un compte », and « Se connecter » one level
/// further, never more. The app's own two screens, which say what the action is.
struct AppClipAccountSheet: View {
    private let request: AppClipAccountRequest
    private let book: AppClipBook

    @State private var path: [AuthDestination]

    @Environment(\.dismiss) private var dismiss: DismissAction
    @Environment(AuthModel.self) private var authModel: AuthModel

    init(
        _ request: AppClipAccountRequest,
        book: AppClipBook
    ) {
        self.request = request
        self.book = book
        _path = State(initialValue: request.opensOnSignIn ? [.signIn] : [])
    }

    var body: some View {
        NavigationStack(path: $path) {
            CreateAccountView(
                authModel: authModel,
                copy: request.action.createAccountCopy(for: book),
                alternative: .init(title: "app_clip.account.have_account") { path = [.signIn] }
            )
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("action.close", systemImage: "xmark") {
                        dismiss()
                    }
                    .accessibilityIdentifier(AccessibilityID.close)
                }
            }
            .navigationDestination(for: AuthDestination.self) { _ in
                LoginView(
                    authModel: authModel,
                    copy: request.action.signInCopy(for: book),
                    alternative: .init(title: "login.button.create_account") { path = [] }
                )
            }
        }
        .presentationDetents([.large])
        .presentationDragIndicator(.visible)
        // As `AuthFlowView` pins them: these screens are green in both system appearances.
        .preferredColorScheme(.dark)
    }
}

private extension AppClipAccountSheet {
    enum AccessibilityID {
        static let close: String = "appClip.account.close"
    }
}

#Preview("Créer un compte") {
    AppClipAccountSheet(.init(action: .addToInventory, opensOnSignIn: false), book: .mock())
        .environment(AuthModel(authService: .init(config: .init(keychainKey: "preview"))))
}

#Preview("Se connecter") {
    AppClipAccountSheet(.init(action: .addToInventory, opensOnSignIn: true), book: .mock())
        .environment(AuthModel(authService: .init(config: .init(keychainKey: "preview"))))
}
