//
//  AppClipBook.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// The edition the App Clip shows, read from inventaire.io and never stored.
struct AppClipBook: Equatable, Sendable {
    /// The edition's own uri, whatever the link named: a work, or an entity merged into this one.
    let uri: String
    /// `nil` when inventaire.io has none; `displayTitle` is the one to show.
    let title: String?
    let subtitle: String?
    let coverURL: String?
    /// The works the edition is of, one for most books.
    let workURIs: [String]

    /// The work a list would take. `nil` for an edition of several: a list holds works, and which
    /// one is not asked here.
    var listableWorkURI: String? {
        workURIs.count == 1 ? workURIs.first : nil
    }

    /// The title, or « Sans titre ».
    var displayTitle: String {
        title ?? String(localized: "book.untitled")
    }
}

extension AppClipBook {
    static func mock(
        uri: String = "isbn:9782070360024",
        title: String? = "L'Étranger",
        subtitle: String? = nil,
        coverURL: String? = nil,
        workURIs: [String] = ["wd:Q163297"]
    ) -> AppClipBook {
        .init(
            uri: uri,
            title: title,
            subtitle: subtitle,
            coverURL: coverURL,
            workURIs: workURIs
        )
    }
}
