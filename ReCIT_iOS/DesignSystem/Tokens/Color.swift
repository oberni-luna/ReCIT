//
//  Color.swift
// DansMaPoche
//
//  Created by Olivier Berni on 28/10/2024.
//

import Foundation
import SwiftUI

public extension DesignSystem {

    enum Color {

        case foregroundDefault
        case foregroundInverse
        case foregroundDisable
        case foregroundSecondary
        case foregroundTinted
        case foregroundTintedInverse
        case foregroundError
        case foregroundPlaceholder
        /// The system's own disclosure chevron, for an accessory drawn beside one.
        case foregroundDisclosure

        case backgroundDefault
        case backgroundInverse
        case backgroundDisable
        case backgroundSecondary
        case backgroundGrouped
        case backgroundGroupedElevated
        case backgroundGroupedCell
        case backgroundForm
        case backgroundFormCell
        case backgroundShade
        case backgroundTinted
        case backgroundTintedInverse
        case backgroundError

        case borderDefault
        case borderTinted
        case borderError

        /// The off-white passe-partout between a painting and its frame, on an empty screen.
        case paintingMat
        /// The hairline where the passe-partout's bevel meets the painting.
        case paintingMatBevel
        /// The warm light that crosses a painting while its screen is loading.
        case paintingLight

        case clear

        public var color: SwiftUI.Color {
            switch self {
            case .clear: .clear
            case .foregroundDefault:
                .init(light: .init("color/gray/900"), dark: .init("color/gray/50"))
            case .foregroundInverse:
                .init(light: .init("color/gray/50"), dark: .init("color/gray/900"))
            // Six tokens are veils, not colours: they are stated as an alpha over black or
            // white so they take the tint of whatever sits behind them. They have no colorset —
            // in Figma they alias the `color/white-0x` / `color/black-0x` primitives, which have
            // no counterpart in Assets.xcassets either.
            case .foregroundDisable:
                .init(light: .init("color/gray/400"), dark: .white.opacity(0.5))
            case .foregroundSecondary:
                .init(light: .black.opacity(0.5), dark: .white.opacity(0.6))
            case .foregroundTinted, .borderTinted:
                .init(light: .init("color/green/700"), dark: .init("color/green/200"))
            case .foregroundTintedInverse:
                .init(light: .init("color/green/100"), dark: .init("color/green/900"))
            case .foregroundError, .borderError:
                .init(light: .init("color/red/800"), dark: .init("color/red/400"))
            case .foregroundPlaceholder:
                .init(light: .black.opacity(0.4), dark: .white.opacity(0.3))
            case .foregroundDisclosure:
                .init(uiColor: .tertiaryLabel)
            case .backgroundDefault:
                .init(light: .init("color/gray/0"), dark: .init("color/gray/1000"))
            case .backgroundInverse:
                    .init(light: .init("color/gray/900"), dark: .init("color/gray/200"))
            case .backgroundDisable:
                    .init(light: .init("color/gray/200"), dark: .white.opacity(0.1))
            case .backgroundSecondary:
                    .init(light: .init("color/gray/50"), dark: .init("color/gray/800"))
            // Behind a tab's root list. In dark, pure black, so the system's own cell grey
            // reads as a card on it — `backgroundSecondary` is nearly that grey and the cells
            // melted into it.
            case .backgroundGrouped:
                    .init(light: .init("color/gray/50"), dark: .init("color/gray/1000"))
            // The same, behind a list shown in a sheet. A sheet raises its cells to a lighter
            // grey, so its backdrop sits one step above black — between the two, not on either.
            case .backgroundGroupedElevated:
                    .init(light: .init("color/gray/50"), dark: .init("color/gray/900"))
            // The ground the system gives an inset-grouped list's cells, white in light, its own
            // grey in dark, raised in a sheet: for a card drawn outside a cell to sit among them.
            case .backgroundGroupedCell:
                .init(uiColor: .secondarySystemGroupedBackground)
            // Behind a form and the book screen, and under each of their cards. In dark the
            // cards sit a step *below* the ground — `backgroundShade` over `gray/800` — the book
            // screen's look, which the forms copy. The cards are named rather than left to the
            // system, whose cell grey rises to the ground's own in a sheet and melted into it.
            // The values are spelled out because nesting two dynamic colours does not resolve:
            // in Figma the pair aliases `background/secondary`, then `background/default` and
            // `background/shade`.
            case .backgroundForm:
                    .init(light: .init("color/gray/50"), dark: .init("color/gray/800"))
            case .backgroundFormCell:
                    .init(light: .init("color/gray/0"), dark: .black.opacity(0.4))
            // The sixth veil: a shade that darkens whatever it lies on, by nothing in light.
            // `color/black-04` in dark, the form card's fill.
            case .backgroundShade:
                    .init(light: .black.opacity(0), dark: .black.opacity(0.4))
            case .backgroundTinted:
                    .init(light: .init("color/green/100"), dark: .init("color/green/900"))
            case .backgroundTintedInverse:
                    .init(light: .init("color/green/800"), dark: .init("color/green/200"))
            case .backgroundError:
                    .init(light: .init("color/red/100"), dark: .init("color/gray/700"))

            // Like the four veils above, a border is a *veil over whatever is behind it*, not a
            // colour of its own: on white, on the sorting panel's half-opaque wash, and on a
            // shelf's watercolour it has to read as the same hairline. A solid grey does that on
            // exactly one backdrop — `gray/200` is slightly green (it carries the brand tint into
            // the greys) and on anything but pure white it read as a drawn line rather than an
            // edge.
            case .borderDefault:
                    .init(light: .black.opacity(0.1), dark: .white.opacity(0.1))
            // A passe-partout is paper, not interface: the same off-white in light and in dark,
            // where only the frame around it changes, oak to walnut. Figma has no variable for
            // it; the mockups baked it into the framed image (`#FAF8F3`).
            case .paintingMat:
                .init(red: 250 / 255, green: 248 / 255, blue: 243 / 255)
            // A veil, so it darkens the mat by the same step whatever the mode.
            case .paintingMatBevel:
                .black.opacity(0.18)
            // Sunlight through Hammershøi's windows, not interface: the same warm veil in light
            // and in dark, laid over the canvas only. Figma has no variable for it.
            case .paintingLight:
                .init(red: 255 / 255, green: 244 / 255, blue: 220 / 255).opacity(0.4)
            }
        }

