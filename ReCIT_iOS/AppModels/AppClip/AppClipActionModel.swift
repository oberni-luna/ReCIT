//
//  AppClipActionModel.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import OSLog

/// What the reader does with the book on screen: an account first when there is none, then the
/// action, then the friend request its switch promised.
///
/// Progress is kept per opening of a link: another link starts afresh, and an answer that comes
/// late is filed under the opening it was for.
@MainActor
@Observable
final class AppClipActionModel {
    private static let logger: Logger = .init(subsystem: "asso.recits", category: "appClip")

    /// Where the actions on the book on screen have got.
    var progress: AppClipProgress {
        clip.request.flatMap { progressByRequest[$0] } ?? .init()
    }

    private var progressByRequest: [AppClipRequest: AppClipProgress] = [:]
    /// The last action started, whichever opening it was for.
    private var lastRun: Task<Void, Never>?

    private let clip: AppClipModel
    private let authModel: AuthModel
    private let writer: AppClipActionWriter
    private let recommendationService: AppClipRecommendationService
    private let appGroup: String

    init(
        clip: AppClipModel,
        authModel: AuthModel,
        writer: AppClipActionWriter,
        recommendationService: AppClipRecommendationService,
        appGroup: String = AppClipHandoff.appGroup
    ) {
        self.clip = clip
        self.authModel = authModel
        self.writer = writer
        self.recommendationService = recommendationService
        self.appGroup = appGroup
    }

    /// Does `action` with the book on screen, or asks for the account it needs. Does nothing while
    /// one is under way on this opening, nor once that one is done or when the book has no use for it.
    func perform(_ action: AppClipAction) async {
        guard
            let request = clip.request,
            let book = clip.book,
            progress.isOpen(to: action, for: book)
        else {
            return
        }

        if authModel.isAuthenticated {
            await run(action, for: request, hasJustSignedIn: false)
        } else {
            update(request) { $0.accountRequest = .init(action: action, opensOnSignIn: false) }
        }
    }

    /// Runs the action that waited for an account, now that there is one.
    func resume() async {
        guard let request = clip.request, let action = progress.accountRequest?.action else { return }

        update(request) { $0.accountRequest = nil }
        await run(action, for: request, hasJustSignedIn: true)
    }

    /// The account screen was closed: the action that waited for it is given up.
    func dismissAccountRequest() {
        guard let request = clip.request else { return }
        update(request) { $0.accountRequest = nil }
    }

    /// The confirmation has been up long enough.
    func dismissConfirmation() {
        guard let request = clip.request else { return }
        update(request) { $0.confirmation = nil }
    }

    /// Runs `action` once the one under way is over, even one another opening started: each looks
    /// on inventaire.io for what is already there, and must see what the one before wrote.
    /// - Parameter hasJustSignedIn: Whether the session is a new one. Refused all the same, it is
    ///   an ordinary failure rather than one more account to ask for.
    private func run(
        _ action: AppClipAction,
        for request: AppClipRequest,
        hasJustSignedIn: Bool
    ) async {
        guard let book = clip.book else { return }
        // The sender as the card shows them now: nobody is asked without having been seen, nor by
        // a second action.
        let sender: AppClipSender? = progress.offersFriendRequest ? clip.sender : nil
        let wasFriendRequestWanted: Bool = clip.isFriendRequestWanted

        update(request) {
            $0.runningAction = action
            $0.confirmation = nil
            $0.failure = nil
        }
        let previousRun: Task<Void, Never>? = lastRun
        let run: Task<Void, Never> = .init {
            await previousRun?.value
            await carryOut(
                action,
                with: book,
                for: request,
                hasJustSignedIn: hasJustSignedIn
            ) {
                // The switch stays live while the action waits and runs: the last choice made on it
                // wins. Under another link it is another sender's.
                let isWanted: Bool = clip.request == request ? clip.isFriendRequestWanted : wasFriendRequestWanted
                return isWanted ? sender : nil
            }
        }
        lastRun = run
        await run.value
    }

    /// - Parameter friendToAsk: Whom the friend request goes to, read once the action went through.
    private func carryOut(
        _ action: AppClipAction,
        with book: AppClipBook,
        for request: AppClipRequest,
        hasJustSignedIn: Bool,
        friendToAsk: () -> AppClipSender?
    ) async {
        defer { update(request) { $0.runningAction = nil } }

        do {
            let readerID: String = try await writer.readerID()
            try await write(action, book: book, readerID: readerID)
            AppClipHandoff.markActed(on: request.link, inSuite: appGroup)
            await askAsFriend(friendToAsk(), readerID: readerID, for: request)
            update(request) { $0.finish(.init(action: action, bookTitle: book.displayTitle)) }
        } catch where SessionExpiry.isSessionGone(error) && hasJustSignedIn == false {
            askToSignIn(for: action, on: request)
        } catch {
            Self.logger.error("App Clip action failed: \(error, privacy: .public)")
            update(request) { $0.failure = .init(error) }
        }
    }

    /// The session is over: it is forgotten, and `action` waits for another one.
    private func askToSignIn(
        for action: AppClipAction,
        on request: AppClipRequest
    ) {
        authModel.forgetSession()
        update(request) { $0.accountRequest = .init(action: action, opensOnSignIn: true) }
    }

    private func write(
        _ action: AppClipAction,
        book: AppClipBook,
        readerID: String
    ) async throws {
        switch action {
        case .addToRecommendations:
            guard let workURI = book.listableWorkURI else { throw NetworkError.badResponse }
            try await recommendationService.add(workURI, readerID: readerID)
        case .addToInventory:
            try await addToInventory(book, readerID: readerID)
        }
    }

    private func addToInventory(
        _ book: AppClipBook,
        readerID: String
    ) async throws {
        if try await writer.holdsCopy(of: book.uri, readerID: readerID) { return }
        try await writer.addCopy(of: book.uri)
    }

    /// The friend request, once the action is done. A failure takes nothing back from the action,
    /// and shows nowhere.
    private func askAsFriend(
        _ sender: AppClipSender?,
        readerID: String,
        for request: AppClipRequest
    ) async {
        guard let sender else { return }

        do {
            let outcome: AppClipFriendRequestOutcome = try await writer.askAsFriend(sender, readerID: readerID)
            update(request) { $0.friendRequest = outcome }
        } catch {
            Self.logger.error("App Clip friend request failed: \(error, privacy: .public)")
        }
    }

    private func update(
        _ request: AppClipRequest,
        _ change: (inout AppClipProgress) -> Void
    ) {
        change(&progressByRequest[request, default: .init()])
    }
}
