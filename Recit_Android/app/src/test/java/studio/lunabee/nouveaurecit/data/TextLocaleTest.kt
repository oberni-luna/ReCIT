package studio.lunabee.nouveaurecit.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/** The locale of the app's own words: the phone's in French and English, French in any other language. */
class TextLocaleTest {
    @Test
    fun aTranslatedLanguageKeepsThePhonesRegion() {
        assertEquals(Locale.UK, TextLocale.of(Locale.UK))
        assertEquals(Locale.CANADA_FRENCH, TextLocale.of(Locale.CANADA_FRENCH))
    }

    @Test
    fun anyOtherLanguageIsFrench() {
        assertEquals(Locale.FRENCH, TextLocale.of(Locale.JAPAN))
        assertEquals(Locale.FRENCH, TextLocale.of(Locale.ROOT))
    }
}
