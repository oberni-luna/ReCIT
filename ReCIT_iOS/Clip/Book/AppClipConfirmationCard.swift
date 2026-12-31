//
//  AppClipConfirmationCard.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// What an action that went through leaves over the foot of the screen: what is done, and under it
/// what else left with it. Announced as it appears, since it does not stay.
struct AppClipConfirmationCard: View {
    private let title: LocalizedStringResource
    private let detail: LocalizedStringResource?

    private var announcement: AttributedString {
        let texts: [String] = [title, detail].compactMap { $0.map { String(localized: $0) } }
        var announcement: AttributedString = .init(texts.joined(separator: ", "))
        announcement.accessibilitySpeechAnnouncementPriority = .high
        return announcement
    }

    init(
        _ title: LocalizedStringResource,
        detail: LocalizedStringResource? = nil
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
        .onAppear {
            AccessibilityNotification.Announcement(announcement).post()
        }
    }
}

private extension AppClipConfirmationCard {
    enum AccessibilityID {
        static let card: String = "appClip.confirmation"
    }
}

#Preview("Le livre seul") {
    AppClipConfirmationCard("app_clip.confirmation.recommendations \("L'Étranger")")
        .padding(.all, .medium)
}

#Preview("Avec la demande d'ami·e") {
    AppClipConfirmationCard(
        "app_clip.confirmation.inventory \("L'Étranger")",
        detail: "app_clip.confirmation.friend_request.sent \("Camille")"
    )
    .padding(.all, .medium)
}
