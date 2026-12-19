//
//  ActivityFeaturedPeriod.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 19/12/2026.
//

import Foundation

/// The days À la une counts, in words: « du 12 au 18 décembre », the month on both ends when
/// they fall in two months, « du 19 novembre au 19 décembre ».
enum ActivityFeaturedPeriod {
    static func label(
        for interval: DateInterval,
        calendar: Calendar
    ) -> LocalizedStringResource {
        let start: Date = interval.start
        let end: Date = interval.end
        let day: Date.FormatStyle = .init(calendar: calendar, timeZone: calendar.timeZone).day()
        let month: Date.FormatStyle = .init(calendar: calendar, timeZone: calendar.timeZone).month(.wide)
        let dayAndMonth: Date.FormatStyle = day.month(.wide)

        guard calendar.isDate(start, equalTo: end, toGranularity: .month) else {
            return "activity.featured.period \(start, format: dayAndMonth) \(end, format: dayAndMonth)"
        }
        return "activity.featured.period.month \(start, format: day) \(end, format: day) \(end, format: month)"
    }
}
