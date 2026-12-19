//
//  ActivityBackdrop.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/12/2026.
//

import SwiftUI

/// The cover of À la une, blurred and faint, colouring the top of Réseau up under the
/// navigation bar, as the Fiche livre's header does.
struct ActivityBackdrop: View {
    let imageUrl: String?

    /// Nothing until laid out: the cover is loaded at the size it fills, and a load started at
    /// none would draw nothing for good.
    @State private var width: CGFloat = 0

    var body: some View {
        if let url = imageUrl.flatMap(URL.init(string:)) {
            Color.clear
                .frame(height: Layout.height)
                .frame(maxWidth: .infinity)
                .onGeometryChange(for: CGFloat.self) { proxy in
                    proxy.size.width
                } action: { newWidth in
                    width = newWidth
                }
                .overlay {
                    if width > 0 {
                        CachedAsyncImage(url: url) { image in
                            image
                                .resizable()
                                .scaledToFill()
                        } placeholder: {
                            Color.clear
                        }
                    }
                }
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
