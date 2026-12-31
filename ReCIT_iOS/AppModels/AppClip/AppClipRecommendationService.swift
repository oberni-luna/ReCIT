//
//  AppClipRecommendationService.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// The reader's recommendations: a list of works on inventaire.io like any other, known by its
/// name. To be given the service that carries the session.
struct AppClipRecommendationService {
    /// The list's name in every language of the app, folded: the phone's may have changed since the
    /// list was created.
    private static let foldedNames: Set<String> = ["recommandations", "recommendations"]

    private let apiService: any APIServicing

    init(apiService: any APIServicing) {
        self.apiService = apiService
    }

    /// Adds the work to the recommendations of `readerID`, creating the list when there is none.
    /// Safe to do again: the list is looked for first, and a work it holds is not sent twice.
    /// - Throws: When the lists cannot all be read, or a write is refused.
    func add(
        _ workURI: String,
        readerID: String
    ) async throws {
        let list: ListDTO = if let known = try await recommendations(of: readerID) {
            known
        } else {
            try await createRecommendations()
        }
        if let elements = list.elements, elements.contains(where: { $0.uri == workURI }) { return }
        _ = try await apiService.addToList(id: list._id, uris: [workURI])
    }

    /// The recommendations, always the same ones when several lists bear the name.
    private func recommendations(of readerID: String) async throws -> ListDTO? {
        try await allLists(of: readerID)
            .filter { $0.type == EntityListType.work.rawValue && Self.foldedNames.contains(foldedName(of: $0)) }
            .min { (foldedName(of: $0), $0._id) < (foldedName(of: $1), $1._id) }
    }

    /// Creates an empty list, seen by whom the app's own form would let see it.
    private func createRecommendations() async throws -> ListDTO {
        try await apiService.createList(
            .init(
                id: nil,
                name: String(localized: "app_clip.recommendations.list_name"),
                description: "",
                visibility: ListVisibility.newList.attributes.map(\.rawValue),
                type: EntityListType.work.rawValue
            )
        )
    }

    /// Every list, whether or not inventaire.io answers them in one go.
    /// - Throws: Also when some are missing: the recommendations could be one of them.
    private func allLists(of readerID: String) async throws -> [ListDTO] {
        var lists: [ListDTO] = []
        var total: Int = 0
        repeat {
            let page: ListsDTO? = try await apiService.lists(createdBy: [readerID], offset: lists.count)
            guard let page else { throw NetworkError.badResponse }

            total = page.total
            let knownIDs: Set<String> = .init(lists.map(\._id))
            let added: [ListDTO] = page.lists.filter { knownIDs.contains($0._id) == false }
            guard added.isEmpty == false || lists.count >= total else { throw NetworkError.badResponse }
            lists += added
        } while lists.count < total
        return lists
    }

    private func foldedName(of list: ListDTO) -> String {
        list.name
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .folding(options: [.caseInsensitive, .diacriticInsensitive], locale: nil)
    }
}
