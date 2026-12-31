//
//  ModelConfigurationAppStoreTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import SwiftData
import Testing
@testable import ReCIT_iOS

@Suite
struct ModelConfigurationAppStoreTests {
    @Test
    func `the store is where shipped versions left it, not in the App Group`() throws {
        let group: URL = try #require(
            FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: AppClipHandoff.appGroup),
            "without the entitlement, this test would prove nothing"
        )

        let store: URL = ModelConfiguration.appStore(schema: .init([Author.self])).url

        #expect(store.standardizedFileURL == URL.applicationSupportDirectory.appending(path: "default.store").standardizedFileURL)
        #expect(store.standardizedFileURL.path().hasPrefix(group.standardizedFileURL.path()) == false)
    }
}
