//
//  EntityListType.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

enum EntityListType: String, Codable, CaseIterable {
    case work
    case author
    case publisher

    /// What the user reads. The raw value is inventaire.io's word and stays on the wire.
    var label: LocalizedStringResource {
        switch self {
        case .work: "list.type.work"
        case .author: "list.type.author"
        case .publisher: "list.type.publisher"
        }
    }

    /// How many elements a list of this type holds, in words: « 12 œuvres », « 1 auteur·ice ».
    func countLabel(_ count: Int) -> LocalizedStringResource {
        switch self {
        case .work: "list.count.work \(count)"
        case .author: "list.count.author \(count)"
        case .publisher: "list.count.publisher \(count)"
        }
    }
}
