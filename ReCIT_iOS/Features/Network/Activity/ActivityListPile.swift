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
        let known: [String: (title: String, image: String?)] = switch type {
        case .author:
            .init(authors.map { ($0.uri, ($0.name, $0.image)) }, uniquingKeysWith: { first, _ in first })
        case .work, .publisher:
            .init(works.map { ($0.uri, ($0.title, $0.image)) }, uniquingKeysWith: { first, _ in first })
        }
        return .init(books: uris.map { uri in
            .init(id: uri, title: known[uri]?.title ?? "", coverImageUrl: known[uri]?.image)
        })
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
                if width > 0 {
                    SortPileView(pile: pile, width: width, isDraggable: false)
                }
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
