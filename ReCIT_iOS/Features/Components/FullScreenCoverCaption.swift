//
//  FullScreenCoverCaption.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 20/12/2026.
//

import Foundation

/// The legend under a picture in the Plein écran: a title in italic, who made it, and where it
/// comes from.
nonisolated struct FullScreenCoverCaption: Sendable {
    let title: LocalizedStringResource
    /// « Vilhelm Hammershøi, 1901 ».
    let byline: String
    /// « Nationalmuseum, Stockholm · domaine public ».
    let provenance: LocalizedStringResource
}
