package studio.lunabee.nouveaurecit.data.duplicates

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.data.book.IsbnNormalization
import studio.lunabee.nouveaurecit.data.duplicates.EditionDuplicateReason.Probable
import studio.lunabee.nouveaurecit.data.duplicates.EditionDuplicateReason.SameIsbn

/** `EditionDuplicateDetectorTests`: which editions of one work « Éditions » shows as duplicates. */
class EditionDuplicateDetectorTest {
    private val isbn: String = "978-2-07-036822-8"
    private val otherIsbn: String = "978-0-19-853453-2"

    private fun inv(
        id: String,
        isbn: String? = null,
        publisher: String? = null,
        year: String? = null,
        differentFrom: Set<String> = emptySet(),
        reported: Set<String> = emptySet(),
    ): EditionFacts = EditionFacts(
        uri = "inv:$id",
        mergeUri = "inv:$id",
        isbn = IsbnNormalization.normalized(isbn),
        publisherUri = publisher,
        year = year,
        differentFrom = differentFrom,
        reportedMergeTargets = reported,
    )

    private fun wd(id: String, isbn: String? = null): EditionFacts =
        EditionFacts(uri = "wd:$id", mergeUri = null, isbn = IsbnNormalization.normalized(isbn))

    private fun detect(vararg editions: EditionFacts): EditionDuplicates = EditionDuplicateDetector.detect(editions.toList())

    private fun EditionDuplicatePair.holds(uri: String): Boolean = editions.any { it.uri == uri }

    @Test
    fun two_editions_with_the_same_isbn() {
        val result: EditionDuplicates = detect(inv("A", isbn), inv("B", "9782070368228"))
        assertEquals(listOf(SameIsbn), result.pairs.map { it.reason })
        assertEquals(mapOf("inv:A" to EditionDuplicateTag.SameIsbn, "inv:B" to EditionDuplicateTag.SameIsbn), result.tags)
    }

    @Test
    fun an_isbn_10_and_its_isbn_13_are_the_same() {
        assertEquals(listOf(SameIsbn), detect(inv("A", "2-07-036822-X"), inv("B", isbn)).pairs.map { it.reason })
    }

    @Test
    fun without_an_isbn_on_one_side_or_both_the_same_publisher_and_year_are_probable() {
        val oneSide: EditionDuplicates = detect(inv("A", isbn, "wd:G", "1998"), inv("B", null, "wd:G", "1998"))
        assertEquals(listOf(Probable), oneSide.pairs.map { it.reason })
        assertEquals(mapOf("inv:A" to EditionDuplicateTag.Probable, "inv:B" to EditionDuplicateTag.Probable), oneSide.tags)
        assertEquals(listOf(Probable), detect(inv("A", null, "wd:G", "1998"), inv("B", null, "wd:G", "1998")).pairs.map { it.reason })
    }

    @Test
    fun another_publisher_another_year_or_neither_known_is_no_duplicate() {
        assertEquals(EditionDuplicates.None, detect(inv("A", null, "wd:G", "1998"), inv("B", null, "wd:P", "1998")))
        assertEquals(EditionDuplicates.None, detect(inv("A", null, "wd:G", "1998"), inv("B", null, "wd:G", "1999")))
        assertEquals(EditionDuplicates.None, detect(inv("A", null, null, "1998"), inv("B", null, null, "1998")))
        assertEquals(EditionDuplicates.None, detect(inv("A", null, "wd:G"), inv("B", null, "wd:G")))
    }

    @Test
    fun two_different_isbns_never_make_a_duplicate() {
        assertEquals(EditionDuplicates.None, detect(inv("A", isbn, "wd:G", "1998"), inv("B", otherIsbn, "wd:G", "1998")))
    }

    @Test
    fun one_of_the_two_must_be_mergeable() {
        assertEquals(EditionDuplicates.None, detect(wd("Q1", isbn), wd("Q2", isbn)))
        assertEquals(1, detect(wd("Q1", isbn), inv("A", isbn)).pairs.size)
    }

