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

    @Test
    func `the link of an earlier build loads, with nothing done`() throws {
        let link: URL = try #require(URL(string: "https://link.exlibris.lunabee.ovh/entity/isbn:9782070612758"))

        withSuite { suite in
            UserDefaults(suiteName: suite)?.set(link, forKey: "AppClipHandoff.link")

            #expect(AppClipHandoff.load(fromSuite: suite) == .init(link: link, hasActed: false))
        }
    }

    @Test
    func `what was done stays with its link, and goes with it`() throws {
        let link: URL = try #require(URL(string: "https://link.exlibris.lunabee.ovh/entity/isbn:9782070612758"))
        let other: URL = try #require(URL(string: "https://link.exlibris.lunabee.ovh/entity/wd:Q191949"))
        let deepLink: DeepLink = try #require(DeepLink(url: link))

        withSuite { suite in
            AppClipHandoff.open(link, inSuite: suite)
            AppClipHandoff.markActed(on: deepLink, inSuite: suite)
            AppClipHandoff.open(link, inSuite: suite)
            #expect(AppClipHandoff.load(fromSuite: suite) == .init(link: link, hasActed: true))

            AppClipHandoff.open(other, inSuite: suite)
            AppClipHandoff.markActed(on: deepLink, inSuite: suite)
            #expect(AppClipHandoff.load(fromSuite: suite) == .init(link: other, hasActed: false))
        }
    }

    @Test
    func `clearing leaves nothing behind`() throws {
        let link: URL = try #require(URL(string: "https://link.exlibris.lunabee.ovh/entity/isbn:9782070612758"))

        withSuite { suite in
            AppClipHandoff(link: link, hasActed: true).save(inSuite: suite)
            AppClipHandoff.clear(inSuite: suite)

            #expect(UserDefaults.standard.persistentDomain(forName: suite)?.isEmpty ?? true)
        }
    }

    private func withSuite(_ body: (String) -> Void) {
        let suite: String = "test.appClipHandoff.\(UUID().uuidString)"
        defer { UserDefaults.standard.removePersistentDomain(forName: suite) }
        body(suite)
    }
}
