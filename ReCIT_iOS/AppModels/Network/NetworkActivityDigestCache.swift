//
//  NetworkActivityDigestCache.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 21/12/2026.
//

import Foundation
import OSLog

/// The last Activité worked out, kept on disk for the reader it was worked out for.
///
/// `NetworkActivityBuilder` takes seconds on a reader with twenty friends, and Réseau opens on
/// Activité: without it, every launch showed the loading screen first. A launch now draws the
/// digest of the last one at once, then the builder replaces it. Only ids and names are kept —
/// `NetworkActivityContent` still reads the models from the store, so a copy or a list gone
/// since simply does not show.
///
/// In the caches directory, which the system may empty: a missing file only means one more
/// loading screen. Emptied when the session ends (`RootView.forgetSignedOutUser()`).
nonisolated struct NetworkActivityDigestCache: Sendable {
    /// What the file holds: the digest, and whose it is.
    private struct Stored: Codable {
        let userId: String
        let digest: NetworkActivityDigest
    }

    private static let logger: Logger = .init(subsystem: "asso.recits", category: "network")

    private let fileURL: URL

    /// - Parameter fileURL: Where the digest is kept; tests pass a temporary file.
    init(fileURL: URL = URL.cachesDirectory.appending(path: "network-activity-digest.json")) {
        self.fileURL = fileURL
    }

    /// The last digest worked out for `userId`, or `nil` when there is none, it was another
    /// reader's, or it no longer decodes.
    @concurrent
    func digest(for userId: String) async -> NetworkActivityDigest? {
        guard let data = try? Data(contentsOf: fileURL) else { return nil }
        do {
            let stored: Stored = try JSONDecoder().decode(Stored.self, from: data)
            return stored.userId == userId ? stored.digest : nil
        } catch {
            Self.logger.error("Activité cache not read: \(error)")
            return nil
        }
    }

    /// Keeps `digest` as `userId`'s, replacing whatever was kept.
    @concurrent
    func save(
        _ digest: NetworkActivityDigest,
        for userId: String
    ) async {
        do {
            let data: Data = try JSONEncoder().encode(Stored(userId: userId, digest: digest))
            try data.write(
                to: fileURL,
                options: [.atomic, .completeFileProtectionUntilFirstUserAuthentication]
            )
        } catch {
            Self.logger.error("Activité cache not written: \(error)")
        }
    }

    /// Forgets the digest kept, if any.
    @concurrent
    func clear() async {
        try? FileManager.default.removeItem(at: fileURL)
    }
}
