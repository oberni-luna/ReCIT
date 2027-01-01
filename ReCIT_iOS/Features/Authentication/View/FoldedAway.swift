//
//  FoldedAway.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 01/01/2027.
//

import SwiftUI

/// Fades a line out as the headline folds, sooner than the fields reach its place, and back in
/// once they have left it. Only the opacity has its own pace: the line moves with the headline.
struct FoldedAway: ViewModifier {
    let isFolded: Bool

    func body(content: Content) -> some View {
        content
            .animation(isFolded ? .easeOut(duration: 0.08) : .easeIn(duration: 0.15).delay(0.1)) { line in
                line.opacity(isFolded ? 0 : 1)
            }
            .accessibilityHidden(isFolded)
    }
}
