//
//  ActivityListPile.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/12/2026.
//

import SwiftData
import SwiftUI

/// The head of a list's card in Listes récentes: its first covers piled and leaning as on the
/// étagères of « Ranger mes livres » (`SortPileView`). Read from the store; the works or
/// authors it lacks are asked of `EntityModel`, as the Lists tab's rows do.
struct ActivityListPile: View {
    let uris: [String]
    let type: EntityListType

    @State private var width: CGFloat = 0

    @Environment(EntityModel.self) private var entityModel: EntityModel
    @Environment(\.modelContext) private var modelContext: ModelContext

    @Query private var works: [Work]
    @Query private var authors: [Author]

    init(
        uris: [String],
        type: EntityListType
    ) {
        self.uris = uris
        self.type = type
        _works = Query(filter: #Predicate<Work> { uris.contains($0.uri) })
        _authors = Query(filter: #Predicate<Author> { uris.contains($0.uri) })
    }

    private var pile: SortPile {
        let named: [AutoSortBook] = switch type {
        case .author:
            authors.map { .init(id: $0.uri, title: $0.name, coverImageUrl: $0.image) }
        case .work, .publisher:
            works.map { .init(id: $0.uri, title: $0.title, coverImageUrl: $0.image) }
        }
        let booksByUri: [String: AutoSortBook] = .init(
            named.map { ($0.id, $0) },
            uniquingKeysWith: { first, _ in first }
        )
        return .init(books: uris.compactMap { booksByUri[$0] })
    }

    var body: some View {
        Color.clear
            .frame(maxWidth: .infinity)
            .frame(height: SortGridMetrics.artHeight)
            .onGeometryChange(for: CGFloat.self) { proxy in
                proxy.size.width
            } action: { newWidth in
                width = newWidth
            }
            .overlay {
                SortPileView(pile: pile, width: width, isDraggable: false)
            }
            .accessibilityHidden(true)
            .task(id: uris) {
                await fetchMissing()
            }
    }

    private func fetchMissing() async {
        switch type {
        case .author:
            _ = try? await entityModel.getOrFetchAuthors(modelContext: modelContext, uris: uris)
        case .work:
            _ = try? await entityModel.getOrFetchWorks(modelContext: modelContext, uris: uris)
        case .publisher:
            break
        }
    }
}

#Preview {
    ActivityListPile(uris: ["wd:Q1", "wd:Q2", "wd:Q3"], type: .work)
        .padding()
        .modelContainer(for: [Work.self, Author.self], inMemory: true)
        .environment(EntityModel(apiService: APIService(env: .production)))
}
