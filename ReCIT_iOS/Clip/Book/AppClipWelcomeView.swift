//
//  AppClipWelcomeView.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// What the App Clip says when no link has ever opened it.
struct AppClipWelcomeView: View {
    let webURL: URL?

    @Environment(\.openURL) private var openURL: OpenURLAction

    var body: some View {
        AppClipMessagePage {
            EmptyStateView(
                glyph: "books.vertical",
                title: "welcome.app_name",
                message: "app_clip.welcome.message",
                action: webURL.map { .viewOnInventaire(at: $0, openURL: openURL) }
            )
        }
    }
}

#Preview {
    AppClipWelcomeView(webURL: URL(string: "https://inventaire.io"))
}
