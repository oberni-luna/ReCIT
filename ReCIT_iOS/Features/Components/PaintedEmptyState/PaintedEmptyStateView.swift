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
    private enum Secondary {
        case action(EmptyStateView.Action)
        case share(DeepLink, title: LocalizedStringResource, subject: String, identifier: String?)
    }

    private let painting: EmptyStatePainting
    private let title: LocalizedStringResource
    private let message: LocalizedStringResource
    private var primaryAction: EmptyStateView.Action?
    private var secondary: Secondary?
    private var showsPainting: Bool = true
    private var isLoading: Bool = false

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
                    .lightSweep(isLoading)
                    .transition(.opacity)
            }

            VStack(spacing: .small) {
                HStack(spacing: .small) {
                    Text(title)
                        .textStyle(.title50)
                        .foregroundStyle(.foregroundDefault)

                    // The light on the painting is quiet; this says plainly that it is loading.
                    if isLoading {
                        SectionLoadingIndicator()
                    }
                }

                Text(message)
                    .textStyle(.content300)
                    .foregroundStyle(.foregroundSecondary)
            }
            .multilineTextAlignment(.center)
            // Wraps rather than shrinks: at the largest Dynamic Type sizes a truncated empty
            // state says even less than an empty screen.
            .fixedSize(horizontal: false, vertical: true)
            .padding(.horizontal, .small)

            if primaryAction != nil || secondary != nil {
                VStack(spacing: .sMedium) {
                    if let primaryAction {
                        PaintedEmptyStateButton(primaryAction)
                            .buttonStyle(.primary())
                    }
                    switch secondary {
                    case let .action(action):
                        PaintedEmptyStateButton(action)
                            .buttonStyle(.secondary())
                    case let .share(link, title, subject, identifier?):
                        DeepLinkShareLink(link, subject: subject)
                            .title(title)
                            .buttonStyle(.secondary())
                            .accessibilityIdentifier(identifier)
                    case let .share(link, title, subject, nil):
                        DeepLinkShareLink(link, subject: subject)
                            .title(title)
                            .buttonStyle(.secondary())
                    case nil:
                        EmptyView()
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
        copy.secondary = action.map(Secondary.action)
        return copy
    }

    /// A second way in that shares `link` through the system's share sheet, drawn as
    /// `secondaryAction` is, which it replaces. Absent when `link` is `nil` or cannot be built.
    /// - Parameters:
    ///   - link: What the shared link opens.
    ///   - title: The button's label.
    ///   - subject: The share's subject and its preview's title.
    ///   - accessibilityIdentifier: The button's identifier, for UI tests.
    func secondaryShare(
        _ link: DeepLink?,
        title: LocalizedStringResource,
        subject: String,
        accessibilityIdentifier: String? = nil
    ) -> Self {
        var copy: Self = self
        copy.secondary = link.map {
            .share(
                $0,
                title: title,
                subject: subject,
                identifier: accessibilityIdentifier
            )
        }
        return copy
    }

    /// Says the screen is not empty but loading: light crosses the painting and a small spinner
    /// follows the title. Give it no action.
    func loading(_ isLoading: Bool = true) -> Self {
        var copy: Self = self
        copy.isLoading = isLoading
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

#Preview("Partage") {
    PaintedEmptyStateView(
        .letter,
        title: "empty_state.friends.title",
        message: "empty_state.friends.message"
    )
    .primaryAction(.init(title: "empty_state.action.add_friends") {})
    .secondaryShare(
        .user(username: "lea"),
        title: "empty_state.action.invite_friends",
        subject: String(localized: "empty_state.friends.share.subject")
    )
}

#Preview("Chargement") {
    PaintedEmptyStateView(
        .drawingRoom,
        title: "activity.loading.title",
        message: "activity.loading.message"
    )
    .loading()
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
