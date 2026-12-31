//
//  LinkedEntityType.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// The kinds of entity a link opens a screen on, by the `type` inventaire.io gives them. Any other
/// — a publisher, a series, a type it cannot name — has no screen.
enum LinkedEntityType: String {
    case edition
    case work
    case person = "human"

    /// - Parameter entity: The entity inventaire.io described.
    init?(of entity: EntityResultDTO) {
        guard let type = entity.type else { return nil }
        self.init(rawValue: type)
    }
}
