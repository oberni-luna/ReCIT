//
//  AuthLead.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// The sentence at the head of an account screen, beside the book's cover when it is about one.
struct AuthLead: View {
    private let copy: AuthScreenCopy

    init(_ copy: AuthScreenCopy) {
        self.copy = copy
    }

    var body: some View {
        HStack(spacing: .sMedium) {
            if let coverURL = copy.coverURL {
                CellThumbnail(imageUrl: coverURL, shape: .portrait)
                    .accessibilityHidden(true)
            }

            // `foregroundDefault`, not `foregroundSecondary`: on `green/900` the secondary veil
            // gives 4.5:1, just under AA for a sentence at this size.
            Text(copy.lead)
                .textStyle(.content300)
                .foregroundStyle(.foregroundDefault)
                // A markdown link keeps the tint, not the `foregroundStyle`, so the tint is what
                // has to read on `green/900`.
                .tint(.foregroundTinted)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

#Preview("L'app") {
    AuthLead(.signIn)
        .padding(.all, .medium)
        .background(.backgroundTinted)
        .preferredColorScheme(.dark)
}

#Preview("Un livre") {
    AuthLead(
        .init(
            lead: "app_clip.account.inventory.lead \("L'Étranger")",
            coverURL: "https://inventaire.io/img/entities/cover",
            submit: "app_clip.account.inventory.create"
        )
    )
    .padding(.all, .medium)
    .background(.backgroundTinted)
    .preferredColorScheme(.dark)
}
