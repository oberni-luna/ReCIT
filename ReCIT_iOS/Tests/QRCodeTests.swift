//
//  QRCodeTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import CoreGraphics
import CoreImage
import SwiftUI
import Testing
@testable import ReCIT_iOS

@Suite
@MainActor
struct QRCodeTests {
    private static let uri: String = "isbn:9782070360024"
    private static let copyId: String = "d3e1127cfc074506949a3c9396e4bccb"
    private static let drawnSide: CGFloat = 300

    @Test(arguments: [
        DeepLink.entity(uri: Self.uri),
        .entity(uri: Self.uri, from: "ada_l"),
        .entity(uri: Self.uri, from: "ada_l", item: Self.copyId),
        .entity(uri: Self.uri, from: "zoé_łódź", item: Self.copyId)
    ])
    func `a camera reads the link of « Partager » in light and in dark`(link: DeepLink) throws {
        let url: String = try #require(link.url).absoluteString
        let book: BookQRCode = try #require(.init(link: link, title: "La Peste"))

        #expect(book.code.text == url)
        #expect(try read(drawn(book.code, in: .light)) == [url])
        #expect(try read(drawn(book.code, in: .dark)) == [url])
    }

    @Test(arguments: [ColorScheme.light, .dark])
    func `the code is dark on light in both appearances`(colorScheme: ColorScheme) throws {
        let code: QRCode = try #require(.init("https://example.org"))
        let image: CGImage = try drawn(code, in: colorScheme)
        let module: Int = image.width / code.image.width
        let firstDarkModule: Int = QRCode.quietZone * module + module / 2

        #expect(try brightness(of: image, atX: firstDarkModule, atY: firstDarkModule) < 0.2)
        #expect(try brightness(of: image, atX: firstDarkModule - module, atY: firstDarkModule) > 0.95)
        #expect(try brightness(of: image, atX: firstDarkModule, atY: firstDarkModule - module) > 0.95)
    }

    @Test
    func `the smallest code has 21 modules inside its quiet zone`() throws {
        let code: QRCode = try #require(.init("a"))

        #expect(code.moduleCount == 21)
        #expect(code.image.width == 21 + 2 * QRCode.quietZone)
        #expect(code.image.height == code.image.width)
    }

    @Test
    func `a link that cannot be built has no code`() {
        let link: DeepLink = .entity(uri: "optimistic:1")

        #expect(link.url == nil)
        #expect(BookQRCode(link: link, title: "La Peste") == nil)
    }

    @Test
    func `a text no code can hold has no code`() {
        #expect(QRCode("") == nil)
        #expect(QRCode(String(repeating: "é", count: 3_000)) == nil)
    }

    @Test
    func `a module always covers a whole number of pixels`() throws {
        let code: QRCode = try #require(.init("a"))
        let modules: CGFloat = .init(code.image.width)

        #expect(code.side(codeSide: 240, availableSide: 400, displayScale: 3) == 34 * modules / 3)
        #expect(code.side(codeSide: 240, availableSide: 100, displayScale: 2) == 6 * modules / 2)
        #expect(code.side(codeSide: 240, availableSide: 0, displayScale: 3) == 0)
    }

    private func drawn(
        _ code: QRCode,
        in colorScheme: ColorScheme
    ) throws -> CGImage {
        let side: CGFloat = code.side(codeSide: Self.drawnSide, availableSide: 2 * Self.drawnSide, displayScale: 1)
        let renderer: ImageRenderer = .init(
            content: QRCodeView(code, label: Text(verbatim: "La Peste"))
                .frame(width: side, height: side)
                .background(.backgroundDefault)
                .environment(\.colorScheme, colorScheme)
        )
        renderer.scale = 1
        return try #require(renderer.cgImage)
    }

    private func read(_ image: CGImage) throws -> [String] {
        let detector: CIDetector = try #require(
            CIDetector(
                ofType: CIDetectorTypeQRCode,
                context: nil,
                options: [CIDetectorAccuracy: CIDetectorAccuracyHigh]
            )
        )
        return detector.features(in: CIImage(cgImage: image)).compactMap { ($0 as? CIQRCodeFeature)?.messageString }
    }

    private func brightness(
        of image: CGImage,
        atX column: Int,
        atY row: Int
    ) throws -> CGFloat {
        var pixel: UInt8 = 0
        let context: CGContext = try #require(
            CGContext(
                data: &pixel,
                width: 1,
                height: 1,
                bitsPerComponent: 8,
                bytesPerRow: 1,
                space: CGColorSpaceCreateDeviceGray(),
                bitmapInfo: CGImageAlphaInfo.none.rawValue
            )
        )
        context.draw(
            image,
            in: .init(x: -column, y: row + 1 - image.height, width: image.width, height: image.height)
        )
        return CGFloat(pixel) / 255
    }
}
