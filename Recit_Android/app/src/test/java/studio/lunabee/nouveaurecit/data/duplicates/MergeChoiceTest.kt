package studio.lunabee.nouveaurecit.data.duplicates

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.EditionEntity
import studio.lunabee.nouveaurecit.network.dto.EditionMergeRequest

/** Which edition of a pair is kept (`EditionDuplicateDetectorTests`), and where the review of the pairs stands. */
class MergeChoiceTest {
    private fun inv(id: String, completeness: Int): EditionFacts =
        EditionFacts(uri = "inv:$id", mergeUri = "inv:$id", completeness = completeness)

    private fun pair(first: EditionFacts, second: EditionFacts): EditionDuplicatePair =
        EditionDuplicatePair(first, second, EditionDuplicateReason.Probable)

    @Test
    fun a_wikidata_edition_is_always_kept() {
        val pair: EditionDuplicatePair = pair(inv("A", 7), EditionFacts(uri = "wd:Q1", mergeUri = null, completeness = 1))
        assertEquals("wd:Q1", MergeChoice.proposedKeep(pair).uri)
        assertFalse(MergeChoice.canKeep(pair.first, pair))
        assertEquals(EditionMergeRequest(from = "inv:A", to = "wd:Q1"), MergeChoice.request(pair.second, pair))
        assertNull(MergeChoice.request(pair.first, pair))
    }

    @Test
    fun the_more_complete_is_proposed_then_the_more_copies_then_the_uri() {
        val complete: EditionDuplicatePair = pair(inv("A", 2), inv("B", 5))
        val tied: EditionDuplicatePair = pair(inv("B", 3), inv("A", 3))
        assertEquals("inv:B", MergeChoice.proposedKeep(complete).uri)
        assertEquals("inv:B", MergeChoice.proposedKeep(tied, mapOf("inv:B" to 3, "inv:A" to 1)).uri)
        assertEquals("inv:A", MergeChoice.proposedKeep(tied).uri)
        assertTrue(MergeChoice.canKeep(complete.first, complete))
        assertEquals(EditionMergeRequest(from = "inv:B", to = "inv:A"), MergeChoice.request(complete.first, complete))
    }

    @Test
    fun an_edition_under_its_isbn_is_merged_from_its_inv_uri() {
        val facts: EditionFacts = EditionFacts.of(EditionEntity(uri = "isbn:9782070368228", title = "T", invUri = "inv:A"))
        assertEquals("inv:A", facts.mergeUri)
        assertEquals(setOf("isbn:9782070368228", "inv:A"), facts.uris)
        assertNull(EditionFacts.of(EditionEntity(uri = "wd:Q1", title = "T")).mergeUri)
    }

    @Test
    fun completeness_counts_one_point_per_datum() {
        val rich: EditionEntity = EditionEntity(
            uri = "inv:B",
            title = "T",
            subtitle = "S",
            lang = "fr",
            image = "https://x/y.jpg",
            numberOfPages = 542,
            isbn = "978-2-07-036822-8",
            publisherUri = "wd:G",
            publicationDate = "1998-03",
        )
        assertEquals(0, EditionFacts.of(EditionEntity(uri = "inv:A", title = "T")).completeness)
        assertEquals(7, EditionFacts.of(rich).completeness)
        assertEquals("9782070368228", EditionFacts.of(rich).isbn)
        assertEquals("1998", EditionFacts.of(rich).year)
    }

    @Test
    fun a_review_counts_the_pairs_answered_and_put_aside() {
        val pairs: List<EditionDuplicatePair> = listOf(pair(inv("A", 1), inv("B", 1)), pair(inv("C", 1), inv("D", 1)), pair(inv("E", 1), inv("F", 1)))
        val start = DuplicatesReviewProgress()
        assertEquals(1 to 3, start.position to start.total(pairs))

        val skipped: DuplicatesReviewProgress = start.copy(skipped = setOf(pairs[0].id))
        assertEquals(pairs[1], skipped.remaining(pairs).first())
        assertEquals(2 to 3, skipped.position to skipped.total(pairs))

        // Merged, the pair has left the detection too: it still counts.
        val merged: DuplicatesReviewProgress = skipped.copy(answered = setOf(pairs[1].id))
        assertEquals(3 to 3, merged.position to merged.total(pairs - pairs[1]))
        assertEquals(listOf(pairs[2]), merged.remaining(pairs - pairs[1]))
    }

    @Test
    fun the_summary_counts_what_was_merged_and_reported() {
        val summary: DuplicatesReviewSummary = listOf(MergeOutcome.Merged, MergeOutcome.Reported, MergeOutcome.Reported)
            .fold(DuplicatesReviewSummary()) { summary, outcome -> summary.recording(outcome) }
        assertEquals(DuplicatesReviewSummary(merged = 1, reported = 2), summary)
    }
}
