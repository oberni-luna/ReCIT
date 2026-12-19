//
//  ActivityBackdropKey.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/12/2026.
//

import SwiftUI

/// The cover of À la une, handed up to `NetworkView`, which lays it blurred behind Activité.
struct ActivityBackdropKey: PreferenceKey {
    static let defaultValue: String? = nil

    static func reduce(value: inout String?, nextValue: () -> String?) {
        value = value ?? nextValue()
    }
}
