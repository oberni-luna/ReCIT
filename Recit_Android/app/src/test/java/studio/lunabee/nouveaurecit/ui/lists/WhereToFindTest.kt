package studio.lunabee.nouveaurecit.ui.lists

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import studio.lunabee.nouveaurecit.data.inventory.WorkCopies
import studio.lunabee.nouveaurecit.data.inventory.itemRow
import studio.lunabee.nouveaurecit.data.model.EntityListType

/** When « Où trouver ce livre ? » shows, and whose copies it holds. */
class WhereToFindTest {
    private val row: ListElementRowModel = ListElementRowModel(
        uri = "wd:Q1",
        title = "Petit pays",
        subtitle = null,
        image = null,
        comment = "",
        authors = "Gaël Faye, Anne",
        firstAuthor = "Gaël Faye",
    )

    private fun copiesOf(workUri: String): WorkCopies = WorkCopies(workUri, listOf(itemRow()), "me")

    @Test
    fun aListOfAuthorsHasNoSection() {
        assertNull(WhereToFind.of(EntityListType.Author, row, copiesOf("wd:Q1")))
    }

    @Test
    fun theCopiesOfAnotherWorkAreNotShown() {
        assertEquals(WhereToFind("wd:Q1", "Petit pays", "Gaël Faye", copies = null), WhereToFind.of(EntityListType.Work, row, copiesOf("wd:Q2")))
    }

    @Test
    fun theCopiesOfTheSelectedWorkAreKept() {
        assertEquals(WhereToFind("wd:Q1", "Petit pays", "Gaël Faye", copiesOf("wd:Q1")), WhereToFind.of(EntityListType.Work, row, copiesOf("wd:Q1")))
    }
}
