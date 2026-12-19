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
    let feed: NetworkActivityFeed

    @Binding var path: NavigationPath

    var body: some View {
        let now: Date = .now
        if let featured = feed.featured(at: now) {
            ActivityFeaturedSection(
                work: featured,
                holders: feed.holders(of: featured.entry),
                interval: NetworkPopularity.featuredInterval(endingAt: now),
                path: $path
            )
        }

        if feed.latestBooks.isEmpty == false {
            ActivityLatestBooksSection(
                items: Array(feed.latestBooks.prefix(NetworkActivityFeed.latestBooksLimit)),
                showsSeeAll: feed.latestBooks.count > NetworkActivityFeed.latestBooksLimit
            )
        }

        ActivityPodiumSection(
            works: feed.podium(.works),
            authors: feed.podium(.authors),
            path: $path
        )

        if feed.recentLists.isEmpty == false {
            ActivityRecentListsSection(
                entries: Array(feed.recentLists.prefix(NetworkActivityFeed.recentListsLimit)),
                showsSeeAll: feed.recentLists.count > NetworkActivityFeed.recentListsLimit,
                path: $path
            )
        }
    }
}

#Preview(traits: .modifier(ActivityPreviewStore())) {
    @Previewable @Query(sort: \InventoryItem.created, order: .reverse) var items: [InventoryItem]
    @Previewable @Query var users: [User]
    @Previewable @Query var lists: [EntityList]
    @Previewable @Query var works: [Work]
    @Previewable @State var path: NavigationPath = .init()
    NavigationStack {
        List {
            ActivitySections(
                feed: .init(
                    friends: users.filter { $0.relation == .friend },
                    groups: [],
                    items: items,
                    lists: lists,
                    works: works,
                    myUserId: ActivityPreviewStore.myUserId
                ),
                path: $path
            )
            .textCase(nil)
        }
        .applyListBackground(.backgroundDefault)
    }
}
