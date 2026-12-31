//
//  AppClipSignInView.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// Username, password and « Se connecter », with what went wrong under the fields.
struct AppClipSignInView: View {
    @State private var username: String = ""
    @State private var password: String = ""
    @State private var failure: AuthFailure?

    @Environment(AuthModel.self) private var authModel: AuthModel

    var body: some View {
        VStack(alignment: .leading, spacing: .large) {
            AuthField(
                label: "login.username",
                contentType: .username,
                isSecure: false,
                text: $username
            )
            .accessibilityIdentifier(AccessibilityID.username)

            AuthField(
                label: "login.password",
                contentType: .password,
                isSecure: true,
                text: $password
            )
            .accessibilityIdentifier(AccessibilityID.password)

            if let failure {
                Text(failure.message)
                    .textStyle(.content300)
                    .foregroundStyle(.foregroundError)
                    .accessibilityIdentifier(AccessibilityID.failure)
            }

            AsyncButton(
                action: signIn,
                label: {
                    Text("login.button.signin")
                        .frame(maxWidth: .infinity)
                }
            )
            .buttonStyle(.primary())
            .disabled(username.isEmpty || password.isEmpty)
            .accessibilityIdentifier(AccessibilityID.submit)
        }
    }

    private func signIn() async {
        failure = nil
        do {
            try await authModel.login(username: username, password: password)
        } catch {
            failure = error
        }
    }
}

private extension AppClipSignInView {
    enum AccessibilityID {
        static let username: String = "appClip.signIn.username"
        static let password: String = "appClip.signIn.password"
        static let failure: String = "appClip.signIn.failure"
        static let submit: String = "appClip.signIn.submit"
    }
}

#Preview {
    AppClipSignInView()
        .padding(.all, .medium)
        .environment(AuthModel(authService: .init(config: .init(keychainKey: "preview"))))
}
