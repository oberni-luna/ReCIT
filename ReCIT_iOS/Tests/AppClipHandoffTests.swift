//
//  AppClipHandoffTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@Suite
struct AppClipHandoffTests {
    @Test
    func `nothing is loaded from an empty suite`() {
        withSuite { suite in
            #expect(AppClipHandoff.load(fromSuite: suite) == nil)
        }
    }

    @Test
    func `the link comes back as it was saved, until it is cleared`() throws {
        let link: URL = try #require(URL(string: "https://link.exlibris.lunabee.ovh/entity/isbn:9782070612758"))

        withSuite { suite in
            let handoff: AppClipHandoff = .init(link: link)
            handoff.save(inSuite: suite)
            #expect(AppClipHandoff.load(fromSuite: suite) == handoff)

            AppClipHandoff.clear(inSuite: suite)
            #expect(AppClipHandoff.load(fromSuite: suite) == nil)
        }
    }

    @Test
    func `a second link replaces the first`() throws {
        let first: URL = try #require(URL(string: "https://link.exlibris.lunabee.ovh/entity/isbn:9782070612758"))
        let second: URL = try #require(URL(string: "https://link.exlibris.lunabee.ovh/entity/wd:Q191949"))

        withSuite { suite in
            AppClipHandoff(link: first).save(inSuite: suite)
            AppClipHandoff(link: second).save(inSuite: suite)

            #expect(AppClipHandoff.load(fromSuite: suite)?.link == second)
        }
    }

    private func withSuite(_ body: (String) -> Void) {
        let suite: String = "test.appClipHandoff.\(UUID().uuidString)"
        defer { UserDefaults.standard.removePersistentDomain(forName: suite) }
        body(suite)
    }
}
