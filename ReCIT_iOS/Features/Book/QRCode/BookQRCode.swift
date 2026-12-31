//
//  BookQRCode.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// A book's link as a code to scan, and the title it is shown under.
struct BookQRCode: Identifiable {
    let title: String
    let code: QRCode

    var id: String {
        code.text
    }

    /// `nil` when `link` cannot be built, as « Partager » hides itself then, or when no code can
    /// hold it.
    init?(
        link: DeepLink,
        title: String
    ) {
        guard
            let url = link.url,
            let code: QRCode = .init(url.absoluteString)
        else {
            return nil
        }

        self.title = title
        self.code = code
    }
}
