//
//  NetworkActivityModel.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/12/2026.
//

import Foundation
import OSLog
import SwiftData

/// Activité as Réseau draws it, kept up to date with the store while the tab is on screen.
///
/// `NetworkActivityBuilder` works it out off the main actor, then the main context reads back
/// the few models it names (`NetworkActivityContent`). A first sync saves once a second: the
/// saves of a burst are counted once, so it is worked out again at most once per `settleDelay`
/// plus a build, never once per save.
@Observable
@MainActor
final class NetworkActivityModel {
    enum State {
        /// Not worked out yet.
        case loading
        /// I have neither friends nor groups.
        case noNetwork
        case ready(NetworkActivityContent)
    }

    private static let logger: Logger = .init(subsystem: "asso.recits", category: "network")

    private(set) var state: State = .loading

    private let settleDelay: Duration

    init(settleDelay: Duration = .seconds(1)) {
        self.settleDelay = settleDelay
    }

    /// What Activité draws, or `nil` while it is not worked out or I have no network.
    var content: NetworkActivityContent? {
        guard case let .ready(content) = state else { return nil }
        return content
    }

    /// Works Activité out, then again after each burst of saves, until the calling task is
    /// cancelled — when Réseau leaves the screen.
    func follow(
        in modelContext: ModelContext,
        userModel: UserModel,
        groupModel: GroupModel
    ) async {
        let stream: (stream: AsyncStream<Void>, continuation: AsyncStream<Void>.Continuation) = AsyncStream.makeStream(
            of: Void.self,
            bufferingPolicy: .bufferingNewest(1)
        )
        let continuation: AsyncStream<Void>.Continuation = stream.continuation
        let observer: any NSObjectProtocol = NotificationCenter.default.addObserver(
            forName: ModelContext.didSave,
            object: nil,
            queue: nil
        ) { _ in
            continuation.yield()
        }
        defer { NotificationCenter.default.removeObserver(observer) }

        await refresh(in: modelContext, userModel: userModel, groupModel: groupModel)
        for await _ in stream.stream {
            try? await Task.sleep(for: settleDelay)
            guard Task.isCancelled == false else { return }
            await refresh(in: modelContext, userModel: userModel, groupModel: groupModel)
        }
    }

    private func refresh(
        in modelContext: ModelContext,
        userModel: UserModel,
        groupModel: GroupModel
    ) async {
        do {
            let groups: [ReaderGroup] = try groupModel.myGroups(from: modelContext.fetch(FetchDescriptor<StoredGroup>())).mine
            let digest: NetworkActivityDigest? = try await NetworkActivityBuilder.digest(
                in: modelContext.container,
                groups: groups,
                myUserId: userModel.myUser?._id,
                at: .now
            )
            guard let digest else {
                state = .noNetwork
                return
            }
            state = try .ready(.init(digest: digest, groups: groups, in: modelContext))
        } catch {
            Self.logger.error("Activité not worked out: \(error)")
        }
    }
}
