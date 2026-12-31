//
//  AppClipMessagePage.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// A message alone on the App Clip's screen: centred, and scrolling once the text is too large for
/// the screen to hold it.
struct AppClipMessagePage<Content: View>: View {
    private let content: Content

    init(@ViewBuilder content: () -> Content) {
        self.content = content()
    }

    var body: some View {
        ScrollView {
            content
                .padding(.vertical, .large)
        }
        .defaultScrollAnchor(.center, for: .alignment)
        .scrollBounceBehavior(.basedOnSize)
    }
}

#Preview {
    AppClipMessagePage {
        EmptyStateView(title: "welcome.app_name")
    }
}
