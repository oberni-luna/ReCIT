//
//  EntityResultDTO+Claims.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

extension EntityResultDTO {
    /// The entities this one names under `property`, in the claims' order.
    func uris(claimedAs property: WikidataProperty) -> [String] {
        claims[property.rawValue]?.compactMap { $0.getStringValue() } ?? []
    }
}
