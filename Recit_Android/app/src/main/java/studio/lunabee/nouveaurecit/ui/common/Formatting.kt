package studio.lunabee.nouveaurecit.ui.common

import studio.lunabee.nouveaurecit.data.TextLocale
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Dates as the iOS screens print them, from the server's epoch milliseconds or ISO strings, in the app's language
 * ([TextLocale]).
 */
object Formatting {
    private val zone: ZoneId get() = ZoneId.systemDefault()

    /** « 3 octobre 2026 », "October 3, 2026" — `Depuis le %@`, `Créé le %@`. */
    fun longDate(epochMillis: Double, locale: Locale = TextLocale.current): String =
        longDate(Instant.ofEpochMilli(epochMillis.toLong()).atZone(zone).toLocalDate(), locale)

    /** « 3 oct. 2026, 14:05 », "Oct 3, 2026, 2:05 PM" — when a message of an Échange was written. */
    fun dateTime(epochMillis: Double, locale: Locale = TextLocale.current): String =
        Instant.ofEpochMilli(epochMillis.toLong()).atZone(zone)
            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale))

    /** « octobre 2026 » — `Membre depuis %@`. */
    fun monthYear(epochMillis: Double, locale: Locale = TextLocale.current): String =
        Instant.ofEpochMilli(epochMillis.toLong()).atZone(zone).toLocalDate()
            .format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))

    /** « 28 novembre », "November 28" or "28 November": in the order the locale's long date gives. */
    fun dayAndMonth(date: LocalDate, locale: Locale = TextLocale.current): String {
        val longPattern: String =
            DateTimeFormatterBuilder.getLocalizedDateTimePattern(FormatStyle.LONG, null, IsoChronology.INSTANCE, locale)
        val monthFirst: Boolean = longPattern.indexOf('M') < longPattern.indexOf('d')
        return date.format(DateTimeFormatter.ofPattern(if (monthFirst) "MMMM d" else "d MMMM", locale))
    }

    /** « novembre ». */
    fun month(date: LocalDate, locale: Locale = TextLocale.current): String =
        date.format(DateTimeFormatter.ofPattern("MMMM", locale))

    /** A Wikidata date (`1952-03-11`, `1952-03`, `1952`) as a long date, or the raw value when it is partial. */
    fun wikidataDate(value: String?, locale: Locale = TextLocale.current): String? {
        if (value.isNullOrBlank()) return null
        return runCatching { longDate(LocalDate.parse(value.take(10)), locale) }.getOrElse { value.take(4) }
    }

    private fun longDate(date: LocalDate, locale: Locale): String =
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))
}
