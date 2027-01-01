//
//  AuthWallActions.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 01/01/2027.
//

import SwiftUI

/// What is pinned at the bottom of the wall: the welcome screen's two doors, whose first button
/// becomes « Continuer » once the form is there.
struct AuthWallActions: View {
    let form: AccountFormModel
    let isFormShown: Bool
    let isLinkWaiting: Bool
    let onOpen: (AccountTab) -> Void

    var body: some View {
        VStack(spacing: .zero) {
            AsyncButton(
                action: act,
                actionOptions: [.showProgressView],
                label: {
                    Text(isFormShown ? "auth.button.continue" : "welcome.button.join")
                        .contentTransition(.opacity)
                        .frame(maxWidth: .infinity)
                        .geometryGroup()
                }
            )
            .buttonStyle(.primary())
            .disabled(isFormShown && form.canSubmit == false)
            .accessibilityIdentifier(isFormShown ? AccessibilityID.submit : AccessibilityID.createAccount)

            if isFormShown == false {
                // Gone before the button comes down over it.
                doorstep
                    .transition(
                        .asymmetric(
                            insertion: .opacity.animation(.easeOut(duration: 0.2).delay(0.12)),
                            removal: .opacity.animation(.easeIn(duration: 0.08))
                        )
                    )
            }
        }
        .readableWidth()
        .padding(.horizontal, .medium)
        .padding(.vertical, .small)
        .background { AuthActionsBackground() }
    }

    private var doorstep: some View {
        VStack(spacing: .small) {
            Button {
                onOpen(.signIn)
            } label: {
                Text("login.button.signin")
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.secondary())
            .accessibilityIdentifier(AccessibilityID.signIn)

            if isLinkWaiting {
                WelcomeLinkWaitingLine()
            }

            Text("welcome.footnote")
                .textStyle(.footnote200)
                .foregroundStyle(.foregroundSecondary)
                .tint(.foregroundTinted)
                .multilineTextAlignment(.center)
                .padding(.vertical, .small)
        }
    }

    private func act() async {
        if isFormShown {
            await form.submit()
        } else {
            onOpen(.createAccount)
        }
    }
}

private extension AuthWallActions {
    enum AccessibilityID {
        static let signIn: String = "e2e.welcome.signIn"
        static let createAccount: String = "auth.welcome.createAccount"
        static let submit: String = "e2e.login.submit"
    }
}

#Preview {
    AuthWallActions(
        form: .init(authModel: .init(authService: .init(config: .init(keychainKey: "preview")))),
        isFormShown: false,
        isLinkWaiting: false
    ) { _ in }
        .preferredColorScheme(.dark)
}
