package studio.lunabee.nouveaurecit.data.network

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

/** `ActivityFeaturedPeriodTests`: the days À la une counts, the month named once within a month, twice across two. */
class NetworkFeaturedPeriodTest {
    private val zone: ZoneId = ZoneId.of("Europe/Paris")

    private fun date(month: Int, day: Int): Double =
        LocalDateTime.of(2026, month, day, 10, 0).atZone(zone).toInstant().toEpochMilli().toDouble()

    @Test
    fun names_the_month_once_within_a_month() {
        assertEquals(NetworkFeaturedPeriod("12", "18 décembre"), NetworkFeaturedPeriod.of(date(12, 12)..date(12, 18), zone))
    }

    @Test
    fun names_both_months_across_two_months() {
        assertEquals(NetworkFeaturedPeriod("28 novembre", "4 décembre"), NetworkFeaturedPeriod.of(date(11, 28)..date(12, 4), zone))
    }

    @Test
    fun counts_the_last_thirty_days_up_to_now() {
        val interval: ClosedFloatingPointRange<Double> = NetworkPopularity.featuredInterval(date(12, 19))

        assertEquals(date(11, 19), interval.start, 0.0)
        assertEquals(date(12, 19), interval.endInclusive, 0.0)
        assertEquals(NetworkFeaturedPeriod("19 novembre", "19 décembre"), NetworkFeaturedPeriod.of(interval, zone))
    }
}
