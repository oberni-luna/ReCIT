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

    private let clip: AppClipModel
    private let authModel: AuthModel
    private let writer: AppClipActionWriter
    private let appGroup: String

    init(
        clip: AppClipModel,
        authModel: AuthModel,
        writer: AppClipActionWriter,
        appGroup: String = AppClipHandoff.appGroup
    ) {
        self.clip = clip
        self.authModel = authModel
        self.writer = writer
        self.appGroup = appGroup
    }

    /// Does `action` with the book on screen, or asks for the account it needs. Does nothing while
    /// an action is under way.
    func perform(_ action: AppClipAction) async {
        guard let request = clip.request, progress.runningAction == nil else { return }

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

    /// - Parameter hasJustSignedIn: Whether the session is a new one. Refused all the same, it is
    ///   an ordinary failure rather than one more account to ask for.
    private func run(
        _ action: AppClipAction,
        for request: AppClipRequest,
        hasJustSignedIn: Bool
    ) async {
        guard case let .loaded(book) = clip.state else { return }
        // The sender as the card shows them now: nobody is asked without having been seen.
        let sender: AppClipSender? = clip.sender
        let wasFriendRequestWanted: Bool = clip.isFriendRequestWanted

        update(request) {
            $0.runningAction = action
            $0.failure = nil
        }
        defer { update(request) { $0.runningAction = nil } }

        do {
            let readerID: String = try await writer.readerID()
            switch action {
            case .addToInventory:
                try await addToInventory(book, readerID: readerID)
                update(request) { $0.isBookInInventory = true }
            }
            AppClipHandoff.markActed(on: request.link, inSuite: appGroup)
            // The switch stays live while the action runs: the last choice made on it wins.
            let isWanted: Bool = clip.request == request ? clip.isFriendRequestWanted : wasFriendRequestWanted
            await askAsFriend(isWanted ? sender : nil, readerID: readerID, for: request)
        } catch where SessionExpiry.isSessionGone(error) && hasJustSignedIn == false {
            authModel.forgetSession()
            update(request) { $0.accountRequest = .init(action: action, opensOnSignIn: true) }
        } catch {
            Self.logger.error("App Clip action failed: \(error, privacy: .public)")
            update(request) { $0.failure = .init(error) }
        }
    }

    private func addToInventory(
        _ book: AppClipBook,
        readerID: String
    ) async throws {
        if try await writer.holdsCopy(of: book.uri, readerID: readerID) { return }
        try await writer.addCopy(of: book.uri)
    }

    /// The friend request, once per opening, after whichever action succeeds first. A failure
    /// takes nothing back from the action, and shows nowhere.
    private func askAsFriend(
        _ sender: AppClipSender?,
        readerID: String,
        for request: AppClipRequest
    ) async {
        guard let sender, progressByRequest[request]?.friendRequest == nil else { return }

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
