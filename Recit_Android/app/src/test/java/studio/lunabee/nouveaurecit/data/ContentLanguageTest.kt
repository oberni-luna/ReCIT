package studio.lunabee.nouveaurecit.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.util.Locale

/** `ContentLanguageTests`: the phone's language, reduced to the bare code inventaire.io's `lang` takes. */
class ContentLanguageTest {
    @get:Rule
    val phone: PhoneLocaleRule = PhoneLocaleRule(Locale.forLanguageTag("pt-BR"))

    @Test
    fun aRegionOrAScriptIsDroppedAndTheLanguageKept() {
        assertEquals("en", ContentLanguage.code(Locale.forLanguageTag("en-FR")))
        assertEquals("pt", ContentLanguage.code(Locale.forLanguageTag("pt-BR")))
        assertEquals("zh", ContentLanguage.code(Locale.forLanguageTag("zh-Hant-TW")))
        assertEquals("fr", ContentLanguage.code(Locale.FRENCH))
    }

    @Test
    fun hebrewIsNamedByItsCurrentCode() {
        assertEquals("he", ContentLanguage.code(Locale.forLanguageTag("he-IL")))
    }

    @Test
    fun noLanguageIsNoCode() {
        assertNull(ContentLanguage.code(null))
        assertNull(ContentLanguage.code(Locale.ROOT))
    }

    @Test
    fun thePhonesLanguageIsTheOneAskedForAndFrenchWithoutOne() {
        assertEquals("pt", ContentLanguage.preferred)
        Locale.setDefault(Locale.ROOT)
        assertEquals("fr", ContentLanguage.preferred)
    }
}
