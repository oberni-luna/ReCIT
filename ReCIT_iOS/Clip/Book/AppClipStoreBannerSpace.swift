//
//  AppClipStoreBannerSpace.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// The room Apple's raised banner takes at the foot of the screen, with the one it leaves under
/// itself for a button. The banner answers nothing about its size, and follows the reader's text
/// size up to `largestTextSize`: what stands under it must stop growing there too.
struct AppClipStoreBannerSpace: View {
    static let largestTextSize: DynamicTypeSize = .xxxLarge

    @ScaledMetric(relativeTo: .body) private var textHeight: CGFloat = Metrics.textHeight

    var body: some View {
        Color.clear
            .frame(height: Metrics.fixedHeight + textHeight)
            .accessibilityHidden(true)
    }
}

private extension AppClipStoreBannerSpace {
    /// Measured on the banner, from its top to the foot of the button under it.
    enum Metrics {
        static let fixedHeight: CGFloat = 112
        static let textHeight: CGFloat = 69
    }
}

#Preview {
    AppClipStoreBannerSpace()
        .background(.backgroundTinted)
        .padding(.all, .medium)
}
