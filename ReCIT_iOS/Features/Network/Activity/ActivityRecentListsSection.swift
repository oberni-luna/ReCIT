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
                ForEach(rows, id: \.first?.id) { row in
                    HStack(alignment: .top, spacing: .medium) {
                        // Buttons rather than `NavigationLink`s, which would each draw a chevron in the grid.
                        ForEach(row) { entry in
                            Button {
                                path.append(NavigationDestination.entityList(id: entry.list._id))
                            } label: {
                                ActivityListCard(entry: entry)
                            }
                            .buttonStyle(.plain)
                            .accessibilityIdentifier(AccessibilityID.list)
                        }

                        ForEach(row.count..<Layout.columnCount, id: \.self) { _ in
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

    /// The entries in rows of `Layout.columnCount`, in their order, read left to right.
    private var rows: [[NetworkListEntry]] {
        stride(from: 0, to: entries.count, by: Layout.columnCount).map { start in
            Array(entries[start..<min(start + Layout.columnCount, entries.count)])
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
