//
//  ActivityFeaturedSection.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftUI

/// À la une: the work with the best score over the last 30 days, its cover centred, its title,
/// then the friends who hold it and how many lists cite it. Opens the work.
struct ActivityFeaturedSection: View {
    let work: ActivityEntity
    let holders: [User]

    @Binding var path: NavigationPath

    var body: some View {
        Section {
            // A button rather than a `NavigationLink`, which would draw a chevron beside the cover.
            Button {
                path.append(work.destination)
            } label: {
                VStack(spacing: .small) {
                    Text("activity.featured.caption")
                        .textStyle(.title50)
                        .foregroundStyle(.foregroundDefault)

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
        .preference(key: ActivityBackdropKey.self, value: work.imageUrl)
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
            work: .init(
                kind: .works,
                entry: .init(
                    uri: "wd:lucioles",
                    holderIds: ["camille", "remi"],
                    copyCount: 2,
                    listCount: 1,
                    latest: .now
                ),
                rank: 1,
                title: "Lucioles",
                subtitle: "13 fictions pour des futurs écologiques",
                imageUrl: nil,
                edition: nil
            ),
            holders: [.mock(id: "camille", username: "Camille"), .mock(id: "remi", username: "Rémi")],
            path: $path
        )
    }
    .applyListBackground(.backgroundDefault)
}
