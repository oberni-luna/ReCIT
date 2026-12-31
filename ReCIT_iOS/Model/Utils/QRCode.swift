//
//  QRCode.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import CoreGraphics
import CoreImage
import CoreImage.CIFilterBuiltins
import Foundation

/// A text drawn as a QR code, made on the device: what a camera reads back is `text`, unchanged.
nonisolated struct QRCode: Equatable, Sendable {
    /// The empty modules a reader needs on every side of a code to find it.
    static let quietZone: Int = 4

    /// The one module CoreImage already leaves empty around what it draws.
    private static let generatorMargin: Int = 1
    private static let context: CIContext = .init()

    let text: String
    /// One pixel per module, quiet zone included: the dark modules opaque, all the rest clear,
    /// so that whoever draws it picks the ink and the paper. Enlarge it without interpolation.
    let image: CGImage

    /// The modules along one side of the code, quiet zone left out.
    var moduleCount: Int {
        image.width - 2 * Self.quietZone
    }

    /// `nil` when `text` is empty, or longer than a QR code can hold.
    init?(_ text: String) {
        guard text.isEmpty == false else { return nil }

        let generator: any CIFilter & CIQRCodeGenerator = CIFilter.qrCodeGenerator()
        generator.message = Data(text.utf8)
        generator.correctionLevel = "M"

        let inking: any CIFilter & CIFalseColor = CIFilter.falseColor()
        inking.inputImage = generator.outputImage
        inking.color0 = .black
        inking.color1 = .clear

        let addedMargin: CGFloat = .init(Self.quietZone - Self.generatorMargin)
        guard
            let drawing: CIImage = inking.outputImage,
            let image: CGImage = Self.context.createCGImage(
                drawing,
                from: drawing.extent.insetBy(dx: -addedMargin, dy: -addedMargin)
            )
        else {
            return nil
        }

        self.text = text
        self.image = image
    }

    static func == (lhs: Self, rhs: Self) -> Bool {
        lhs.text == rhs.text
    }

    /// The side to draw `image` at, quiet zone included, for every module to cover the same
    /// whole number of pixels.
    /// - Parameters:
    ///   - codeSide: The side the code itself should come close to, without exceeding it.
    ///   - availableSide: The room there is for the code and its quiet zone.
    ///   - displayScale: The pixels in a point.
    /// - Returns: The side in points; 0 when there is no room for one pixel per module.
    func side(
        codeSide: CGFloat,
        availableSide: CGFloat,
        displayScale: CGFloat
    ) -> CGFloat {
        let moduleSide: CGFloat = min(codeSide / CGFloat(moduleCount), availableSide / CGFloat(image.width))
        let modulePixels: CGFloat = (moduleSide * displayScale).rounded(.down)
        return max(0, modulePixels * CGFloat(image.width) / displayScale)
    }
}
