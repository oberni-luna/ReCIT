package studio.lunabee.nouveaurecit.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

/** The dates of the screens, in the app's two languages. */
class FormattingTest {
    private val thirdOfOctober: Double =
        LocalDateTime.of(2026, 10, 3, 12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli().toDouble()

    @Test
    fun aLongDateFollowsTheLocale() {
        assertEquals("3 octobre 2026", Formatting.longDate(thirdOfOctober, Locale.FRENCH))
        assertEquals("October 3, 2026", Formatting.longDate(thirdOfOctober, Locale.US))
        assertEquals("3 October 2026", Formatting.longDate(thirdOfOctober, Locale.UK))
    }

    @Test
    fun aMonthIsNamedInTheLocale() {
        assertEquals("octobre 2026", Formatting.monthYear(thirdOfOctober, Locale.FRENCH))
        assertEquals("October 2026", Formatting.monthYear(thirdOfOctober, Locale.US))
        assertEquals("novembre", Formatting.month(LocalDate.of(2026, 11, 28), Locale.FRENCH))
        assertEquals("November", Formatting.month(LocalDate.of(2026, 11, 28), Locale.US))
    }

    @Test
    fun aDayAndItsMonthComeInTheLocalesOrder() {
        val day: LocalDate = LocalDate.of(2026, 11, 28)
        assertEquals("28 novembre", Formatting.dayAndMonth(day, Locale.FRENCH))
        assertEquals("November 28", Formatting.dayAndMonth(day, Locale.US))
        assertEquals("28 November", Formatting.dayAndMonth(day, Locale.UK))
    }

    @Test
    fun aWikidataDateIsSpeltWhenWholeAndKeptAsItsYearOtherwise() {
        assertEquals("11 mars 1952", Formatting.wikidataDate("1952-03-11", Locale.FRENCH))
        assertEquals("March 11, 1952", Formatting.wikidataDate("1952-03-11", Locale.US))
        assertEquals("1952", Formatting.wikidataDate("1952-03", Locale.US))
        assertNull(Formatting.wikidataDate(" ", Locale.US))
    }
}
