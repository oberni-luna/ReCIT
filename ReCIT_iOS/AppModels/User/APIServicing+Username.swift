//
//  APIServicing+Username.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

extension APIServicing {
    /// The reader inventaire.io knows under `username`, in any case; `nil` when nobody goes by it.
    ///
    /// `by-usernames` answers under the lower-cased name, so its key is matched without regard to
    /// case.
    /// - Parameter username: A name as a link spells it, already checked against inventaire.io's
    ///   rule.
    /// - Returns: The reader, or `nil`.
    /// - Throws: A `NetworkError` when inventaire.io cannot be asked.
    func user(named username: String) async throws -> UserDTO? {
        let answer: UsersDTO? = try await fetchData(
            fromEndpoint: "/api/users/by-usernames?usernames=\(username)"
        )
        return answer?.users.first { $0.key.lowercased() == username.lowercased() }?.value
    }
}
