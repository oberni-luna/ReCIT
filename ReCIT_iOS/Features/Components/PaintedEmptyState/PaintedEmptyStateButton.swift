//
//  PaintedEmptyStateButton.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 20/12/2026.
//

import SwiftUI

/// One way out of a painted empty state, styled by whoever places it.
struct PaintedEmptyStateButton: View {
    private let action: EmptyStateView.Action

    init(_ action: EmptyStateView.Action) {
        self.action = action
    }

    var body: some View {
        if let identifier = action.accessibilityIdentifier {
            Button(action.title, action: action.handler)
                .accessibilityIdentifier(identifier)
        } else {
            Button(action.title, action: action.handler)
        }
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
