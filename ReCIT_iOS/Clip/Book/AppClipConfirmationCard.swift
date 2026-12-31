//
//  AppClipConfirmationCard.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// What an action that went through leaves in the place of its button: what is done, and under it
/// what else left with it.
struct AppClipConfirmationCard: View {
    private let title: LocalizedStringKey
    private let detail: LocalizedStringKey?

    init(
        _ title: LocalizedStringKey,
        detail: LocalizedStringKey? = nil
    ) {
        self.title = title
        self.detail = detail
    }

    var body: some View {
        HStack(spacing: .sMedium) {
            Image(systemName: "checkmark.circle.fill")
                .foregroundStyle(.foregroundDefault)
                .accessibilityHidden(true)

            VStack(alignment: .leading, spacing: .xxSmall) {
                Text(title)
                    .textStyle(.content400Bold)
                    .foregroundStyle(.foregroundDefault)

                if let detail {
                    Text(detail)
                        .textStyle(.footnote200)
                        .foregroundStyle(.foregroundSecondary)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(.all, .medium)
        .background(.backgroundTinted)
        .clipShape(.rect(cornerRadius: DesignSystem.CornerRadius.medium))
        .accessibilityElement(children: .combine)
        .accessibilityIdentifier(AccessibilityID.card)
    }
}

private extension AppClipConfirmationCard {
    enum AccessibilityID {
        static let card: String = "appClip.confirmation"
    }
}

#Preview("Le livre seul") {
    AppClipConfirmationCard("app_clip.confirmation.inventory")
        .padding(.all, .medium)
}

#Preview("Avec la demande d'ami·e") {
    AppClipConfirmationCard(
        "app_clip.confirmation.inventory",
        detail: "app_clip.confirmation.friend_request.sent \("Camille")"
    )
    .padding(.all, .medium)
}
