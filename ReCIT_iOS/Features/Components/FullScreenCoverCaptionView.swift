//
//  FullScreenCoverCaptionView.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 20/12/2026.
//

import SwiftUI

/// A picture's legend in the Plein écran, three centred lines over the Regular material.
struct FullScreenCoverCaptionView: View {
    private let caption: FullScreenCoverCaption

    init(_ caption: FullScreenCoverCaption) {
        self.caption = caption
    }

    var body: some View {
        VStack(spacing: .xSmall) {
            Text(caption.title)
                .textStyle(.content300)
                .italic()
                .foregroundStyle(.foregroundDefault)

            VStack(spacing: .xxSmall) {
                Text(verbatim: caption.byline)
                Text(caption.provenance)
            }
            .textStyle(.footnote200)
            .foregroundStyle(.foregroundSecondary)
        }
        .multilineTextAlignment(.center)
        .fixedSize(horizontal: false, vertical: true)
        .padding(.horizontal, .large)
        .accessibilityElement(children: .combine)
    }
}

#Preview {
    FullScreenCoverCaptionView(EmptyStatePainting.strandgade.caption)
        .padding(.vertical, .large)
        .background(.regularMaterial)
}
