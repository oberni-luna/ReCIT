package studio.lunabee.nouveaurecit.data.duplicates

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import studio.lunabee.nouveaurecit.data.duplicates.EditionComparison.Property
import studio.lunabee.nouveaurecit.data.duplicates.EditionComparison.Row
import studio.lunabee.nouveaurecit.data.duplicates.EditionComparison.Side
import studio.lunabee.nouveaurecit.data.duplicates.EditionComparison.Value

/** `EditionComparisonTests`. */
class EditionComparisonTest {
    @Test
    fun what_differs_is_listed_with_both_values_and_the_rest_is_the_same() {
        val comparison: EditionComparison = EditionComparison.of(
            Side("Tome 1", "978-2-07-036822-8", "Gallimard", pages = 542, hasCover = true, language = "fr", workUris = setOf("wd:W1")),
            Side("Tome 1 bis", "2-07-036822-X", "Gallimard", hasCover = false, language = "fr", workUris = setOf("wd:W1")),
        )
        assertEquals(
            listOf(
                Row(Property.Title, Value.Text("Tome 1"), Value.Text("Tome 1 bis")),
                Row(Property.Pages, Value.Text("542"), null),
                Row(Property.Cover, Value.Cover(true), Value.Cover(false)),
            ),
            comparison.differences,
        )
        assertEquals(
            listOf(Property.Isbn, Property.Publisher, Property.PublicationDate, Property.Language, Property.Work),
            comparison.sameProperties,
        )
    }

    @Test
    fun a_value_one_edition_lacks_differs_from_the_others() {
        val comparison: EditionComparison = EditionComparison.of(Side("T", publicationDate = "1995"), Side("T"))
        assertEquals(listOf(Row(Property.PublicationDate, Value.Text("1995"), null)), comparison.differences)
    }

    @Test
    fun an_edition_gathering_another_work_is_not_of_the_same_work() {
        val comparison: EditionComparison =
            EditionComparison.of(Side("T", workUris = setOf("wd:W1")), Side("T", workUris = setOf("wd:W1", "wd:W2")))
        assertFalse(Property.Work in comparison.sameProperties)
        assertEquals(emptyList<Row>(), comparison.differences)
    }
}
