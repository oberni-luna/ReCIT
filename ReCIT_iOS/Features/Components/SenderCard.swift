//
//  SenderCard.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// Who sent the book on screen, « Partagé par » over their name: the rows of a list's section,
/// which draws the card's ground. `actionRow` is the row under the name, if any.
///
/// Plain values only, with neither the store nor a model: the App Clip draws it too.
struct SenderCard<ActionRow: View>: View {
    private let name: String
    private let avatarURL: String?
    private let actionRow: ActionRow

    private var isRequestSent: Bool = false
    private var onOpenProfile: (() -> Void)?

    init(
        _ name: String,
        avatarURL: String?,
        @ViewBuilder actionRow: () -> ActionRow
    ) {
        self.name = name
        self.avatarURL = avatarURL
        self.actionRow = actionRow()
    }

    var body: some View {
        Group {
            if let onOpenProfile {
                Button(action: onOpenProfile) {
                    nameRow
                }
                .buttonStyle(.plain)
            } else {
                nameRow
            }
        }
        .accessibilityIdentifier(AccessibilityID.name)
        .alignmentGuide(.listRowSeparatorLeading) { $0[.leading] }

        actionRow
    }

    private var nameRow: some View {
        HStack(spacing: .sMedium) {
            AvatarThumbnail(
                .reader(username: name),
                imageUrl: avatarURL,
                side: Metrics.avatarSide
            )

            Text(name)
                .textStyle(.content400Bold)
                .foregroundStyle(.foregroundDefault)
                .withLabel(label: String(localized: "book.shared_by"))
                .frame(maxWidth: .infinity, alignment: .leading)

            if isRequestSent {
                Text("network.request.awaiting")
                    .textStyle(.footnote200)
                    .foregroundStyle(.foregroundSecondary)
            }
        }
        .contentShape(.rect)
        .accessibilityElement(children: .combine)
    }
}

extension SenderCard {
    /// Whether « Demande envoyée » stands at the end of the name's row.
    func requestSent(_ isRequestSent: Bool = true) -> Self {
        var copy: Self = self
        copy.isRequestSent = isRequestSent
        return copy
    }

    /// What touching the name does; without it, the name is not a button.
    func onOpenProfile(_ action: @escaping () -> Void) -> Self {
        var copy: Self = self
        copy.onOpenProfile = action
        return copy
    }
}

private extension SenderCard {
    enum Metrics {
        static var avatarSide: CGFloat { 40 }
    }

    enum AccessibilityID {
        static var name: String { "e2e.book.sender" }
    }
}

#Preview("Pas ami·es") {
    List {
        SenderCard("Camille", avatarURL: nil) {
            Button("invitation.add") { }
                .textStyle(.action300)
                .foregroundStyle(.foregroundTinted)
        }
        .onOpenProfile { }
    }
}

#Preview("Demande envoyée") {
    List {
        SenderCard("Camille", avatarURL: nil) { }
            .requestSent()
    }
}

#Preview("Ami·e") {
    List {
        SenderCard("Camille", avatarURL: nil) { }
    }
}
