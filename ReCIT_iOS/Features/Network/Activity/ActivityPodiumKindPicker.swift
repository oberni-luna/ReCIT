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
                .accessibilityIdentifier(AccessibilityID.kind)
            }
        }
    }
}

private extension ActivityPodiumKindPicker {
    enum AccessibilityID {
        static let kind: String = "e2e.activity.podium.kind"
    }
}

#Preview {
    @Previewable @State var selection: NetworkPopularityKind = .works
    ActivityPodiumKindPicker(selection: $selection)
        .textStyle(.action200)
}
