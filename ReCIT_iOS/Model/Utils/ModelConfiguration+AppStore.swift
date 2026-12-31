//
//  ModelConfiguration+AppStore.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftData

extension ModelConfiguration {
    /// The app's store, on disk, in the app's own container.
    static func appStore(schema: Schema) -> ModelConfiguration {
        .init(
            schema: schema,
            isStoredInMemoryOnly: false,
            // A store in the App Group would leave behind the one every existing reader has.
            groupContainer: .none
        )
    }
}
