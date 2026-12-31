//
//  URLSession+UserAgent.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 22/12/2026.
//

import Foundation

nonisolated extension URLSession {
    /// The `User-Agent` of every request. The `Ex-libris/` prefix is what inventaire.io filters
    /// on: keep it the same on both platforms.
    static let userAgent: String = "Ex-libris/\(AppVersion.current.version) (iOS)"

    /// `data(for:)`, signed with the app's `User-Agent`.
    ///
    /// Set on the request rather than on a session: `URLSession.shared`, which carries the signed-in
    /// calls and their cookies, takes no configuration.
    func identifiedData(for request: URLRequest) async throws -> (Data, URLResponse) {
        var identified: URLRequest = request
        identified.setValue(Self.userAgent, forHTTPHeaderField: "User-Agent")

        return try await data(for: identified)
    }

    /// `data(from:)`, signed with the app's `User-Agent`.
    func identifiedData(from url: URL) async throws -> (Data, URLResponse) {
        try await identifiedData(for: .init(url: url))
    }
}
