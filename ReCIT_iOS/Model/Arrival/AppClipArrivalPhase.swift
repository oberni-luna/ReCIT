//
//  AppClipArrivalPhase.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// Where the app stands with the book the App Clip left it, while the arrival screen covers the
/// tabs. Only ever moves forward, and each phase that shows the screen has a limit.
enum AppClipArrivalPhase: Equatable, Sendable {
    /// My relations and my inventory are being read: the book waits for them, so that its screen
    /// says who sent it and whether I have it.
    case waiting
    /// The book has been asked for, and its screen is being found.
    case opening
    /// The screen is gone: the book is open, or it goes on waiting behind the tabs.
    case over

    /// How long the phase may last with nothing happening. `nil` when nothing has to end it.
    var limit: Duration? {
        switch self {
        case .waiting: .seconds(10)
        case .opening: .seconds(3)
        case .over: nil
        }
    }

    /// The phase after this one.
    /// - Parameter isMyUserKnown: Whether my user has been read. No link opens before, so the tabs
    ///   show rather than a screen that has nothing left to wait for.
    /// - Returns: `.over` from `.opening` and `.over`.
    func next(isMyUserKnown: Bool) -> AppClipArrivalPhase {
        self == .waiting && isMyUserKnown ? .opening : .over
    }
}
