//
//  FailureBanner.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 25/10/2026.
//

import SwiftUI

/// Why something the reader asked for did not go through, in their terms, next to what tries it
/// again.
struct FailureBanner: View {
    let title: String.LocalizationValue
    var explanation: String.LocalizationValue?
    let accessibilityIdentifier: String

    var body: some View {
        HStack(alignment: .top, spacing: .small) {
            Image(systemName: "exclamationmark.triangle")
                .foregroundStyle(.foregroundError)

            VStack(alignment: .leading, spacing: .xSmall) {
                Text(String(localized: title))
                    .textStyle(.content400Bold)
                    .foregroundStyle(.foregroundError)

                if let explanation {
                    Text(String(localized: explanation))
                        .textStyle(.footnote200)
                        .foregroundStyle(.foregroundDefault)
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.all, .sMedium)
        .background(.backgroundError)
        .clipShape(.rect(cornerRadius: DesignSystem.CornerRadius.medium))
        .accessibilityElement(children: .combine)
        .accessibilityIdentifier(accessibilityIdentifier)
    }
}

#Preview("Avec une explication") {
    FailureBanner(
        title: "create_book.failure.network.title",
        explanation: "create_book.failure.network.body",
        accessibilityIdentifier: "preview"
    )
    .padding(.all, .medium)
}

#Preview("Le titre seul") {
    FailureBanner(
        title: "app_clip.failure.unreachable.message",
        accessibilityIdentifier: "preview"
    )
    .padding(.all, .medium)
}
