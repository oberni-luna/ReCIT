//
//  PaintedEmptyStateSlotButton.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 31/12/2026.
//

import SwiftUI

/// One of the two buttons of a `PaintedEmptyStateView`, an action or a share, styled by the view
/// for the slot it takes.
struct PaintedEmptyStateSlotButton: View {
    private enum Content {
        case action(EmptyStateView.Action)
        case share(DeepLink, title: LocalizedStringResource, subject: String, identifier: String?)
    }

    private let content: Content

    init(_ action: EmptyStateView.Action) {
        content = .action(action)
    }

    init(
        sharing link: DeepLink,
        title: LocalizedStringResource,
        subject: String,
        accessibilityIdentifier: String? = nil
    ) {
        content = .share(
            link,
            title: title,
            subject: subject,
            identifier: accessibilityIdentifier
        )
    }

    var body: some View {
        switch content {
        case let .action(action):
            PaintedEmptyStateButton(action)
        case let .share(link, title, subject, identifier):
            DeepLinkShareLink(link, subject: subject)
                .title(title)
                .accessibilityIdentifier(identifier ?? "", isEnabled: identifier != nil)
        }
    }
}

#Preview("Action") {
    PaintedEmptyStateSlotButton(.init(title: "groups.find") {})
        .buttonStyle(.primary())
}

#Preview("Partage") {
    PaintedEmptyStateSlotButton(
        sharing: .user(username: "lea"),
        title: "empty_state.action.invite_friends",
        subject: String(localized: "empty_state.friends.share.subject")
    )
    .buttonStyle(.primary())
}
