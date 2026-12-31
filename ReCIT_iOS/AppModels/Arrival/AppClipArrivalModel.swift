//
//  AppClipArrivalModel.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import Observation

/// The book left by the App Clip the app was installed from, from launch until its screen has been
/// asked for. It opens as any link does, by waiting in `TabRouter`: this only says how long it
/// waits, what the arrival screen shows meanwhile, and when the App Group is emptied.
@Observable @MainActor
final class AppClipArrivalModel {
    private(set) var phase: AppClipArrivalPhase
    /// The book's cover, once it can be drawn at once: until then, and without one, the screen
    /// leaves no room for it.
    private(set) var coverURL: URL?
    /// Whether this launch found a book to open. The first-launch accueil then waits for the next
    /// launch rather than cover it.
    let hasArrivedWithLink: Bool

    /// The link still in the App Group.
    private(set) var link: DeepLink?

    private let suite: String
    private let reader: AppClipBookReader
    private let loadImage: (URL) async throws -> Void
    private let sleep: (Duration) async throws -> Void

    /// Reads what the App Clip left, and clears it when it is no Ex-libris link.
    /// - Parameters:
    ///   - apiService: The cookieless service: the cover is public (ADR 0008).
    ///   - suite: The App Group's defaults.
    ///   - loadImage: Puts an image in the cache the views read.
    ///   - sleep: Waits out a phase's limit.
    init(
        apiService: any APIServicing,
        suite: String = AppClipHandoff.appGroup,
        loadImage: @escaping (URL) async throws -> Void = { _ = try await ImageLoader.shared.load(url: $0, targetSize: nil) },
        sleep: @escaping (Duration) async throws -> Void = { try await Task.sleep(for: $0) }
    ) {
        let link: DeepLink? = AppClipHandoff.load(fromSuite: suite).flatMap { .init(url: $0.link) }
        if link == nil {
            AppClipHandoff.clear(inSuite: suite)
        }
        self.link = link
        self.suite = suite
        self.loadImage = loadImage
        self.sleep = sleep
        reader = .init(apiService: apiService)
        hasArrivedWithLink = link != nil
        phase = link == nil ? .over : .waiting
    }

    /// Nothing is left to wait for: this session's inventory sync has ended, landed or not.
    /// - Parameter isMyUserKnown: Whether my user has been read, without which no link opens.
    func stopWaiting(isMyUserKnown: Bool) {
        guard phase == .waiting else { return }
        phase = phase.next(isMyUserKnown: isMyUserKnown)
    }

    /// Ends the current phase once its limit has passed, unless something else ended it before.
    /// - Parameter isMyUserKnown: Asked when the limit passes.
    func enforceLimit(isMyUserKnown: () -> Bool) async {
        let limited: AppClipArrivalPhase = phase
        guard let limit = limited.limit else { return }
        do {
            try await sleep(limit)
        } catch {
            return
        }
        guard phase == limited else { return }
        phase = limited.next(isMyUserKnown: isMyUserKnown())
    }

    /// A link the system has just handed the app: it takes the place of the App Clip's, unless it
    /// is the same.
    func receive(_ received: DeepLink) {
        guard received != link else { return }
        forgetLink()
    }

    /// `opened` has been asked for, in the app or on inventaire.io.
    func didOpen(_ opened: DeepLink) {
        guard opened == link else { return }
        forgetLink()
    }

    /// Reads the book's cover. Nothing waits for it.
    func loadCover() async {
        guard
            coverURL == nil,
            case let .entity(uri, _, _) = link,
            let address = try? await reader.book(forLinkedURI: uri).coverURL,
            let url = URL(string: address),
            (try? await loadImage(url)) != nil
        else {
            return
        }
        coverURL = url
    }

    private func forgetLink() {
        guard link != nil else { return }
        link = nil
        phase = .over
        AppClipHandoff.clear(inSuite: suite)
    }
}