        public var uiColor: UIColor {
            switch self {
            case .clear: .clear
            default:
                UIColor { traitCollection in
                    traitCollection.userInterfaceStyle == .dark
                    ? UIColor(.black)
                    : UIColor(.white)
                }
            }
        }
    }
}

extension SwiftUI.Color {
    init(light: SwiftUI.Color, dark: SwiftUI.Color) {
        self = SwiftUI.Color(UIColor { traitCollection in
            traitCollection.userInterfaceStyle == .dark
                ? UIColor(dark)
                : UIColor(light)
        })
    }
}

extension View {
    @inlinable public func foregroundStyle(_ style: DesignSystem.Color) -> some View {
        self.foregroundStyle(style.color)
    }

    @inlinable public func background(_ style: DesignSystem.Color, ignoresSafeAreaEdges edges: Edge.Set = .all) -> some View {
        self.background(style.color, ignoresSafeAreaEdges: edges)
    }

    @inlinable public func tint(_ tint: DesignSystem.Color) -> some View {
        self.tint(tint.color)
    }
}

extension DesignSystem.Color: CaseIterable {}

#Preview {
    Grid {
        ForEach(DesignSystem.Color.allCases, id: \.self) { color in
            Rectangle()
                .frame(width: 64, height: 64)
                .backgroundStyle(color.color)
        }
    }
}
