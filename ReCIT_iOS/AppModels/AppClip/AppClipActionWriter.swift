//
//  AppClipActionWriter.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// What the App Clip writes on inventaire.io for the reader who has just signed in, and what it
/// reads first so as not to write twice. To be given the service that carries the session.
struct AppClipActionWriter {
    private let apiService: any APIServicing

    init(apiService: any APIServicing) {
        self.apiService = apiService
    }

    /// Who the session belongs to.
    func readerID() async throws -> String {
        guard let reader: UserDTO = try await apiService.fetchData(fromEndpoint: "/api/user") else {
            throw NetworkError.badResponse
        }
        return reader._id
    }

    /// Whether `readerID` already has a copy of the edition.
    /// - Throws: When it cannot be known: the book must then not be added.
    func holdsCopy(
        of editionURI: String,
        readerID: String
    ) async throws -> Bool {
        let copies: ItemsTotalDTO? = try await apiService.fetchData(
            fromEndpoint: "/api/items/by-user-and-entities?user=\(readerID)&uris=\(editionURI)&limit=1"
        )
        guard let copies else { throw NetworkError.badResponse }
        return copies.total > 0
    }

    /// Adds a copy of the edition to my inventory, with the app's own settings.
    func addCopy(of editionURI: String) async throws {
        let _: PostItemResponseDTO? = try await apiService.send(
            toEndpoint: "/api/items",
            payload: NewItemDTO(entity: editionURI)
        )
    }

    /// Makes the sender and me friends, as far as one side can: accepts their request when there
    /// is one, else sends mine unless it would say nothing new.
    func askAsFriend(
        _ sender: AppClipSender,
        readerID: String
    ) async throws -> AppClipFriendRequestOutcome {
        guard sender.id != readerID else { return .unneeded }
        guard let relations = try await apiService.relations() else { throw NetworkError.badResponse }

        let relation: UserRelation = UserRelation.byUserID(from: relations)[sender.id] ?? .none
        switch relation {
        case .none:
            try await apiService.postRelation(action: "request", userId: sender.id)
            return .sent
        case .requestReceived:
            try await apiService.postRelation(action: "accept", userId: sender.id)
            return .accepted
        case .requestSent:
            return .alreadySent
        case .friend:
            return .unneeded
        }
    }
}
