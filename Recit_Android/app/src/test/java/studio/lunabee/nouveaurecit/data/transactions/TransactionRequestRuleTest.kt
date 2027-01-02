package studio.lunabee.nouveaurecit.data.transactions

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.data.inventory.itemRow

/** Port of `TransactionRequestRule`'s cases: asking for a book is not offered for the edition I own. */
class TransactionRequestRuleTest {
    private val copies: List<ItemRow> = listOf(
        itemRow("mine", ownerId = "me", editionUri = "isbn:1"),
        itemRow("same", ownerId = "anne", editionUri = "isbn:1"),
        itemRow("other", ownerId = "anne", editionUri = "isbn:2"),
    )

    @Test
    fun theEditionIOwnIsNotOffered() {
        assertFalse(TransactionRequestRule(copies, "me").isRequestOffered("isbn:1"))
    }

    @Test
    fun anotherEditionOfTheWorkIsOffered() {
        assertTrue(TransactionRequestRule(copies, "me").isRequestOffered("isbn:2"))
    }

    @Test
    fun everyEditionIsOfferedWhileIAmUnknown() {
        assertTrue(TransactionRequestRule(copies, null).isRequestOffered("isbn:1"))
    }
}
