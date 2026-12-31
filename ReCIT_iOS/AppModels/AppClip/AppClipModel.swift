//
//  AppClipModel.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// The App Clip's one screen: the link it was opened by, the book that link names, and who sent it.
///
/// The book shows as soon as it is read. Its summary, its authors and the sender come after, each
/// on its own, and one that does not come is only missing.
@MainActor
@Observable
final class AppClipModel {
    private(set) var state: AppClipState = .loading
    private(set) var summary: String?
    private(set) var authors: [AppClipAuthor] = []
    private(set) var sender: AppClipSender?
    /// Where « Voir sur inventaire.io » goes: the page the link names, else the home page.
    private(set) var webURL: URL? = AppClipModel.homeURL
    /// The attempt `load()` answers, `nil` while there is nothing to read.
    private(set) var request: AppClipRequest?
    /// Whether the sender's friend request leaves with the first action. Nothing leaves before.
    var isFriendRequestWanted: Bool = true

    /// The book on screen, once it is there.
    var book: AppClipBook? {
        if case let .loaded(book) = state { book } else { nil }
    }

    /// How many times a link was read since the App Clip opened: no two requests are the same one.
    private var attemptCount: Int = 0

    private let reader: AppClipBookReader

    init(reader: AppClipBookReader) {
        self.reader = reader
    }

    /// Opens a link the system hands the App Clip, in place of the one on screen. The link already
    /// open stays as it is, unless it had failed.
    /// - Parameters:
    ///   - url: The URL the App Clip was invoked with.
    ///   - isDone: Whether the link already open has served: it then opens afresh too.
    func open(
        _ url: URL,
        isDone: Bool = false
    ) {
        guard let link = DeepLink(url: url) else {
            show(.failed(.unsupportedLink), webURL: DeepLink.inventaireURL(for: url))
            return
        }
        if link == request?.link, isDone == false, state == .loading || isLoaded { return }

        isFriendRequestWanted = true
        read(link)
    }

    /// Opens the last link the App Clip was opened by, else the welcome; does nothing once a link
    /// has come.
    /// - Parameter lastLink: The link kept from an earlier opening, if any.
    func openWithoutLink(lastLink: URL?) {
        guard request == nil, state == .loading else { return }

        if let lastLink {
            open(lastLink)
        } else {
            show(.welcome, webURL: nil)
        }
    }

    /// Reads the same link again.
    func retry() {
        guard let link = request?.link else { return }
        read(link)
    }

    /// Reads what `request` asks for. An answer that comes once another link has replaced it is
    /// dropped.
    func load() async {
        guard let request, case let .entity(uri, username, _) = request.link else { return }

        async let senderRead: Void = loadSender(username, for: request)
        await loadBook(uri, for: request)
        await senderRead
    }

    private func loadBook(
        _ uri: String,
        for request: AppClipRequest
    ) async {
        do {
            let book: AppClipBook = try await reader.book(forLinkedURI: uri)
            guard isCurrent(request) else { return }
            state = .loaded(book)

            async let summaryRead: Void = loadSummary(of: book, for: request)
            async let authorsRead: Void = loadAuthors(of: book, for: request)
            _ = await (summaryRead, authorsRead)
        } catch {
            guard isCurrent(request) else { return }
            state = .failed(error)
        }
    }

    private func loadSummary(
        of book: AppClipBook,
        for request: AppClipRequest
    ) async {
        let read: String? = await reader.summary(of: book)
        guard isCurrent(request) else { return }
        summary = read
    }

    private func loadAuthors(
        of book: AppClipBook,
        for request: AppClipRequest
    ) async {
        let read: [AppClipAuthor] = await reader.authors(of: book)
        guard isCurrent(request) else { return }
        authors = read
    }

    private func loadSender(
        _ username: String?,
        for request: AppClipRequest
    ) async {
        guard let username else { return }
        let read: AppClipSender? = await reader.sender(username: username)
        guard isCurrent(request) else { return }
        sender = read
    }

    private func read(_ link: DeepLink) {
        guard case .entity = link else {
            show(.failed(.unsupportedLink), webURL: link.webURL)
            return
        }
        show(.loading, webURL: link.webURL)
        attemptCount += 1
        request = .init(link: link, attempt: attemptCount)
    }

    /// Puts `state` on screen with nothing left of what was there before.
    private func show(
        _ state: AppClipState,
        webURL: URL?
    ) {
        self.state = state
        self.webURL = webURL ?? Self.homeURL
        request = nil
        summary = nil
        authors = []
        sender = nil
    }

    /// Cancelled, `load()` has nothing to say either: what it holds is a request cut short.
    private func isCurrent(_ request: AppClipRequest) -> Bool {
        request == self.request && Task.isCancelled == false
    }
}

private extension AppClipModel {
    static var homeURL: URL? {
        URL(string: Env.production.apiBaseUrl)
    }

    var isLoaded: Bool {
        book != nil
    }
}
