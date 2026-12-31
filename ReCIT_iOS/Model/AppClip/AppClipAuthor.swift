//
//  AppClipAuthor.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// One of the authors of the book the App Clip shows.
struct AppClipAuthor: Equatable, Identifiable, Sendable {
    let uri: String
    let name: String
    let imageURL: String?

    var id: String { uri }
}

extension AppClipAuthor {
    static func mock(
        uri: String = "wd:Q34670",
        name: String = "Albert Camus",
        imageURL: String? = nil
    ) -> AppClipAuthor {
        .init(uri: uri, name: name, imageURL: imageURL)
    }
}
