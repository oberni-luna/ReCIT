//
//  AppClipArrivalPhaseTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@Suite
struct AppClipArrivalPhaseTests {
    @Test
    func `the book opens after the wait, when my user is known`() {
        #expect(AppClipArrivalPhase.waiting.next(isMyUserKnown: true) == .opening)
        #expect(AppClipArrivalPhase.waiting.next(isMyUserKnown: false) == .over)
    }

    @Test(arguments: [true, false])
    func `nothing follows the opening`(isMyUserKnown: Bool) {
        #expect(AppClipArrivalPhase.opening.next(isMyUserKnown: isMyUserKnown) == .over)
        #expect(AppClipArrivalPhase.over.next(isMyUserKnown: isMyUserKnown) == .over)
    }

    @Test
    func `every phase that shows the screen has a limit`() {
        #expect(AppClipArrivalPhase.waiting.limit == .seconds(10))
        #expect(AppClipArrivalPhase.opening.limit == .seconds(3))
        #expect(AppClipArrivalPhase.over.limit == nil)
    }
}
