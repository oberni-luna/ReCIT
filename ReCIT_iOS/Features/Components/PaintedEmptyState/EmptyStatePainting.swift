//
//  EmptyStatePainting.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 20/12/2026.
//

import Foundation

/// A Vilhelm Hammershøi painting hung on an empty screen, one per screen. Each image is in
/// `AppAssets.xcassets/EmptyStates/`, from Wikimedia Commons, in the public domain; its source is in
/// `docs/wiki/design-system/figma-library.md`.
nonisolated enum EmptyStatePainting: CaseIterable, Sendable {
    case strandgade
    case easel
    case drawingRoom
    case letter
    case fourRooms
    case tallWindows
    case sunbeams
    case readingLady
    case rest

    static let artist: String = "Vilhelm Hammershøi"
    static let artistLifespan: String = "(1864–1916)"

    var assetName: String {
        switch self {
        case .strandgade: "painting.strandgade"
        case .easel: "painting.easel"
        case .drawingRoom: "painting.drawingRoom"
        case .letter: "painting.letter"
        case .fourRooms: "painting.fourRooms"
        case .tallWindows: "painting.tallWindows"
        case .sunbeams: "painting.sunbeams"
        case .readingLady: "painting.readingLady"
        case .rest: "painting.rest"
        }
    }

    var title: LocalizedStringResource {
        switch self {
        case .strandgade: "painting.strandgade.title"
        case .easel: "painting.easel.title"
        case .drawingRoom: "painting.drawingRoom.title"
        case .letter: "painting.letter.title"
        case .fourRooms: "painting.fourRooms.title"
        case .tallWindows: "painting.tallWindows.title"
        case .sunbeams: "painting.sunbeams.title"
        case .readingLady: "painting.readingLady.title"
        case .rest: "painting.rest.title"
        }
    }

    var year: Int {
        switch self {
        case .strandgade: 1901
        case .easel: 1912
        case .drawingRoom: 1903
        case .letter: 1899
        case .fourRooms: 1914
        case .tallWindows: 1913
        case .sunbeams: 1900
        case .readingLady: 1900
        case .rest: 1905
        }
    }

    /// Where the painting hangs, city included.
    var museum: LocalizedStringResource {
        switch self {
        case .strandgade: "painting.museum.smk"
        case .easel: "painting.museum.getty"
        case .drawingRoom, .readingLady: "painting.museum.nationalmuseum"
        case .letter: "painting.museum.private"
        case .fourRooms, .tallWindows, .sunbeams: "painting.museum.ordrupgaard"
        case .rest: "painting.museum.orsay"
        }
    }

    /// « Peinture : Repos, Vilhelm Hammershøi, 1905 » — what VoiceOver reads for the framed
    /// painting, which stands for its credits too.
    var accessibilityLabel: LocalizedStringResource {
        "empty_state.painting.accessibility_label \(title) \(Self.artist) \(String(year))"
    }

    /// The legend under the painting in the Plein écran.
    var caption: FullScreenCoverCaption {
        .init(
            title: title,
            byline: "\(Self.artist), \(year)",
            provenance: "empty_state.painting.provenance \(museum)"
        )
    }
}
