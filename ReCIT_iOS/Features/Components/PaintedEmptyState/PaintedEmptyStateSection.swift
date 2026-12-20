//
//  PaintedEmptyStateSection.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 20/12/2026.
//

import SwiftUI

/// A painted empty state as a section of its own in a `List`: no cell behind it, no separator,
/// the list's margins given back so the painting gets the width it has elsewhere.
struct PaintedEmptyStateSection: View {
    private let emptyState: PaintedEmptyStateView

    init(_ emptyState: PaintedEmptyStateView) {
        self.emptyState = emptyState
    }

    var body: some View {
        Section {
            emptyState
                .padding(.vertical, .large)
                .listRowInsets()
                .listRowBackground(Color.clear)
                .listRowSeparator(.hidden)
        }
        .listSectionHorizontalMargins(0)
    }
}

#Preview {
    List {
        PaintedEmptyStateSection(
            PaintedEmptyStateView(
                .fourRooms,
                title: "empty_state.groups.title",
                message: "empty_state.groups.message"
            )
            .primaryAction(.init(title: "groups.find") {})
            .secondaryAction(.init(title: "groups.create") {})
        )
    }
    .applyListBackground(.backgroundGrouped)
}
