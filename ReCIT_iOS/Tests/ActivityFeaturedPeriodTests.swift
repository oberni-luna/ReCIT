//
//  ActivityFeaturedPeriodTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 19/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@Suite
struct ActivityFeaturedPeriodTests {
    private let calendar: Calendar = {
        var calendar: Calendar = .init(identifier: .gregorian)
        calendar.timeZone = .init(identifier: "Europe/Paris") ?? .gmt
        return calendar
    }()

    private func date(
        _ month: Int,
        _ day: Int
    ) throws -> Date {
        try #require(calendar.date(from: .init(year: 2026, month: month, day: day, hour: 10)))
    }

    private func label(
        from start: Date,
        to end: Date,
        in language: String
    ) -> String {
        var resource: LocalizedStringResource = ActivityFeaturedPeriod.label(
            for: .init(start: start, end: end),
            calendar: calendar
        )
        resource.locale = .init(identifier: language)
        return String(localized: resource)
    }

    @Test
    func `names the month once within a month`() throws {
        #expect(try label(from: date(12, 12), to: date(12, 18), in: "fr") == "du 12 au 18 décembre")
        #expect(try label(from: date(12, 12), to: date(12, 18), in: "en") == "December 12–18")
    }

    @Test
    func `names both months across two months`() throws {
        #expect(try label(from: date(11, 28), to: date(12, 4), in: "fr") == "du 28 novembre au 4 décembre")
        #expect(try label(from: date(11, 28), to: date(12, 4), in: "en") == "November 28 – December 4")
    }

    @Test
    func `counts the last thirty days up to now`() throws {
        let interval: DateInterval = NetworkPopularity.featuredInterval(endingAt: try date(12, 19))
        #expect(interval.start == (try date(11, 19)))
        #expect(interval.end == (try date(12, 19)))
    }
}
