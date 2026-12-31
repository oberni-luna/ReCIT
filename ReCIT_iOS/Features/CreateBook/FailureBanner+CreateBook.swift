//
//  FailureBanner+CreateBook.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 31/12/2026.
//

import Foundation

extension FailureBanner {
    /// The banner of whichever form writes to inventaire.io: « Nouveau livre », and the ones that
    /// put their own words in it.
    static let createBookIdentifier: String = "e2e.createBook.failure"

    /// What a failed publication says. Its first line is always the same fact: nothing was created
    /// on inventaire.io, so trying again makes no duplicate.
    init(failure: CreateBookFailure) {
        self.init(
            title: failure.title,
            explanation: failure.explanation,
            accessibilityIdentifier: Self.createBookIdentifier
        )
    }
}
