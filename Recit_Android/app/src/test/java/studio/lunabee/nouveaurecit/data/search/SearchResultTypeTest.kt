package studio.lunabee.nouveaurecit.data.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import studio.lunabee.nouveaurecit.data.SearchResult

/** `SearchModelTests`' server-value cases: `/api/search` answers with singular types since December 2026. */
class SearchResultTypeTest {
    @Test
    fun the_singular_types_inventaire_now_answers_are_read() {
        assertEquals(SearchResult.Type.Works, SearchResult.Type.from("work"))
        assertEquals(SearchResult.Type.Humans, SearchResult.Type.from("human"))
        assertEquals(SearchResult.Type.Editions, SearchResult.Type.from("edition"))
    }

    @Test
    fun the_plurals_are_still_read() {
        assertEquals(SearchResult.Type.Works, SearchResult.Type.from("works"))
        assertEquals(SearchResult.Type.Humans, SearchResult.Type.from("humans"))
        assertEquals(SearchResult.Type.Editions, SearchResult.Type.from("editions"))
    }

    @Test
    fun the_request_still_sends_the_plurals() {
        assertEquals("works|humans", listOf(SearchResult.Type.Works, SearchResult.Type.Humans).joinToString("|") { it.raw })
    }

    @Test
    fun a_type_the_app_does_not_show_is_dropped() {
        assertNull(SearchResult.Type.from("serie"))
        assertNull(SearchResult.Type.from("collection"))
    }
}
