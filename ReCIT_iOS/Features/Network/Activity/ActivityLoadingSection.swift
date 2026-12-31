//
//  ActivityLoadingSection.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 21/12/2026.
//

import SwiftUI

/// Activité while it is worked out, or while my network has not synced once: the painting of
/// Activité's empty screen, light crossing it, and a sentence saying what is going on — in place
/// of a spinner on a blank list.
///
/// Fades in after `delay` only: a build that ends sooner goes straight to its sections rather
/// than flashing the painting. The same painting as the empty screen, so when the build finds no
/// network only the words change.
struct ActivityLoadingSection: View {
    private static let delay: Duration = .milliseconds(300)

    @State private var isShown: Bool = false

    var body: some View {
        PaintedEmptyStateSection(
            PaintedEmptyStateView(
                .drawingRoom,
                title: "activity.loading.title",
                message: "activity.loading.message"
            )
            .loading()
        )
        .opacity(isShown ? 1 : 0)
        .accessibilityHidden(isShown == false)
        .task {
            try? await Task.sleep(for: Self.delay)
            withAnimation(.easeOut) {
                isShown = true
            }
        }
    }
}

#Preview {
    List {
        ActivityLoadingSection()
    }
    .applyListBackground(.backgroundDefault)
}
