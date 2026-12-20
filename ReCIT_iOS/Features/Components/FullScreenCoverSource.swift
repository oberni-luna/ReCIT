//
//  FullScreenCoverSource.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 20/12/2026.
//

import Foundation

/// What the Plein écran shows: a picture inventaire.io or Wikimedia serves, or one shipped in the
/// app's asset catalog.
nonisolated enum FullScreenCoverSource: Hashable, Sendable {
    case remote(URL)
    case asset(String)
}
