//
//  AuthActionsBar.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// The bar pinned at the foot of an account screen: its button, the other way in, the small print.
struct AuthActionsBar: View {
    let copy: AuthScreenCopy
    let alternative: AuthAlternative?
    let canSubmit: Bool
    let submitIdentifier: String
    let onSubmit: () async -> Void

    var body: some View {
        VStack(spacing: .medium) {
            VStack(spacing: .small) {
                AsyncButton(
                    action: onSubmit,
                    actionOptions: [.showProgressView],
                    label: {
                        Text(copy.submit)
                            .frame(maxWidth: .infinity)
                    }
                )
                .buttonStyle(.primary())
                .disabled(!canSubmit)
                .accessibilityIdentifier(submitIdentifier)

                if let alternative {
                    Button(action: alternative.action) {
                        Text(alternative.title)
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.secondary())
                    .accessibilityIdentifier(AccessibilityID.alternative)
                }
            }

            if let footnote = copy.footnote {
                Text(footnote)
                    .textStyle(.footnote200)
                    .foregroundStyle(.foregroundSecondary)
                    .tint(.foregroundTinted)
                    .multilineTextAlignment(.center)
            }
        }
        .readableWidth()
        .padding(.horizontal, .medium)
        .padding(.vertical, .large)
        .background { AuthActionsBackground() }
    }
}

private extension AuthActionsBar {
    enum AccessibilityID {
        static let alternative: String = "auth.alternative"
    }
}

#Preview("L'app") {
    AuthActionsBar(
        copy: .createAccount,
        alternative: nil,
        canSubmit: true,
        submitIdentifier: "preview"
    ) { }
        .preferredColorScheme(.dark)
}

#Preview("Avec l'autre porte") {
    AuthActionsBar(
        copy: .createAccount,
        alternative: .init(title: "login.button.signin") { },
        canSubmit: false,
        submitIdentifier: "preview"
    ) { }
        .preferredColorScheme(.dark)
}
