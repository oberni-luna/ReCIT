//
//  SearchResultType+ServerValue.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/12/2026.
//

import Foundation

/// The type `/api/search` stamps on each result, read back into a `SearchResultType`.
///
/// **inventaire.io renamed its types to the singular in December 2026** — `human`, `work`,
/// `serie`, `collection`… — and answers every plural parameter with a deprecation warning. The
/// results came back singular, `SearchResultType(rawValue:)` knew only the plurals, and every
/// result fell to `.unknown`: Recherche showed « Ajouter une édition » over nothing.
///
/// The singulars are now the raw values, so the request sends them and the results read
/// straight back. The plurals are still read here, so a server that answers the old way still
/// fills the screen.
extension SearchResultType {
    private static let plurals: [String: SearchResultType] = [
        "works": .works,
        "editions": .editions,
        "humans": .humans,
        "genres": .genres,
        "publishers": .publishers,
        "series": .series,
        "collections": .collections,
        "movements": .movements,
        "languages": .languages,
        "users": .users,
        "groups": .groups,
        "shelves": .shelves
    ]

    init(serverValue: String) {
        self = Self(rawValue: serverValue) ?? Self.plurals[serverValue] ?? .unknown
    }
}
