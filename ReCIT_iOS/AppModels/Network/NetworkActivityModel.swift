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
///
/// Each digest worked out is kept by `NetworkActivityDigestCache`: the next launch draws it
/// before the first build ends, so the loading screen only shows on a reader's first launch.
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
    private let cache: NetworkActivityDigestCache
    /// What the cache holds, so that a build that changed nothing is not written again.
    @ObservationIgnored private var cachedDigest: NetworkActivityDigest?

    init(
        settleDelay: Duration = .seconds(1),
        cache: NetworkActivityDigestCache = .init()
    ) {
        self.settleDelay = settleDelay
        self.cache = cache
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

        await restoreCachedDigest(in: modelContext, userModel: userModel, groupModel: groupModel)
        await refresh(in: modelContext, userModel: userModel, groupModel: groupModel)
        for await _ in stream.stream {
            try? await Task.sleep(for: settleDelay)
            guard Task.isCancelled == false else { return }
            await refresh(in: modelContext, userModel: userModel, groupModel: groupModel)
        }
    }

    /// Draws the digest the last launch kept, while nothing is drawn yet.
    private func restoreCachedDigest(
        in modelContext: ModelContext,
        userModel: UserModel,
        groupModel: GroupModel
    ) async {
        guard case .loading = state, let myUserId = userModel.myUser?._id else { return }
        guard let digest = await cache.digest(for: myUserId) else { return }
        // A build may have ended while the file was read.
        guard case .loading = state else { return }
        do {
            let groups: [ReaderGroup] = try myGroups(in: modelContext, groupModel: groupModel)
            state = try .ready(.init(digest: digest, groups: groups, in: modelContext))
            cachedDigest = digest
        } catch {
            Self.logger.error("Activité not read back from its cache: \(error)")
        }
    }

    private func refresh(
        in modelContext: ModelContext,
        userModel: UserModel,
        groupModel: GroupModel
    ) async {
        do {
            let myUserId: String? = userModel.myUser?._id
            let groups: [ReaderGroup] = try myGroups(in: modelContext, groupModel: groupModel)
            let digest: NetworkActivityDigest? = try await NetworkActivityBuilder.digest(
                in: modelContext.container,
                groups: groups,
                myUserId: myUserId,
                at: .now
            )
            guard let digest else {
                state = .noNetwork
                cachedDigest = nil
                await cache.clear()
                return
            }
            state = try .ready(.init(digest: digest, groups: groups, in: modelContext))
            if let myUserId, digest != cachedDigest {
                cachedDigest = digest
                await cache.save(digest, for: myUserId)
            }
        } catch {
            Self.logger.error("Activité not worked out: \(error)")
        }
    }

    private func myGroups(
        in modelContext: ModelContext,
        groupModel: GroupModel
    ) throws -> [ReaderGroup] {
        try groupModel.myGroups(from: modelContext.fetch(FetchDescriptor<StoredGroup>())).mine
    }
}
