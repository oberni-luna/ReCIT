//
//  AppClipRootView.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// The App Clip's one screen: the sign-in form, or the session once it is open.
struct AppClipRootView: View {
    @Environment(AuthModel.self) private var authModel: AuthModel

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: .large) {
                Text("welcome.app_name")
                    .textStyle(.title200)
                    .foregroundStyle(.foregroundDefault)

                if authModel.isAuthenticated {
                    AppClipSessionView()
                } else {
                    AppClipSignInView()
                }
            }
            .readableWidth()
            .padding(.horizontal, .medium)
            .padding(.vertical, .large)
        }
        .background {
            DesignSystem.Color.backgroundDefault.color
                .ignoresSafeArea()
        }
    }
}

#Preview {
    AppClipRootView()
        .environment(AuthModel(authService: .init(config: .init(keychainKey: "preview"))))
}
