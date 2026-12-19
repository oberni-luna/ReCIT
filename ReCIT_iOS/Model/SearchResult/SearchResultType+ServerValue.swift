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
/// result fell to `.unknown`: Recherche showed « Ajouter une édition » over nothing. Both
/// spellings are read here, so a server that answers either way still fills the screen.
///
/// The plurals stay the raw values: they are what the request sends, and what the
/// suggestions' `e2e.*` identifiers are built from.
extension SearchResultType {
    private static let singulars: [String: SearchResultType] = [
        "work": .works,
        "edition": .editions,
        "human": .humans,
        "genre": .genres,
        "publisher": .publishers,
        "serie": .series,
        "collection": .collections,
        "movement": .movements,
        "language": .languages,
        "user": .users,
        "group": .groups,
        "shelf": .shelves
    ]

    init(serverValue: String) {
        self = Self.singulars[serverValue] ?? Self(rawValue: serverValue) ?? .unknown
    }
}
