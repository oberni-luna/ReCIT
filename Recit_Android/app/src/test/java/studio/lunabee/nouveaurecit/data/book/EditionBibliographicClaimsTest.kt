package studio.lunabee.nouveaurecit.data.book

import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.EditionEntity
import studio.lunabee.nouveaurecit.data.model.Merges
import studio.lunabee.nouveaurecit.network.dto.EntityResultDto

/** `EditionBibliographicClaimsTests`: read off the claims, compared in one ISBN form, never emptied by a sparse answer. */
class EditionBibliographicClaimsTest {
    private fun dto(uri: String = "inv:E1", invId: String? = "E1", vararg claims: Pair<String, String>): EntityResultDto =
        EntityResultDto(uri = uri, invId = invId, claims = claims.associate { (property, value) -> property to listOf(JsonPrimitive(value)) })

    private val full: EntityResultDto = dto(
        "inv:E1",
        "E1",
        "wdt:P212" to "978-2-07-036822-8",
        "wdt:P957" to "2-07-036822-X",
        "wdt:P123" to "wd:G",
        "wdt:P195" to "wd:F",
        "wdt:P577" to "1998-03-01",
        "wdt:P1889" to "inv:E2",
    )

    @Test
    fun the_isbn_10_is_read_only_without_an_isbn_13() {
        assertEquals("978-2-07-036822-8", EditionBibliographicClaims.of(full).isbn)
        assertEquals("2-07-036822-X", EditionBibliographicClaims.of(dto(claims = arrayOf("wdt:P957" to "2-07-036822-X"))).isbn)
        assertNull(EditionBibliographicClaims.of(dto()).isbn)
    }

    @Test
    fun a_year_is_the_dates_first_component() {
        assertEquals(listOf("1995", "1995", "1995"), listOf("1995", "1995-03", "1995-03-01").map(EditionBibliographicClaims::year))
        assertEquals(listOf(null, null, null), listOf(null, "", "-44").map(EditionBibliographicClaims::year))
    }

    @Test
    fun an_isbn_is_compared_as_thirteen_digits() {
        assertEquals("9782070368228", IsbnNormalization.normalized("978 2-07-036822-8"))
        assertEquals("9782070368228", IsbnNormalization.normalized("2-07-036822-x"))
        assertEquals(listOf(null, null, null, null), listOf(null, "", "12345", "X-07-036822-8").map(IsbnNormalization::normalized))
    }

    @Test
    fun an_entity_fills_the_edition_and_a_sparse_answer_empties_nothing() {
        val edition: EditionEntity = Merges.edition(null, full).copy(publisherName = "Gallimard", collectionName = "Folio")
        assertEquals("inv:E1", edition.invUri)
        assertEquals(listOf("inv:E2"), edition.differentFromUris)
        assertEquals("1998", edition.publicationYear)
        assertEquals(edition, Merges.edition(edition, dto(invId = null)))
        assertEquals(edition, Merges.edition(edition, full))
    }

    @Test
    fun a_publisher_that_changes_forgets_the_old_ones_name() {
        val edition: EditionEntity = Merges.edition(null, full).copy(publisherName = "Gallimard", collectionName = "Folio")
        val moved: EditionEntity = Merges.edition(edition, dto(claims = arrayOf("wdt:P123" to "wd:P", "wdt:P195" to "wd:F")))
        assertEquals("wd:P", moved.publisherUri)
        assertNull(moved.publisherName)
        assertEquals("Folio", moved.collectionName)
    }

    @Test
    fun a_claim_removed_on_the_server_empties_its_column() {
        val edition: EditionEntity = Merges.edition(null, full).copy(publisherName = "Gallimard", collectionName = "Folio")
        val stripped: EditionEntity = Merges.edition(edition, dto(claims = arrayOf("wdt:P629" to "wd:W1")))
        assertEquals(
            edition.copy(
                isbn = null,
                publisherUri = null,
                publisherName = null,
                collectionUri = null,
                collectionName = null,
                publicationDate = null,
            ),
            stripped,
        )
    }

    @Test
    fun a_wikidata_edition_has_no_inv_uri() {
        assertNull(Merges.edition(null, dto("wd:Q1", "abc")).invUri)
    }

    @Test
    fun the_editions_held_are_trusted_for_a_day() {
        val day: Long = 24 * 60 * 60 * 1_000L
        assertTrue(EditionsFreshness.isStale(null, now = day))
        assertFalse(EditionsFreshness.isStale(0, now = day))
        assertTrue(EditionsFreshness.isStale(0, now = day + 1))
    }
}
