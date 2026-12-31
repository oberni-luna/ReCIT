//
//  UserModel+Username.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 16/11/2026.
//

import Foundation
import SwiftData

extension UserModel {
    /// The reader inventaire.io knows under `username`, in any case, put in the store like any
    /// other; `nil` when nobody goes by it.
    ///
    /// The id `by-usernames` gives goes through `by-ids`, the request that stores every other reader.
    /// - Parameters:
    ///   - username: A name as a link spells it, already checked against inventaire.io's rule.
    ///   - modelContext: The store the reader is written to.
    /// - Returns: The stored reader, or `nil` when nobody goes by `username`.
    /// - Throws: A `NetworkError` when inventaire.io cannot be asked.
    func getOrFetchUser(
        username: String,
        modelContext: ModelContext
    ) async throws -> User? {
        guard let match: UserDTO = try await apiService.user(named: username) else { return nil }
        return try await getOrFetchUsers(modelContext: modelContext, userIds: [match._id]).first
    }
}
