//
//  CompactLabelStyle.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 02/01/2027.
//

import SwiftUI

/// The icon beside its title, as a label draws them outside a `List`.
///
/// Inside one, the system styles give every icon the same wide column, to line up the titles of
/// the rows. A button or a tag laid in a cell has no row to line up with.
struct CompactLabelStyle: LabelStyle {
    func makeBody(configuration: Configuration) -> some View {
        HStack(spacing: .small) {
            configuration.icon
            configuration.title
        }
    }
}

extension LabelStyle where Self == CompactLabelStyle {
    static var compact: CompactLabelStyle { .init() }
}
