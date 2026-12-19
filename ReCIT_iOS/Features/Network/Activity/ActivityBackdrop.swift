//
//  ActivityBackdrop.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/12/2026.
//

import SwiftUI

/// The cover of À la une, blurred and faint, colouring the top of Activité up under the
/// navigation bar, as the Fiche livre's header does.
struct ActivityBackdrop: View {
    let imageUrl: String?

    var body: some View {
        if let url = imageUrl.flatMap(URL.init(string:)) {
            CachedAsyncImage(url: url) { image in
                image
                    .resizable()
                    .scaledToFill()
            } placeholder: {
                Color.clear
            }
            .frame(height: Layout.height)
            .frame(maxWidth: .infinity)
            .clipped()
            .blur(radius: 80)
            .opacity(0.1)
            .ignoresSafeArea(.all)
            .allowsHitTesting(false)
            .accessibilityHidden(true)
        }
    }
}

private extension ActivityBackdrop {
    enum Layout {
        static let height: CGFloat = 560
    }
}

#Preview {
    ActivityBackdrop(imageUrl: "https://inventaire.io/img/entities/preview.jpg")
}
