//
//  AppClipSessionView.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// Says the session is open, and closes it.
struct AppClipSessionView: View {
    @Environment(AuthModel.self) private var authModel: AuthModel

    var body: some View {
        VStack(alignment: .leading, spacing: .large) {
            Text("app_clip.session.signed_in")
                .textStyle(.content300)
                .foregroundStyle(.foregroundDefault)
                .accessibilityIdentifier(AccessibilityID.signedIn)

            AsyncButton(
                action: authModel.logout,
                label: {
                    Text("profile.logout")
                        .frame(maxWidth: .infinity)
                }
            )
            .buttonStyle(.secondary())
            .accessibilityIdentifier(AccessibilityID.signOut)
        }
    }
}

private extension AppClipSessionView {
    enum AccessibilityID {
        static let signedIn: String = "appClip.session.signedIn"
        static let signOut: String = "appClip.session.signOut"
    }
}

#Preview {
    AppClipSessionView()
        .padding(.all, .medium)
        .environment(AuthModel(authService: .init(config: .init(keychainKey: "preview"))))
}
