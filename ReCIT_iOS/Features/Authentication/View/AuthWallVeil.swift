//
//  AuthWallVeil.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 01/01/2027.
//

import SwiftUI

/// The green laid over the wall once the form stands on it: the covers stay readable at the top
/// and close under the fields.
struct AuthWallVeil: View {
    private static let color: Color = .init("color/green/900")

    /// Whether the keyboard is up, the fields then reaching the top of the screen.
    let isFolded: Bool

    var body: some View {
        ZStack {
            LinearGradient(
                stops: [
                    .init(color: Self.color.opacity(0), location: 0),
                    .init(color: Self.color.opacity(0.25), location: 0.22),
                    .init(color: Self.color.opacity(0.85), location: 0.4),
                    .init(color: Self.color, location: 0.5)
                ],
                startPoint: .top,
                endPoint: .bottom
            )

            LinearGradient(
                stops: [
                    .init(color: Self.color.opacity(0.4), location: 0),
                    .init(color: Self.color.opacity(0.9), location: 0.18),
                    .init(color: Self.color, location: 0.24)
                ],
                startPoint: .top,
                endPoint: .bottom
            )
            .opacity(isFolded ? 1 : 0)
        }
        .ignoresSafeArea()
        .allowsHitTesting(false)
    }
}

#Preview {
    AuthWallVeil(isFolded: false)
}
