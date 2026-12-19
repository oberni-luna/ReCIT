package studio.lunabee.nouveaurecit.data.network

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * `ActivityFeaturedPeriod`: the two ends of the days À la une counts, in French, for « du [start] au [end] » — the
 * month named once within a month, « du 12 au 18 décembre », on both ends across two, « du 28 novembre au
 * 4 décembre ».
 */
data class NetworkFeaturedPeriod(val start: String, val end: String) {
    companion object {
        private val day: DateTimeFormatter = DateTimeFormatter.ofPattern("d", Locale.FRENCH)
        private val dayAndMonth: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM", Locale.FRENCH)

        /** The ends of [interval], in epoch milliseconds, as days in [zone]. */
        fun of(interval: ClosedFloatingPointRange<Double>, zone: ZoneId): NetworkFeaturedPeriod {
            val start: LocalDate = Instant.ofEpochMilli(interval.start.toLong()).atZone(zone).toLocalDate()
            val end: LocalDate = Instant.ofEpochMilli(interval.endInclusive.toLong()).atZone(zone).toLocalDate()
            val startFormat: DateTimeFormatter = if (YearMonth.from(start) == YearMonth.from(end)) day else dayAndMonth
            return NetworkFeaturedPeriod(start = start.format(startFormat), end = end.format(dayAndMonth))
        }
    }
}
