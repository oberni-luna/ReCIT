//
//  ActivityRecentListsSection.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftUI

/// Listes récentes: the lists of my friends and my groups' members, the most recently created
/// first, on two columns. A card opens the list; « Tout voir » the Lists tab on « Dans mon
/// réseau ».
struct ActivityRecentListsSection: View {
    let entries: [NetworkListEntry]
    let showsSeeAll: Bool

    @Binding var path: NavigationPath

    @Environment(TabRouter.self) private var router: TabRouter

    var body: some View {
        Section {
            VStack(spacing: .large) {
                ForEach(Array(stride(from: 0, to: entries.count, by: Layout.columnCount)), id: \.self) { start in
                    HStack(alignment: .top, spacing: .medium) {
                        // Buttons rather than `NavigationLink`s, which would each draw a chevron in the grid.
                        ForEach(entries[start..<min(start + Layout.columnCount, entries.count)]) { entry in
                            Button {
                                path.append(NavigationDestination.entityList(id: entry.list._id))
                            } label: {
                                ActivityListCard(entry: entry)
                            }
                            .buttonStyle(.plain)
                            .accessibilityIdentifier(AccessibilityID.list)
                        }

                        if entries.count - start < Layout.columnCount {
                            Color.clear
                                .frame(maxWidth: .infinity)
                        }
                    }
                    .fixedSize(horizontal: false, vertical: true)
                }
            }
            .listRowInsets(.init())
            .listRowBackground(Color.clear)
            .listRowSeparator(.hidden)
        } header: {
            ActivitySectionHeader("activity.lists.title") {
                if showsSeeAll {
                    Button("inventory.search.see_all") {
                        router.openNetworkLists()
                    }
                    .buttonStyle(.plain)
                    .foregroundStyle(.foregroundTinted)
                    .accessibilityIdentifier(AccessibilityID.seeAll)
                }
            }
        }
    }
}

private extension ActivityRecentListsSection {
    enum Layout {
        static let columnCount: Int = 2
    }

    enum AccessibilityID {
        static let list: String = "e2e.activity.list"
        static let seeAll: String = "e2e.activity.lists.seeAll"
    }
}

#Preview {
    @Previewable @State var path: NavigationPath = .init()
    List {
        ActivityRecentListsSection(entries: [], showsSeeAll: true, path: $path)
    }
    .environment(TabRouter())
    .applyListBackground(.backgroundDefault)
}
