//
//  AuthWallHeadline.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 01/01/2027.
//

import SwiftUI

/// The welcome screen's name, tagline and promise, which stay over the form. Folded, only the
/// name is left, at the size of a navigation bar's title, or nothing when something else is there.
struct AuthWallHeadline: View {
    /// The height of the back button the folded name stands beside.
    static let foldedHeight: CGFloat = 44
    private static let foldedScale: CGFloat =
        DesignSystem.TextStyle.title50.size / DesignSystem.TextStyle.title200.size

    let isFolded: Bool
    /// Whether the name stays once folded.
    var keepsName: Bool = true

    var body: some View {
        // The three lines are always laid out, at the same distances: folding fades the last two
        // and leaves the room they took, so they go up with the name instead of staying behind.
        VStack(spacing: .medium) {
            VStack(spacing: .xSmall) {
                Text("welcome.app_name")
                    .textStyle(.title200)
                    .foregroundStyle(.foregroundDefault)
                    .scaleEffect(isFolded ? Self.foldedScale : 1)
                    .frame(minHeight: Self.foldedHeight)
                    .accessibilityAddTraits(.isHeader)
                    .modifier(FoldedAway(isFolded: isFolded && keepsName == false))

                Text("welcome.tagline")
                    .textStyle(.content300)
                    .foregroundStyle(.foregroundTinted)
                    .modifier(foldedAway)
            }

            Text("welcome.pitch")
                .textStyle(.content400)
                .foregroundStyle(.foregroundDefault)
                .padding(.horizontal, .xLarge)
                .modifier(foldedAway)
        }
        .multilineTextAlignment(.center)
        .fixedSize(horizontal: false, vertical: true)
        .frame(maxWidth: .infinity)
        .geometryGroup()
        .frame(height: isFolded ? Self.foldedHeight : nil, alignment: .top)
    }

    private var foldedAway: FoldedAway {
        .init(isFolded: isFolded)
    }
}

#Preview("Entier") {
    AuthWallHeadline(isFolded: false)
        .background(.backgroundTinted)
        .preferredColorScheme(.dark)
}

#Preview("Replié") {
    AuthWallHeadline(isFolded: true)
        .background(.backgroundTinted)
        .preferredColorScheme(.dark)
}
