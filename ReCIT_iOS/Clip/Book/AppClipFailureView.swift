//
//  AppClipFailureView.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// Why there is no book to show, and the ways out: « Réessayer » when asking again may help, and
/// the page on inventaire.io.
struct AppClipFailureView: View {
    private let failure: AppClipFailure
    private let webURL: URL?
    private let onRetry: () -> Void

    @Environment(\.openURL) private var openURL: OpenURLAction

    private var title: LocalizedStringKey {
        switch failure {
        case .unreachable, .unknownBook: "app_clip.failure.title"
        case .unsupportedLink: "app_clip.failure.unsupported.title"
        }
    }

    private var message: LocalizedStringKey {
        switch failure {
        case .unreachable: "app_clip.failure.unreachable.message"
        case .unknownBook: "app_clip.failure.unknown.message"
        case .unsupportedLink: "app_clip.failure.unsupported.message"
        }
    }

    private var retryAction: EmptyStateView.Action {
        .init(
            title: "inventory.search.error.retry",
            accessibilityIdentifier: AccessibilityID.retry,
            handler: onRetry
        )
    }

    private var webAction: EmptyStateView.Action? {
        webURL.map { .viewOnInventaire(at: $0, openURL: openURL) }
    }

    init(
        _ failure: AppClipFailure,
        webURL: URL?,
        onRetry: @escaping () -> Void
    ) {
        self.failure = failure
        self.webURL = webURL
        self.onRetry = onRetry
    }

    var body: some View {
        AppClipMessagePage {
            EmptyStateView(
                glyph: "exclamationmark.triangle",
                title: title,
                message: message,
                action: failure.canRetry ? retryAction : webAction,
                secondaryAction: failure.canRetry ? webAction : nil
            )
        }
    }
}

private extension AppClipFailureView {
    enum AccessibilityID {
        static let retry: String = "appClip.failure.retry"
    }
}

#Preview("Réseau coupé") {
    AppClipFailureView(.unreachable, webURL: URL(string: "https://inventaire.io")) {}
}

#Preview("Livre inconnu") {
    AppClipFailureView(.unknownBook, webURL: URL(string: "https://inventaire.io")) {}
}

#Preview("Autre lien") {
    AppClipFailureView(.unsupportedLink, webURL: URL(string: "https://inventaire.io")) {}
}