    @Test
    fun a_pair_declared_different_either_way_is_not_proposed() {
        assertEquals(EditionDuplicates.None, detect(inv("A", isbn, differentFrom = setOf("inv:B")), inv("B", isbn)))
        assertEquals(EditionDuplicates.None, detect(inv("A", isbn), inv("B", isbn, differentFrom = setOf("inv:A"))))
        assertEquals(EditionDuplicates.None, detect(inv("A", isbn, differentFrom = setOf("wd:Q1")), wd("Q1", isbn)))
    }

    @Test
    fun a_pair_with_an_open_merge_task_is_reported_and_not_proposed() {
        val result: EditionDuplicates = detect(inv("A", isbn, reported = setOf("wd:Q1")), wd("Q1", isbn))
        assertTrue(result.pairs.isEmpty())
        assertEquals(mapOf("inv:A" to EditionDuplicateTag.Reported, "wd:Q1" to EditionDuplicateTag.Reported), result.tags)
    }

    @Test
    fun three_editions_with_one_isbn_are_two_pairs() {
        val result: EditionDuplicates = detect(inv("A", isbn), inv("B", isbn), inv("C", isbn))
        assertEquals(2, result.pairs.size)
        assertEquals(setOf("inv:A", "inv:B", "inv:C"), result.pairs.flatMap { it.editions }.map { it.uri }.toSet())
    }

    @Test
    fun an_edition_between_two_different_isbns_never_pairs_those_two() {
        val result: EditionDuplicates =
            detect(inv("A", isbn, "wd:G", "1998"), inv("B", null, "wd:G", "1998"), inv("C", otherIsbn, "wd:G", "1998"))
        assertEquals(2, result.pairs.size)
        assertTrue(result.pairs.all { it.holds("inv:B") })
    }

    @Test
    fun the_same_isbn_comes_first_and_wins_on_a_shared_edition() {
        val result: EditionDuplicates = detect(inv("A", isbn, "wd:G", "1998"), inv("B", isbn), inv("C", null, "wd:G", "1998"))
        assertEquals(listOf(SameIsbn, Probable), result.pairs.map { it.reason })
        assertEquals(EditionDuplicateTag.SameIsbn, result.tags["inv:A"])
        assertEquals(EditionDuplicateTag.Probable, result.tags["inv:C"])
    }

    @Test
    fun the_signature_does_not_depend_on_the_order_the_editions_come_in() {
        assertEquals(detect(inv("A", isbn), inv("B", isbn)).signature, detect(inv("B", isbn), inv("A", isbn)).signature)
        assertEquals("", EditionDuplicates.None.signature)
    }

    @Test
    fun thousands_of_editions_are_compared_by_group_not_pair_by_pair() {
        fun isbnOf(index: Int): String = "978${1_000_000_000 + index}"
        val editions: List<EditionFacts> = List(8_000) { inv("$it", isbnOf(it), "wd:P${it % 40}", "${1900 + it % 100}") } +
            inv("same", isbnOf(42)) +
            inv("probable", null, "wd:P7", "1907") +
            inv("reported", isbnOf(99), reported = setOf("inv:99"))

        val result: EditionDuplicates = EditionDuplicateDetector.detect(editions)

        assertEquals(1, result.count(SameIsbn))
        assertEquals(40, result.count(Probable))
        assertTrue(result.pairs.all { it.reason == SameIsbn || it.holds("inv:probable") })
        assertEquals(EditionDuplicateTag.SameIsbn, result.tags["inv:42"])
        assertEquals(EditionDuplicateTag.Probable, result.tags["inv:probable"])
        assertEquals(EditionDuplicateTag.Reported, result.tags["inv:99"])
        assertEquals(EditionDuplicateTag.Reported, result.tags["inv:reported"])
    }
}
