//
//  ActivityEntity+Preview.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import Foundation

extension ActivityEntity {
    /// Eight ranked works or authors, scores falling from 9, for the palmarès' previews.
    static func podiumPreview(_ kind: NetworkPopularityKind) -> [ActivityEntity] {
        let titles: [String] = switch kind {
        case .works:
            ["Lucioles", "Les Furtifs", "L'Anomalie", "La Horde du Contrevent", "Les Années", "Chanson douce", "Vernon Subutex", "Petit Pays"]
        case .authors:
            ["Alain Damasio", "Annie Ernaux", "Hervé Le Tellier", "Leïla Slimani", "Virginie Despentes", "Gaël Faye"]
        }
        return titles.enumerated().map { index, title in
            .init(
                kind: kind,
                entry: .init(
                    uri: "wd:preview-\(index)",
                    holderIds: [],
                    copyCount: max(1, 5 - index),
                    listCount: max(0, 4 - index),
                    latest: .now
                ),
                rank: index + 1,
                title: title,
                subtitle: nil,
                imageUrl: nil,
                edition: nil
            )
        }
    }
}
