//
//  ActivitySections.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftData
import SwiftUI

/// Activité once I have a network, section by section; each one empty is left out.
struct ActivitySections: View {
    let content: NetworkActivityContent

    @Binding var path: NavigationPath

    var body: some View {
        if let featured = content.featured {
            ActivityFeaturedSection(
                work: featured,
                holders: content.featuredHolders,
                interval: content.featuredInterval,
                path: $path
            )
        }

        if content.latestBooks.isEmpty == false {
            ActivityLatestBooksSection(
                items: content.latestBooks,
                showsSeeAll: content.hasMoreLatestBooks
            )
        }

        ActivityPodiumSection(
            works: content.podiumWorks,
            authors: content.podiumAuthors,
            path: $path
        )

        if content.recentLists.isEmpty == false {
            ActivityRecentListsSection(
                entries: content.recentLists,
                showsSeeAll: content.hasMoreRecentLists,
                path: $path
            )
        }
    }
}

#Preview(traits: .modifier(ActivityPreviewStore())) {
    @Previewable @Environment(\.modelContext) var modelContext: ModelContext
    @Previewable @State var path: NavigationPath = .init()
    NavigationStack {
        List {
            if case let .ready(content) = ActivityPreviewStore.state(in: modelContext) {
                ActivitySections(content: content, path: $path)
                    .textCase(nil)
            }
        }
        .applyListBackground(.backgroundDefault)
    }
}
