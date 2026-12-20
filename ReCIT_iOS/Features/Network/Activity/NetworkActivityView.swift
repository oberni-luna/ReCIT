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
            ActivityInvitationSection {
                path.append(NavigationDestination.addFriends)
            }
        default:
            // Not worked out yet, or my network still syncing.
            Section {
                SyncingInlineRow()
            }
        }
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
