//
//  NetworkActivityView.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftData
import SwiftUI

/// Réseau › Activité: what moves among my friends and my groups — the work that circulates now,
/// my friends' latest books, the palmarès, and the newest lists. Sections only, like the two
/// other segments, so it slots under the segmented control of `NetworkView`'s list, which reads
/// the store through `NetworkActivityModel` and hands its state in: nothing is fetched to draw it.
struct NetworkActivityView: View {
    let state: NetworkActivityModel.State

    @Binding var path: NavigationPath

    @Environment(SyncStatusStore.self) private var syncStatus: SyncStatusStore

    var body: some View {
        let isSyncing: Bool = syncStatus.shouldShowPlaceholder(.community)
        switch state {
        case let .ready(content) where isSyncing == false:
            ActivitySections(content: content, path: $path)
        case .noNetwork where isSyncing == false:
            PaintedEmptyStateSection(
                PaintedEmptyStateView(
                    .drawingRoom,
                    title: "empty_state.activity.title",
                    message: "empty_state.activity.message"
                )
                .primaryAction(
                    .init(
                        title: "empty_state.action.add_friends",
                        accessibilityIdentifier: AccessibilityID.addFriends
                    ) {
                        path.append(NavigationDestination.addFriends)
                    }
                )
                .secondaryAction(
                    .init(
                        title: "groups.find",
                        accessibilityIdentifier: AccessibilityID.findGroups
                    ) {
                        path.append(NavigationDestination.findGroups)
                    }
                )
            )
        default:
            // Not worked out yet, or my network still syncing.
            ActivityLoadingSection()
        }
    }
}

private extension NetworkActivityView {
    enum AccessibilityID {
        static let addFriends: String = "e2e.activity.empty.addFriends"
        static let findGroups: String = "e2e.activity.empty.findGroups"
    }
}

#Preview(traits: .modifier(ActivityPreviewStore())) {
    @Previewable @Environment(\.modelContext) var modelContext: ModelContext
    @Previewable @State var path: NavigationPath = .init()
    NavigationStack {
        List {
            NetworkActivityView(
                state: ActivityPreviewStore.state(in: modelContext),
                path: $path
            )
            .textCase(nil)
        }
        .applyListBackground(.backgroundDefault)
        .navigationTitle("nav.network")
    }
}

#Preview("Chargement", traits: .modifier(ActivityPreviewStore())) {
    @Previewable @State var path: NavigationPath = .init()
    NavigationStack {
        List {
            NetworkActivityView(state: .loading, path: $path)
                .textCase(nil)
        }
        .applyListBackground(.backgroundDefault)
        .navigationTitle("nav.network")
    }
}

#Preview("Sans réseau", traits: .modifier(ActivityPreviewStore())) {
    @Previewable @State var path: NavigationPath = .init()
    NavigationStack {
        List {
            NetworkActivityView(state: .noNetwork, path: $path)
                .textCase(nil)
        }
        .applyListBackground(.backgroundDefault)
        .navigationTitle("nav.network")
    }
}
