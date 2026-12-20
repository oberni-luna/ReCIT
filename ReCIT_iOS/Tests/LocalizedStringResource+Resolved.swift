//
//  LocalizedStringResource+Resolved.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 20/12/2026.
//

import Foundation

extension LocalizedStringResource {
    /// The resource as read in `language`, whatever the simulator's own.
    func resolved(in language: String) -> String {
        var resource: LocalizedStringResource = self
        resource.locale = .init(identifier: language)
        return String(localized: resource)
    }
}
