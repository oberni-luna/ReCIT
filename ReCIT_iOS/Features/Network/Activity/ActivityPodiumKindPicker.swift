//
//  ActivityPodiumKindPicker.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftUI

/// « Œuvres | Auteur·ices » at the head of the palmarès: two words, the one ranked darker.
struct ActivityPodiumKindPicker: View {
    @Binding var selection: NetworkPopularityKind

    var body: some View {
        HStack(spacing: .sMedium) {
            ForEach(NetworkPopularityKind.allCases, id: \.self) { kind in
                let isSelected: Bool = kind == selection
                Button {
                    selection = kind
                } label: {
                    Text(kind.title)
                }
                .buttonStyle(.plain)
                .foregroundStyle(isSelected ? DesignSystem.Color.foregroundDefault : .foregroundSecondary)
                .accessibilityAddTraits(isSelected ? .isSelected : [])
                .accessibilityIdentifier(AccessibilityID.kind(kind))
            }
        }
    }
}

private extension ActivityPodiumKindPicker {
    enum AccessibilityID {
        static let works: String = "e2e.activity.podium.kind.works"
        static let authors: String = "e2e.activity.podium.kind.authors"

        static func kind(_ kind: NetworkPopularityKind) -> String {
            switch kind {
            case .works: works
            case .authors: authors
            }
        }
    }
}

#Preview {
    @Previewable @State var selection: NetworkPopularityKind = .works
    ActivityPodiumKindPicker(selection: $selection)
        .textStyle(.action200)
}
