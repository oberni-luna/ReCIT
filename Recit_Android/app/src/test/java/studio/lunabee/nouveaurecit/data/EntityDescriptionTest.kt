package studio.lunabee.nouveaurecit.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import studio.lunabee.nouveaurecit.data.model.EntityDescription

/** `EntityDescriptionTests`: the phone's language, then French, then English, then whatever the server had. */
class EntityDescriptionTest {
    private val hugo: Map<String, String> = mapOf(
        "fr" to "romancier, poète, dramaturge, dessinateur et politicien français (1802–1885)",
        "en" to "French novelist, poet, dramatist and politician (1802–1885)",
    )

    @Test
    fun the_phones_language_comes_first() {
        assertEquals(hugo["en"], EntityDescription.resolve(hugo, "en"))
        assertEquals(hugo["fr"], EntityDescription.resolve(hugo, "fr"))
    }

    @Test
    fun without_the_phones_language_french_comes_first_then_english() {
        assertEquals(hugo["fr"], EntityDescription.resolve(hugo, "ja"))
        assertEquals("novel", EntityDescription.resolve(mapOf("en" to "novel", "de" to "Roman"), "ja"))
    }

    @Test
    fun the_language_the_server_fell_back_to_is_read_when_it_is_the_only_one() {
        // The shape of `wd:Q3205794` asked for in Japanese, verified against production on 2026-10-30.
        assertEquals("stripalbum uit onbekende serie", EntityDescription.resolve(mapOf("nl" to "stripalbum uit onbekende serie"), "ja"))
        assertEquals("Album", EntityDescription.resolve(mapOf("nl" to "album", "de" to "Album"), "ja"))
    }

    @Test
    fun an_empty_description_is_not_one_and_none_at_all_is_null() {
        assertEquals("roman", EntityDescription.resolve(mapOf("en" to "", "fr" to "roman"), "en"))
        assertNull(EntityDescription.resolve(mapOf("en" to ""), "en"))
        assertNull(EntityDescription.resolve(emptyMap(), "en"))
        assertNull(EntityDescription.resolve(null, "en"))
    }
}
