package studio.lunabee.nouveaurecit.ui.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** `LocalSearchMatchesTests`: the one rule behind every section — a blank query, and the cap. */
class LocalSearchMatchesTest {
    private val names: List<String> = listOf("Anne", "Bea", "Carl", "Dora")

    private fun matching(query: String, limit: Int, found: List<String> = names): LocalSearchMatches<String> =
        LocalSearchMatches.matching(query, limit) { found }

    @Test
    fun shows_three_of_four_counts_four_and_is_capped() {
        val matches: LocalSearchMatches<String> = matching("a", InventorySearchRanking.DISPLAY_LIMIT)
        assertEquals(listOf("Anne", "Bea", "Carl"), matches.items)
        assertEquals(4, matches.totalCount)
        assertTrue(matches.isCapped)
    }

    @Test
    fun shows_exactly_three_without_being_capped() {
        val matches: LocalSearchMatches<String> = matching("a", InventorySearchRanking.DISPLAY_LIMIT, names.take(3))
        assertEquals(3, matches.items.size)
        assertEquals(3, matches.totalCount)
        assertFalse(matches.isCapped)
    }

    @Test
    fun shows_every_match_without_a_limit() {
        val matches: LocalSearchMatches<String> = matching("a", InventorySearchRanking.NO_LIMIT)
        assertEquals(names, matches.items)
        assertFalse(matches.isCapped)
    }

    @Test
    fun hands_the_trimmed_and_folded_query_to_the_matching() {
        var received: String? = null
        LocalSearchMatches.matching("  BÉL \n", InventorySearchRanking.DISPLAY_LIMIT) { text ->
            received = text
            names
        }
        assertEquals("bel", received)
    }

    @Test
    fun a_blank_query_asks_for_nothing() {
        for (query in listOf("", "   ", "\n")) {
            var asked = false
            val matches: LocalSearchMatches<String> = LocalSearchMatches.matching(query, InventorySearchRanking.DISPLAY_LIMIT) {
                asked = true
                names
            }
            assertFalse(asked)
            assertEquals(LocalSearchMatches<String>(), matches)
        }
    }

    @Test
    fun turning_the_matches_into_rows_keeps_the_count() {
        val rows: LocalSearchMatches<Int> = matching("a", InventorySearchRanking.DISPLAY_LIMIT).map(String::length)
        assertEquals(LocalSearchMatches(listOf(4, 3, 4), totalCount = 4), rows)
    }
}
