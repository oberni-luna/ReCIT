//
//  PaintedEmptyStateView.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 20/12/2026.
//

import SwiftUI

/// An empty screen's first view: a framed painting with its credits, a title, a sentence, and up
/// to two ways out — `Empty State / Œuvre` (`1321:503`).
///
/// Like `EmptyStateView`, it does not place itself: it is as tall as what it holds, and the screen
/// mounting it decides where it goes. `EmptyStateView` stays for the other absences (no result, an
/// empty Présentation).
struct PaintedEmptyStateView: View {
    private let painting: EmptyStatePainting
    private let title: LocalizedStringResource
    private let message: LocalizedStringResource
    private var primaryAction: EmptyStateView.Action?
    private var secondaryAction: EmptyStateView.Action?
    private var showsPainting: Bool = true

    init(
        _ painting: EmptyStatePainting,
        title: LocalizedStringResource,
        message: LocalizedStringResource
    ) {
        self.painting = painting
        self.title = title
        self.message = message
    }

    var body: some View {
        VStack(spacing: .large) {
            if showsPainting {
                FramedPaintingView(painting)
                    .transition(.opacity)
            }

            VStack(spacing: .small) {
                Text(title)
                    .textStyle(.title50)
                    .foregroundStyle(.foregroundDefault)

                Text(message)
                    .textStyle(.content300)
                    .foregroundStyle(.foregroundSecondary)
            }
            .multilineTextAlignment(.center)
            // Wraps rather than shrinks: at the largest Dynamic Type sizes a truncated empty
            // state says even less than an empty screen.
            .fixedSize(horizontal: false, vertical: true)
            .padding(.horizontal, .small)

            if primaryAction != nil || secondaryAction != nil {
                VStack(spacing: .sMedium) {
                    if let primaryAction {
                        PaintedEmptyStateButton(primaryAction)
                            .buttonStyle(.primary())
                    }
                    if let secondaryAction {
                        PaintedEmptyStateButton(secondaryAction)
                            .buttonStyle(.secondary())
                    }
                }
            }
        }
        .padding(.horizontal, .medium)
        .frame(maxWidth: .infinity)
    }
}

extension PaintedEmptyStateView {
    /// The button that does what the empty screen is waiting for.
    func primaryAction(_ action: EmptyStateView.Action?) -> Self {
        var copy: Self = self
        copy.primaryAction = action
        return copy
    }

    /// A second way in, drawn quieter than the first.
    func secondaryAction(_ action: EmptyStateView.Action?) -> Self {
        var copy: Self = self
        copy.secondaryAction = action
        return copy
    }

    /// Leaves out the painting and its credits — Recherche, while the keyboard takes the bottom of
    /// the screen.
    func paintingHidden(_ isHidden: Bool = true) -> Self {
        var copy: Self = self
        copy.showsPainting = isHidden == false
        return copy
    }
}

#Preview("Deux boutons, clair") {
    PaintedEmptyStateView(
        .strandgade,
        title: "empty_state.groups.title",
        message: "empty_state.groups.message"
    )
    .primaryAction(.init(title: "groups.find") {})
    .secondaryAction(.init(title: "groups.create") {})
    .preferredColorScheme(.light)
}

#Preview("Deux boutons, sombre") {
    PaintedEmptyStateView(
        .fourRooms,
        title: "empty_state.groups.title",
        message: "empty_state.groups.message"
    )
    .primaryAction(.init(title: "groups.find") {})
    .secondaryAction(.init(title: "groups.create") {})
    .frame(maxHeight: .infinity)
    .background(.backgroundDefault)
    .preferredColorScheme(.dark)
}

#Preview("Sans bouton") {
    PaintedEmptyStateView(
        .tallWindows,
        title: "empty_state.groups.title",
        message: "empty_state.groups.message"
    )
}

#Preview("Sans tableau") {
    PaintedEmptyStateView(
        .tallWindows,
        title: "empty_state.groups.title",
        message: "empty_state.groups.message"
    )
    .paintingHidden()
}
