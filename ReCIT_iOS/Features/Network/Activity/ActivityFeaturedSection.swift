//
//  ActivityFeaturedSection.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftUI

/// À la une: the work with the best score over the last 30 days, the days counted, its cover
/// centred, its title, then the friends who hold it and how many lists cite it. Opens the work.
struct ActivityFeaturedSection: View {
    let work: ActivityEntity
    let holders: [User]
    let interval: DateInterval

    @Binding var path: NavigationPath

    @Environment(\.calendar) private var calendar: Calendar

    var body: some View {
        Section {
            // A button rather than a `NavigationLink`, which would draw a chevron beside the cover.
            Button {
                path.append(work.destination)
            } label: {
                VStack(spacing: .small) {
                    VStack(spacing: .xxSmall) {
                        Text("activity.featured.caption")
                            .textStyle(.title50)
                            .foregroundStyle(.foregroundDefault)

                        Text(ActivityFeaturedPeriod.label(for: interval, calendar: calendar))
                            .textStyle(.footnote200)
                            .foregroundStyle(.foregroundSecondary)
                    }

                    ShelfCoverView(
                        imageUrl: work.imageUrl,
                        title: work.title,
                        size: Layout.coverSize
                    )
                    .padding(.vertical, .xSmall)

                    VStack(spacing: .xxSmall) {
                        Text(work.title)
                            .textStyle(.content400Bold)
                            .foregroundStyle(.foregroundDefault)

                        if let subtitle = work.subtitle {
                            Text(subtitle)
                                .textStyle(.content200)
                                .foregroundStyle(.foregroundSecondary)
                        }
                    }
                    .multilineTextAlignment(.center)

                    ActivityFeaturedHolders(
                        holders: holders,
                        copyCount: work.entry.copyCount,
                        listCount: work.entry.listCount
                    )
                }
                .frame(maxWidth: .infinity)
                .contentShape(.rect)
            }
            .buttonStyle(.plain)
            .accessibilityElement(children: .combine)
            .accessibilityIdentifier(AccessibilityID.work)
            .listRowBackground(Color.clear)
            .listRowSeparator(.hidden)
        }
    }
}

private extension ActivityFeaturedSection {
    enum Layout {
        static let coverSize: CGSize = .init(width: 176, height: 264)
    }

    enum AccessibilityID {
        static let work: String = "e2e.activity.featured"
    }
}

#Preview {
    @Previewable @State var path: NavigationPath = .init()
    List {
        ActivityFeaturedSection(
            work: .mock(
                entry: .init(
                    uri: "wd:lucioles",
                    holderIds: ["camille", "remi"],
                    copyCount: 2,
                    listCount: 1,
                    latest: .now
                ),
                subtitle: "13 fictions pour des futurs écologiques"
            ),
            holders: [.mock(id: "camille", username: "Camille"), .mock(id: "remi", username: "Rémi")],
            interval: NetworkPopularity.featuredInterval(endingAt: .now),
            path: $path
        )
    }
    .applyListBackground(.backgroundDefault)
}
