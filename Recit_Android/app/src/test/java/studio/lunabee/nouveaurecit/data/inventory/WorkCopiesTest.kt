package studio.lunabee.nouveaurecit.data.inventory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.ItemRow

/** Which copies of a work « Où trouver ce livre ? » lists, and in what order. */
class WorkCopiesTest {
    private fun friendsIds(vararg copies: ItemRow, myUserId: String? = "me"): List<String> =
        WorkCopies("wd:Q1", copies.toList(), myUserId).friendsCopies.map { it.item.id }

    @Test
    fun mineIsLeftOut() {
        assertEquals(listOf("a"), friendsIds(itemRow("m", ownerId = "me"), itemRow("a")))
    }

    @Test
    fun aCopyWithoutAnOwnerIsLeftOut() {
        assertEquals(listOf("a"), friendsIds(itemRow("x", ownerId = "ghost", ownerName = null), itemRow("a")))
    }

    @Test
    fun theyAreSortedByPseudoWhateverItsCaseOrAccents() {
        val copies: Array<ItemRow> = arrayOf(
            itemRow("1", ownerId = "z", ownerName = "Zoé"),
            itemRow("2", ownerId = "e", ownerName = "Élodie"),
            itemRow("3", ownerId = "b", ownerName = "bruno"),
            itemRow("4", ownerId = "a", ownerName = "Anne"),
        )
        assertEquals(listOf("4", "3", "2", "1"), friendsIds(*copies))
    }

    @Test
    fun theCopiesOfOneFriendAreSortedByIdEachOnce() {
        assertEquals(listOf("a1", "a2"), friendsIds(itemRow("a2", editionUri = "isbn:2"), itemRow("a1"), itemRow("a2", editionUri = "isbn:2")))
    }

    @Test
    fun theRuleCountsMyOwnCopies() {
        val copies = WorkCopies("wd:Q1", listOf(itemRow("m", ownerId = "me"), itemRow("a"), itemRow("b", editionUri = "isbn:2")), "me")
        assertFalse(copies.requestRule.isRequestOffered("isbn:1"))
        assertTrue(copies.requestRule.isRequestOffered("isbn:2"))
    }
}
