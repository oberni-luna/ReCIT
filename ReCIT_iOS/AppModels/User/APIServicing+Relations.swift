//
//  APIServicing+Relations.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

extension APIServicing {
    /// Where the signed-in reader stands with everybody else.
    /// - Returns: The four lists of `GET /api/relations`, or `nil` when it answers nothing.
    /// - Throws: A `NetworkError` when inventaire.io cannot be asked.
    func relations() async throws -> UserNetworkDTO? {
        try await fetchData(fromEndpoint: "/api/relations")
    }

    /// The shape of every relation write: one POST carrying the reader's id.
    /// - Parameters:
    ///   - action: The last part of the endpoint: `request`, `accept`…
    ///   - userId: The reader the action is about.
    /// - Throws: A `NetworkError` when inventaire.io refuses it.
    func postRelation(
        action: String,
        userId: String
    ) async throws {
        let _: OkStatusDTO? = try await send(
            toEndpoint: "/api/relations/\(action)",
            payload: RelationActionPayload(user: userId)
        )
    }
}
