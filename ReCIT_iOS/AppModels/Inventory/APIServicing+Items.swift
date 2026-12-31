//
//  APIServicing+Items.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 31/12/2026.
//

import Foundation

extension APIServicing {
    /// Whether a reader already has a copy of an edition.
    /// - Parameters:
    ///   - editionURI: The edition's canonical uri, the one copies are filed under, never `isbn:`.
    ///   - userID: The reader asked about.
    /// - Throws: When it cannot be known: the book must then not be added.
    func holdsCopy(
        of editionURI: String,
        userID: String
    ) async throws -> Bool {
        let copies: ItemsTotalDTO? = try await fetchData(
            fromEndpoint: "/api/items/by-user-and-entities?user=\(userID)&uris=\(editionURI)&limit=1"
        )
        guard let copies else { throw NetworkError.badResponse }
        return copies.total > 0
    }
}
