//
//  AuthWallBar.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 01/01/2027.
//

import SwiftUI

/// The top of the wall: the way back from the form and, when the account is asked for a book, that
/// book and why. It then also closes the screen, and stays whatever the wall shows.
struct AuthWallBar: View {
    let isFormShown: Bool
    let reason: AuthWallReason?
    let onBack: () -> Void

    var body: some View {
        HStack(spacing: .sMedium) {
            if isFormShown {
                button("action.back", systemImage: "chevron.left", action: onBack)
                    .accessibilityIdentifier(AccessibilityID.back)
            } else if let reason {
                button("action.close", systemImage: "xmark", action: reason.onClose)
                    .accessibilityIdentifier(AccessibilityID.close)
            }

            if let reason {
                CellThumbnail(imageUrl: reason.coverURL, shape: .portrait)
                    .accessibilityHidden(true)

                Text(reason.sentence)
                    .textStyle(.content200)
                    .foregroundStyle(.foregroundDefault)
                    .lineLimit(3)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .accessibilityIdentifier(AccessibilityID.reason)
            }
        }
        .padding(.horizontal, .medium)
        .background {
            if reason != nil {
                ground
            }
        }
    }

    /// Closes the wall behind the sentence, and opens it again under it.
    private var ground: some View {
        LinearGradient(
            stops: [
                .init(color: DesignSystem.Color.backgroundTinted.color, location: 0),
                .init(color: DesignSystem.Color.backgroundTinted.color.opacity(0.9), location: 0.6),
                .init(color: DesignSystem.Color.backgroundTinted.color.opacity(0), location: 1)
            ],
            startPoint: .top,
            endPoint: .bottom
        )
        .padding(.bottom, -DesignSystem.Spacing.xLarge.rawValue)
        .ignoresSafeArea(edges: .top)
        .allowsHitTesting(false)
    }

    private func button(
        _ title: LocalizedStringKey,
        systemImage: String,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Label(title, systemImage: systemImage)
                .labelStyle(.iconOnly)
                .textStyle(.action300)
                .foregroundStyle(.foregroundDefault)
                .frame(width: AuthWallHeadline.foldedHeight, height: AuthWallHeadline.foldedHeight)
                .interactiveGlassCircle()
                .contentShape(.circle)
        }
    }
}

private extension AuthWallBar {
    enum AccessibilityID {
        static let back: String = "auth.back"
        static let close: String = "appClip.account.close"
        static let reason: String = "auth.reason"
    }
}

#Preview {
    AuthWallBar(
        isFormShown: false,
        reason: .init(
            sentence: "app_clip.account.inventory.lead \("L'Étranger")",
            coverURL: nil
        ) { }
    ) { }
        .background(.backgroundTinted)
        .preferredColorScheme(.dark)
}
