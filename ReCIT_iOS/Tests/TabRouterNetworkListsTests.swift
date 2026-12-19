//
//  TabRouterNetworkListsTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 18/12/2026.
//

import Testing
@testable import ReCIT_iOS

@MainActor
@Suite
struct TabRouterNetworkListsTests {
    @Test
    func `listes récentes' « Tout voir » opens Listes, the profile closed`() {
        let router: TabRouter = .init()
        router.openProfile()

        router.openNetworkLists()

        #expect(router.selectedTab == .lists)
        #expect(router.isProfilePresented == false)
        #expect(router.wantsNetworkLists)
    }

    @Test
    func `the request for « Dans mon réseau » is acted on once`() {
        let router: TabRouter = .init()
        router.openNetworkLists()

        #expect(router.consumeNetworkListsRequest())
        #expect(router.consumeNetworkListsRequest() == false)
    }
}
