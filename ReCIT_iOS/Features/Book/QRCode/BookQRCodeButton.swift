//
//  BookQRCodeButton.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// « Montrer le QR code », the menu line under « Partager » and for the same link. Nothing at all
/// when that link cannot be built. It only asks: the sheet belongs to whoever mounts the
/// menu, since a `.sheet` inside a `Menu` does not present reliably.
struct BookQRCodeButton: View {
    private let link: DeepLink
    private let title: String

    @Binding private var shownCode: BookQRCode?

    init(
        _ link: DeepLink,
        title: String,
        shownCode: Binding<BookQRCode?>
    ) {
        self.link = link
        self.title = title
        self._shownCode = shownCode
    }

    var body: some View {
        if link.url != nil {
            Button("action.show_qr_code", systemImage: "qrcode") {
                shownCode = .init(link: link, title: title)
            }
            .accessibilityIdentifier(AccessibilityID.show)
        }
    }
}

private extension BookQRCodeButton {
    enum AccessibilityID {
        static let show: String = "e2e.book.showQRCode"
    }
}

#Preview {
    @Previewable @State var shownCode: BookQRCode?

    Menu("action.more", systemImage: "ellipsis") {
        BookQRCodeButton(
            .entity(uri: "isbn:9782070612758"),
            title: "Le Petit Prince",
            shownCode: $shownCode
        )
    }
}
