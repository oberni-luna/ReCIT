//
//  QRCodeView.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// A QR code on its square of paper, filling the side it is given. Dark on light whatever the
/// appearance, Smart Invert included: many readers refuse an inverted code.
struct QRCodeView: View {
    private let code: QRCode
    private let label: Text

    /// - Parameter label: What VoiceOver calls the image.
    init(
        _ code: QRCode,
        label: Text
    ) {
        self.code = code
        self.label = label
    }

    var body: some View {
        Image(code.image, scale: 1, label: label)
            .renderingMode(.template)
            .interpolation(.none)
            .resizable()
            .aspectRatio(1, contentMode: .fit)
            .foregroundStyle(ShelfPalette.labelInk)
            .background(ShelfPalette.labelPaper, in: RoundedRectangle(cornerRadius: .medium))
            .accessibilityIgnoresInvertColors()
    }
}

#Preview {
    if let code: QRCode = .init("https://link.exlibris.lunabee.ovh/entity/isbn:9782070612758") {
        QRCodeView(code, label: Text(verbatim: "Le Petit Prince"))
            .padding(.all, .large)
            .background(.backgroundDefault)
    }
}
