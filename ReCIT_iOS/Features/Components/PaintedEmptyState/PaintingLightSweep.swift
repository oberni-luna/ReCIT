//
//  PaintingLightSweep.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 21/12/2026.
//

import SwiftUI

/// A band of warm light crossing a painting from its top left corner, then a pause — what a
/// painted screen shows instead of a spinner while it is loading. With Reduce Motion the
/// painting breathes instead, between full and slightly faded.
///
/// Laid over the canvas only, never the mat or the frame, so the light reads as falling on the
/// painting rather than on the interface.
struct PaintingLightSweep: ViewModifier {
    /// One crossing, then the pause before the next.
    private static let sweepDuration: Double = 1.8
    private static let period: Double = 3
    /// Half the band's width, along the diagonal, as a fraction of the painting.
    private static let halfBand: Double = 0.35
    private static let breathingOpacity: Double = 0.8

    let isActive: Bool

    @Environment(\.accessibilityReduceMotion) private var reduceMotion: Bool

    func body(content: Content) -> some View {
        if isActive == false {
            content
        } else if reduceMotion {
            content
                .phaseAnimator([1, Self.breathingOpacity]) { view, opacity in
                    view.opacity(opacity)
                } animation: { _ in
                    .easeInOut(duration: Self.period / 2)
                }
        } else {
            content
                .overlay {
                    TimelineView(.animation) { context in
                        band(at: context.date)
                    }
                    .blendMode(.screen)
                    .allowsHitTesting(false)
                    .accessibilityHidden(true)
                }
        }
    }

    /// The band where `date` puts it: from just before the top left corner to just past the
    /// bottom right one, eased, then out of sight until the period ends.
    private func band(at date: Date) -> some View {
        let elapsed: Double = date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: Self.period)
        let progress: Double = min(elapsed / Self.sweepDuration, 1)
        let eased: Double = progress * progress * (3 - 2 * progress)
        let center: Double = -Self.halfBand + eased * (1 + 2 * Self.halfBand)
        return LinearGradient(
            colors: [.clear, DesignSystem.Color.paintingLight.color, .clear],
            startPoint: .init(x: center - Self.halfBand, y: center - Self.halfBand),
            endPoint: .init(x: center + Self.halfBand, y: center + Self.halfBand)
        )
        .opacity(progress < 1 ? 1 : 0)
    }
}

extension View {
    /// Crosses the view with `PaintingLightSweep`'s light while `isActive`.
    func paintingLightSweep(_ isActive: Bool = true) -> some View {
        modifier(PaintingLightSweep(isActive: isActive))
    }
}

#Preview {
    Image("painting.drawingRoom")
        .resizable()
        .scaledToFit()
        .paintingLightSweep()
        .padding(.all, .medium)
}
