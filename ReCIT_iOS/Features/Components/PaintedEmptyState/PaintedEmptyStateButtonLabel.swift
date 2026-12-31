//
//  PaintedEmptyStateButtonLabel.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 31/12/2026.
//

import SwiftUI

/// The title of a `PaintedEmptyStateButton`, as wide as the space it is given when `fillsWidth`.
struct PaintedEmptyStateButtonLabel: View {
    private let title: LocalizedStringKey
    private let fillsWidth: Bool

    init(
        _ title: LocalizedStringKey,
        fillsWidth: Bool
    ) {
        self.title = title
        self.fillsWidth = fillsWidth
    }

    var body: some View {
        Text(title)
            .frame(maxWidth: fillsWidth ? .infinity : nil)
    }
}

#Preview {
    PaintedEmptyStateButtonLabel("groups.find", fillsWidth: false)
}
