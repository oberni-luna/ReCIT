//
//  AppClipRootView.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// The App Clip's one screen: the book the link names, or why there is none.
struct AppClipRootView: View {
    @Environment(AppClipModel.self) private var model: AppClipModel

    var body: some View {
        Group {
            switch model.state {
            case .loading:
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .accessibilityIdentifier(AccessibilityID.loading)
            case .welcome:
                AppClipWelcomeView(webURL: model.webURL)
            case let .loaded(book):
                AppClipBookView(book)
            case let .failed(failure):
                AppClipFailureView(
                    failure,
                    webURL: model.webURL,
                    onRetry: model.retry
                )
            }
        }
        .background {
            DesignSystem.Color.backgroundForm.color
                .ignoresSafeArea()
        }
        .task(id: model.request) {
            await model.load()
        }
    }
}

private extension AppClipRootView {
    enum AccessibilityID {
        static let loading: String = "appClip.loading"
    }
}

#Preview {
    let clip: AppClipModel = .init(
        reader: .init(apiService: APIService(env: .production, session: .cookieless))
    )
    let auth: AuthModel = .init(authService: .init(config: .init(keychainKey: "preview")))
    AppClipRootView()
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
