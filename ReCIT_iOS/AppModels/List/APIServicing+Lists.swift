//
//  APIServicing+Lists.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

extension APIServicing {
    /// The lists of these readers that the session may see, with their elements.
    /// - Parameters:
    ///   - creatorIDs: The readers asked about.
    ///   - offset: How many lists to skip, when an earlier answer did not hold them all.
    /// - Returns: The lists, or `nil` when inventaire.io answers nothing.
    /// - Throws: A `NetworkError` when inventaire.io cannot be asked.
    func lists(
        createdBy creatorIDs: Set<String>,
        offset: Int = 0
    ) async throws -> ListsDTO? {
        let users: String = creatorIDs.sorted().joined(separator: "|")
        let page: String = offset > 0 ? "&offset=\(offset)" : ""
        return try await fetchData(
            fromEndpoint: "/api/lists/by-creators?users=\(users)&with-elements=true\(page)",
            debug: true
        )
    }

    /// Creates a list for the signed-in reader.
    /// - Returns: The list as inventaire.io holds it.
    /// - Throws: A `NetworkError` when inventaire.io refuses it, or answers nothing.
    func createList(_ list: NewListDTO) async throws -> ListDTO {
        let response: NewListResponseDTO? = try await send(toEndpoint: "/api/lists", payload: list)
        guard let response else { throw NetworkError.badResponse }
        return response.list
    }

    /// Adds entities to a list. inventaire.io creates nothing for one the list already holds.
    /// - Returns: The elements created.
    /// - Throws: A `NetworkError` when inventaire.io refuses it, or answers nothing.
    func addToList(
        id: String,
        uris: [String]
    ) async throws -> [ListElementDTO] {
        let response: AddToListResponseDTO? = try await send(
            toEndpoint: "/api/lists/add-elements",
            method: "PUT",
            payload: AddToListDTO(id: id, uris: uris),
            debug: true
        )
        guard let response else { throw NetworkError.badResponse }
        return response.createdElements
    }
}
