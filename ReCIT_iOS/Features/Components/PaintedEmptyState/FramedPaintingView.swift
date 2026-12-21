//
//  FramedPaintingView.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 20/12/2026.
//

import SwiftUI

/// A painting in its passe-partout and frame, its credits underneath — oak in light, walnut in
/// dark, through the `painting.frame` image set.
///
/// The frame hugs the painting's proportions inside the mockups' 361 × 200 pt box (« œuvre » in
/// `Empty State / Œuvre`, `1321:503`), and shrinks with the width it is offered. A tap opens the
/// painting alone in the Plein écran, zooming out of the frame.
struct FramedPaintingView: View {
    /// The largest box the frame and its shadow take.
    private static let maximumSize: CGSize = .init(width: 361, height: 200)
    /// The frame's width on screen, also the cap insets of `painting.frame`: its corners are cut
    /// 13 pt square, whatever stretches between them.
    private static let frameWidth: CGFloat = 13
    private static let matWidth: CGFloat = 9
    /// Room around the frame for its shadow, so the box never clips it.
    private static let shadowMargin: CGFloat = 7
    private static let accessibilityIdentifier: String = "e2e.emptyState.painting"

    private let painting: EmptyStatePainting
    private var isLit: Bool = false

    init(_ painting: EmptyStatePainting) {
        self.painting = painting
    }

    var body: some View {
        VStack(spacing: .small) {
            framedPainting
                .enlargeablePicture(
                    .asset(painting.assetName),
                    caption: painting.caption,
                    accessibilityLabel: painting.accessibilityLabel,
                    opening: .zoom(from: .none)
                )
                .accessibilityIdentifier(Self.accessibilityIdentifier)
                .padding(.all, Self.shadowMargin)
                .frame(
                    maxWidth: Self.maximumSize.width,
                    maxHeight: Self.maximumSize.height
                )

            credits
        }
    }

    private var framedPainting: some View {
        Image(painting.assetName)
            .resizable()
            .scaledToFit()
            .paintingLightSweep(isLit)
            .overlay {
                Rectangle()
                    .stroke(DesignSystem.Color.paintingMatBevel.color, lineWidth: 1)
            }
            .padding(.all, Self.matWidth)
            .background {
                Rectangle()
                    .fill(DesignSystem.Color.paintingMat.color.shadow(DesignSystem.Shadow.paintingMatInner.innerStyle))
                    // Under the frame's inner lip as well, so its anti-aliased edge never shows
                    // the screen through.
                    .padding(.all, -1)
            }
            .padding(.all, Self.frameWidth)
            .background {
                Image("painting.frame")
                    .resizable(
                        capInsets: .init(
                            top: Self.frameWidth,
                            leading: Self.frameWidth,
                            bottom: Self.frameWidth,
                            trailing: Self.frameWidth
                        ),
                        resizingMode: .stretch
                    )
            }
            .compositingGroup()
            .shadow(.paintingFrame)
    }

    /// The title in italic with its year, then the painter. VoiceOver has read them already, on
    /// the painting.
    private var credits: some View {
        VStack(spacing: .xxSmall) {
            Text("empty_state.painting.credit \(Text(painting.title).italic()) \(String(painting.year))")
            Text(verbatim: "\(EmptyStatePainting.artist) \(EmptyStatePainting.artistLifespan)")
        }
        .textStyle(.footnote200)
        .foregroundStyle(.foregroundSecondary)
        .multilineTextAlignment(.center)
        .fixedSize(horizontal: false, vertical: true)
        .accessibilityHidden(true)
    }
}

extension FramedPaintingView {
    /// Crosses the canvas with light, as a screen that is loading does (`PaintingLightSweep`).
    func lightSweep(_ isActive: Bool = true) -> Self {
        var copy: Self = self
        copy.isLit = isActive
        return copy
    }
}

#Preview("Les neuf, clair") {
    ScrollView {
        VStack(spacing: .xLarge) {
            ForEach(EmptyStatePainting.allCases, id: \.self) { painting in
                FramedPaintingView(painting)
            }
        }
        .padding(.all, .medium)
    }
    .preferredColorScheme(.light)
}

#Preview("Les neuf, sombre") {
    ScrollView {
        VStack(spacing: .xLarge) {
            ForEach(EmptyStatePainting.allCases, id: \.self) { painting in
                FramedPaintingView(painting)
            }
        }
        .padding(.all, .medium)
    }
    .background(.backgroundDefault)
    .preferredColorScheme(.dark)
}
