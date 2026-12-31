//
//  BookAdditionRuleTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Testing
@testable import ReCIT_iOS

@Suite
struct BookAdditionRuleTests {
    @Test(arguments: [false, true])
    func `never synced, the book is not offered`(isRunning: Bool) {
        let rule: BookAdditionRule = self.rule(isFirstSyncRunning: isRunning)

        #expect(rule.isOffered == false)
    }

    @Test
    func `synced, the book is offered when I have no copy`() {
        let missing: BookAdditionRule = rule(hasBeenSynced: true)
        let owned: BookAdditionRule = rule(hasBeenSynced: true, hasSyncEnded: true, ownsCopy: true)

        #expect(missing.isOffered)
        #expect(owned.isOffered == false)
    }

    @Test
    func `a first sync that has landed but not returned does not offer the book yet`() {
        #expect(rule(isFirstSyncRunning: true, hasBeenSynced: true).isOffered == false)
    }

    @Test
    func `after a failed sync, the book is offered again`() {
        let rule: BookAdditionRule = self.rule(hasSyncEnded: true)

        #expect(rule.isOffered)
    }

    @Test
    func `after a failed sync, a copy already stored is enough not to offer it`() {
        #expect(rule(hasSyncEnded: true, ownsCopy: true).isOffered == false)
    }

    @Test
    func `a new attempt after a failed sync withdraws the offer`() {
        #expect(rule(isFirstSyncRunning: true, hasSyncEnded: true).isOffered == false)
    }

    @Test
    func `a book being added is not offered a second time`() {
        #expect(rule(hasBeenSynced: true, isBeingAdded: true).isOffered == false)
    }

    private func rule(
        isFirstSyncRunning: Bool = false,
        hasBeenSynced: Bool = false,
        hasSyncEnded: Bool = false,
        ownsCopy: Bool = false,
        isBeingAdded: Bool = false
    ) -> BookAdditionRule {
        .init(
            isFirstSyncRunning: isFirstSyncRunning,
            hasBeenSynced: hasBeenSynced,
            hasSyncEnded: hasSyncEnded,
            ownsCopy: ownsCopy,
            isBeingAdded: isBeingAdded
        )
    }
}
