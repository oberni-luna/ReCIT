package studio.lunabee.nouveaurecit.data.network

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * `ActivityFeaturedPeriod`: the two ends of the days À la une counts. Kept as days rather than words: the screen spells
 * them in the app's language, the month named once [withinOneMonth], on both ends across two.
 */
data class NetworkFeaturedPeriod(val start: LocalDate, val end: LocalDate) {
    val withinOneMonth: Boolean get() = YearMonth.from(start) == YearMonth.from(end)

    companion object {
        /** The ends of [interval], in epoch milliseconds, as days in [zone]. */
        fun of(interval: ClosedFloatingPointRange<Double>, zone: ZoneId): NetworkFeaturedPeriod = NetworkFeaturedPeriod(
            start = Instant.ofEpochMilli(interval.start.toLong()).atZone(zone).toLocalDate(),
            end = Instant.ofEpochMilli(interval.endInclusive.toLong()).atZone(zone).toLocalDate(),
        )
    }
}
