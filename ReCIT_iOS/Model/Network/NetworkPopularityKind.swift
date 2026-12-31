//
//  NetworkPopularityKind.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import Foundation

/// What the palmarès ranks.
nonisolated enum NetworkPopularityKind: CaseIterable, Codable, Hashable, Sendable {
    case works
    case authors

    var title: LocalizedStringResource {
        switch self {
        case .works: "activity.podium.kind.works"
        case .authors: "activity.podium.kind.authors"
        }
    }
}
