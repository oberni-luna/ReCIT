package studio.lunabee.nouveaurecit.ui.book

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.data.book.EditionLanguageFilter
import studio.lunabee.nouveaurecit.data.db.EditionEntity
import studio.lunabee.nouveaurecit.data.db.WorkEntity
import studio.lunabee.nouveaurecit.data.duplicates.EditionDuplicateTag

/** What « Éditions » lists: the order, the line under a title, the duplicates of the language shown, and the banner. */
class EditionListingTest {
    private fun edition(uri: String, title: String = "T", date: String? = null, lang: String? = null, isbn: String? = null): EditionEntity =
        EditionEntity(uri = uri, title = title, lang = lang, publicationDate = date, isbn = isbn)

    private val isbn: String = "978-2-07-033008-9"
    private val editions: List<EditionEntity> = listOf(
        edition("inv:fr1", date = "1990", lang = "fr", isbn = isbn),
        edition("inv:en1", date = "1980", lang = "en", isbn = isbn),
        edition("inv:fr2", date = "1970", lang = "fr"),
        edition("inv:none"),
    )

    @Test
    fun editions_are_listed_oldest_first_undated_last_then_by_title() {
        val listing: EditionListing = EditionListing.of(
            listOf(edition("inv:4", "Zola"), edition("inv:3", "B", "2020"), edition("inv:2", "B", "1995"), edition("inv:1", "A", "1995-03")),
            chosen = EditionLanguageFilter.All,
            phoneLanguage = null,
        )
        assertEquals(listOf("inv:1", "inv:2", "inv:3", "inv:4"), listing.rows.map { it.uri })
    }

    @Test
    fun the_duplicates_are_those_of_the_language_shown() {
        val french: EditionListing = EditionListing.of(editions, chosen = null, phoneLanguage = "fr")
        assertEquals(EditionLanguageFilter.Code("fr"), french.language)
        assertEquals(listOf("inv:fr2", "inv:fr1"), french.rows.map { it.uri })
        assertTrue(french.duplicates.pairs.isEmpty())
        assertEquals(4, french.total)

        val all: EditionListing = EditionListing.of(editions, chosen = EditionLanguageFilter.All, phoneLanguage = "fr")
        assertEquals(listOf("inv:en1|inv:fr1"), all.duplicates.pairs.map { it.id })
        assertEquals(EditionDuplicateTag.SameIsbn, all.rows.first { it.uri == "inv:fr1" }.tag)
        assertNull(all.rows.first { it.uri == "inv:fr2" }.tag)
    }

    @Test
    fun the_line_under_the_title_joins_what_is_known() {
        val bare: EditionEntity = edition("inv:1", date = "1998")
        assertNull(EditionListing.Row.of(edition("inv:1")).details)
        assertEquals("Gallimard · 1998", EditionListing.Row.of(bare.copy(publisherName = "Gallimard")).details)
        assertEquals(
            "Gallimard · Folio classique · 1998",
            EditionListing.Row.of(bare.copy(publisherName = "Gallimard", collectionName = "Folio classique")).details,
        )
    }

    @Test
    fun a_closed_banner_comes_back_when_the_pairs_change() {
        val all: EditionListing = EditionListing.of(editions, chosen = EditionLanguageFilter.All, phoneLanguage = null)
        val work: WorkEntity = WorkEntity(uri = "wd:W1", title = "W")
        val open = WorkUiState(work = work, duplicates = all.duplicates)
        assertTrue(open.showsDuplicates)

        val closed: WorkUiState = open.copy(work = work.copy(dismissedDuplicatesSignature = all.duplicates.signature))
        assertFalse(closed.showsDuplicates)

        val more: EditionListing = EditionListing.of(editions + edition("inv:fr3", isbn = isbn), EditionLanguageFilter.All, null)
        assertTrue(closed.copy(duplicates = more.duplicates).showsDuplicates)
        assertFalse(WorkUiState(work = work).showsDuplicates)
    }
}
