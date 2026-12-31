//
//  PaintedEmptyStateButton.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 20/12/2026.
//

import SwiftUI

/// One way out of an empty state, painted or not, styled by whoever places it.
struct PaintedEmptyStateButton: View {
    private let action: EmptyStateView.Action

    private var fillsWidth: Bool = false

    init(_ action: EmptyStateView.Action) {
        self.action = action
    }

    var body: some View {
        if let identifier = action.accessibilityIdentifier {
            Button(action: action.handler) {
                PaintedEmptyStateButtonLabel(action.title, fillsWidth: fillsWidth)
            }
            .accessibilityIdentifier(identifier)
        } else {
            Button(action: action.handler) {
                PaintedEmptyStateButtonLabel(action.title, fillsWidth: fillsWidth)
            }
        }
    }
}

extension PaintedEmptyStateButton {
    /// Whether the button is as wide as the space it is given, instead of as its title.
    func fillsWidth(_ fillsWidth: Bool = true) -> Self {
        var copy: Self = self
        copy.fillsWidth = fillsWidth
        return copy
    }
}

#Preview {
    VStack {
        PaintedEmptyStateButton(.init(title: "groups.find") {})
            .buttonStyle(.primary())
        PaintedEmptyStateButton(.init(title: "groups.create") {})
            .buttonStyle(.secondary())
    }
}
