//
//  OptimisticMutating.swift
//  ReCIT_iOS
//
//  Standard optimistic-write runner for App → Server mutations.
//
//  Flow: mutate SwiftData locally and save immediately (the UI, being bound to
//  SwiftData, reacts at once), then run the web-service call in a background task
//  owned by the (app-scoped) model so it survives view/sheet dismissal. On
//  success an optional `reconcile` aligns the local store with server truth; on
//  failure the local change is reverted and the error is surfaced through the
//  shared `AppErrorReporter`.
//
//  The subjects stay in `InFlightWrites` from the local change until the cycle ends, so a sync
//  landing in between leaves them as the reader made them (ADR 0009).
//

import Foundation
import SwiftData

/// Identity scheme for locally-created placeholders that have not yet been
/// confirmed by the server. Reconcile/revert use `isOptimistic` to find them.
enum OptimisticID {
    static let prefix: String = "optimistic:"
    static func make() -> String { "\(prefix)\(UUID().uuidString)" }
    static func isOptimistic(_ id: String) -> Bool { id.hasPrefix(prefix) }
}

@MainActor
protocol OptimisticMutating: AnyObject {
    /// Shared channel used to surface a background failure to the UI.
    var errorReporter: AppErrorReporter? { get }

    /// Where the runner enters a write's subjects for as long as it runs, so a sync leaves them
    /// alone (ADR 0009).
    var inFlightWrites: InFlightWrites { get }
}

extension OptimisticMutating {
    var inFlightWrites: InFlightWrites {
        .shared
    }

    /// - Parameters:
    ///   - apply: Mutates the local store (called synchronously, before the network).
    ///   - revert: Undoes `apply` if the request fails.
    ///   - request: The web-service call.
    ///   - reconcile: Optional post-success alignment with server truth.
    ///   - subjects: The models `revert` and `reconcile` write to. They are captured across the
    ///     request's round trip, and the row behind one can be gone by the time it answers —
    ///     the book deleted, the account signed out. Writing a persisted property of a model
    ///     with no row is a trap, not a nil (issues 0065, 0067), so when any subject has left
    ///     the store neither closure runs: there is nothing left to align, and nothing to put
    ///     back. A failure is still reported. They are in `InFlightWrites` until the task ends.
    ///   - reportsFailure: `false` for a write the reader did not ask for: its failure is
    ///     reverted without a word.
    /// - Returns: The background task, so callers (and tests) can await completion.
    @discardableResult
    func optimistic(
        _ modelContext: ModelContext,
        subjects: [any PersistentModel] = [],
        apply: () -> Void,
        revert: @escaping () -> Void,
        request: @escaping () async throws -> Void,
        reconcile: @escaping () async throws -> Void = {},
        reportsFailure: Bool = true
    ) -> Task<Void, Never> {
        apply()
        try? modelContext.save()

        let written: [PersistentIdentifier] = subjects.map { $0.persistentModelID }
        let inFlightWrites: InFlightWrites = inFlightWrites
        inFlightWrites.begin(written)
        let subjectsAreStillThere: () -> Bool = {
            subjects.allSatisfy { $0.isStillInTheStore }
        }

        return Task { [weak self] in
            defer { inFlightWrites.end(written) }
            do {
                try await request()
                guard subjectsAreStillThere() else { return }
                try await reconcile()
                try? modelContext.save()
            } catch {
                if subjectsAreStillThere() {
                    revert()
                    try? modelContext.save()
                }
                if reportsFailure {
                    self?.errorReporter?.report(error)
                }
            }
        }
    }
}
