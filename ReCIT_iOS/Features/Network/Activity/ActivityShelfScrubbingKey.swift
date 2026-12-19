//
//  ActivityShelfScrubbingKey.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/12/2026.
//

import SwiftUI

/// Whether a long press is sliding along the palmarès, handed up to `NetworkView`, which holds
/// its page still meanwhile — as the Inventaire's étagères do (ADR 0006).
struct ActivityShelfScrubbingKey: PreferenceKey {
    static let defaultValue: Bool = false

    static func reduce(value: inout Bool, nextValue: () -> Bool) {
        value = value || nextValue()
    }
}
