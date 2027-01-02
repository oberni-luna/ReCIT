package studio.lunabee.nouveaurecit.data.donation

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

/** `DonationPriceTests`: the country's currency, and no cents when there are none. */
class DonationPriceTest {
    /** French separates the amount from the sign with a no-break space, narrow or not. */
    private fun label(micros: Long, currency: String, locale: Locale): String =
        DonationPrice(micros, currency).label(locale).replace('\u202F', ' ').replace('\u00A0', ' ')

    @Test
    fun aWholeAmountLosesItsCents() {
        assertEquals("5 €", label(5_000_000, "EUR", Locale.FRANCE))
        assertEquals("$10", label(10_000_000, "USD", Locale.US))
    }

    @Test
    fun anAmountWithCentsKeepsBothDigits() {
        assertEquals("4,99 €", label(4_990_000, "EUR", Locale.FRANCE))
        assertEquals("$2.50", label(2_500_000, "USD", Locale.US))
    }

    @Test
    fun theCurrencyIsTheStoresWhateverThePhonesLanguage() {
        assertEquals("€4.99", label(4_990_000, "EUR", Locale.US))
    }

    @Test
    fun aRegionWhoseCurrencyHasNoCentsKeepsThoseOfTheStores() {
        assertEquals("4,99 €", label(4_990_000, "EUR", Locale.forLanguageTag("fr-SN")))
        assertEquals("€4.99", label(4_990_000, "EUR", Locale.forLanguageTag("ja-JP")))
        assertEquals("5 €", label(5_000_000, "EUR", Locale.forLanguageTag("fr-SN")))
    }

    @Test
    fun aCurrencyWithoutCentsGetsNone() {
        assertEquals("¥500", label(500_000_000, "JPY", Locale.US))
        assertEquals("$5", label(5_000_000, "USD", Locale.US))
    }
}
