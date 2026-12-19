//
//  ActivityPodiumSection.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftUI

/// The palmarès: the works, or the authors, with the best score of all time, as spines standing
/// on a plank, the taller the better. A spine selects itself, and opens once selected; the row
/// under the plank names the one selected and opens it. Absent under three ranked works.
struct ActivityPodiumSection: View {
    let works: [ActivityEntity]
    let authors: [ActivityEntity]

    @Binding var path: NavigationPath

    @State private var kind: NetworkPopularityKind = .works
    @State private var selectedRank: Int = 1

    private var entities: [ActivityEntity] {
        switch kind {
        case .works: works
        case .authors: authors
        }
    }

    var body: some View {
        if works.isEmpty == false {
            Section {
                ActivityPodiumShelf(
                    entities: entities,
                    onOpen: { path.append($0.destination) },
                    selectedRank: $selectedRank
                )
                .listRowBackground(Color.clear)
                .listRowSeparator(.hidden)

                if let selected = entities.first(where: { $0.rank == selectedRank }) ?? entities.first {
                    NavigationLink(value: selected.destination) {
                        ActivityPodiumSelectionRow(entity: selected)
                    }
                    .accessibilityIdentifier(AccessibilityID.selection)
                    .listRowBackground(Color.clear)
                    .listRowSeparator(.hidden)
                }
            } header: {
                ActivitySectionHeader("activity.podium.title") {
                    if authors.isEmpty == false {
                        ActivityPodiumKindPicker(selection: $kind)
                    }
                }
            }
            .onChange(of: kind) {
                selectedRank = 1
            }
            .onChange(of: entities.count) { _, count in
                selectedRank = min(selectedRank, max(count, 1))
            }
            .onChange(of: authors.isEmpty) { _, isEmpty in
                if isEmpty { kind = .works }
            }
        }
    }
}

private extension ActivityPodiumSection {
    enum AccessibilityID {
        static let selection: String = "e2e.activity.podium.selection"
    }
}

#Preview {
    @Previewable @State var path: NavigationPath = .init()
    List {
        ActivityPodiumSection(
            works: ActivityEntity.podiumPreview(.works),
            authors: ActivityEntity.podiumPreview(.authors),
            path: $path
        )
    }
    .applyListBackground(.backgroundDefault)
}
