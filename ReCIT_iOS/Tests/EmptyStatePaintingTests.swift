//
//  EmptyStatePaintingTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 20/12/2026.
//

import Foundation
import Testing
import UIKit
@testable import ReCIT_iOS

@Suite
struct EmptyStatePaintingTests {
    @Test
    func `every painting has its image in the asset catalog`() {
        for painting in EmptyStatePainting.allCases {
            #expect(UIImage(named: painting.assetName) != nil, "\(painting.assetName)")
        }
    }

    @Test
    func `the frame is in the asset catalog`() {
        #expect(UIImage(named: "painting.frame") != nil)
    }

    @Test
    func `every painting has its own image`() {
        let names: Set<String> = .init(EmptyStatePainting.allCases.map(\.assetName))

        #expect(names.count == EmptyStatePainting.allCases.count)
    }

    @Test
    func `reads the painting, the painter and the year to VoiceOver in French`() {
        let label: String = EmptyStatePainting.rest.accessibilityLabel.resolved(in: "fr")

        #expect(label == "Peinture\u{202F}: Repos, Vilhelm Hammershøi, 1905")
    }

    @Test
    func `reads the painting, the painter and the year to VoiceOver in English`() {
        let label: String = EmptyStatePainting.strandgade.accessibilityLabel.resolved(in: "en")

        #expect(label == "Painting: Interior in Strandgade, Sunlight on the Floor, Vilhelm Hammershøi, 1901")
    }

    @Test
    func `the caption names the museum and the public domain`() {
        let caption: FullScreenCoverCaption = EmptyStatePainting.drawingRoom.caption

        #expect(caption.byline == "Vilhelm Hammershøi, 1903")
        #expect(caption.provenance.resolved(in: "fr") == "Nationalmuseum, Stockholm · domaine public")
        #expect(caption.provenance.resolved(in: "en") == "Nationalmuseum, Stockholm · public domain")
    }

    @Test
    func `a privately held painting says so`() {
        #expect(EmptyStatePainting.letter.museum.resolved(in: "fr") == "Collection particulière")
        #expect(EmptyStatePainting.letter.museum.resolved(in: "en") == "Private collection")
    }
}
