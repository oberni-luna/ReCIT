//
//  AppClipState.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// What the App Clip has on screen.
enum AppClipState: Equatable, Sendable {
    /// The link, or the book it names, is on its way.
    case loading
    /// Opened with no link, now or before.
    case welcome
    case loaded(AppClipBook)
    case failed(AppClipFailure)
}
