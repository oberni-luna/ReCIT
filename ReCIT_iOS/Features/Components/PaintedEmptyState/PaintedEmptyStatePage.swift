//
//  PaintedEmptyStatePage.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 20/12/2026.
//

import SwiftUI

/// A painted empty state as a page of its own: centred in the height the page shows when it fits,
/// scrolled from the top with `.large` above and below when Dynamic Type makes it taller.
struct PaintedEmptyStatePage: View {
    private let emptyState: PaintedEmptyStateView

    init(_ emptyState: PaintedEmptyStateView) {
        self.emptyState = emptyState
    }

    var body: some View {
        ScrollView {
            emptyState
                .padding(.vertical, .large)
        }
        .defaultScrollAnchor(.center, for: .alignment)
    }
}

#Preview {
    PaintedEmptyStatePage(
        PaintedEmptyStateView(
            .easel,
            title: "lists.empty.heading",
            message: "empty_state.lists.message"
        )
        .primaryAction(.init(title: "lists.empty.action.create.title") {})
    )
}
