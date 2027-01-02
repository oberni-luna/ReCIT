package studio.lunabee.nouveaurecit.data.transactions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.TransactionEntity
import studio.lunabee.nouveaurecit.data.db.TransactionRow
import studio.lunabee.nouveaurecit.data.model.TransactionType

/** `TransactionSectionsTests`, and who has read what. */
class TransactionSectionsTest {
    private fun sections(vararg transactions: TransactionEntity, with: String? = null): TransactionSections =
        TransactionSections(transactions.map { transactionRow(it) }, with)

    private fun ids(rows: List<TransactionRow>): List<String> = rows.map { it.transaction.id }

    private val theirs: TransactionEntity = transactionEntity("theirs", ownerId = "camille", requesterId = "me")
    private val mine: TransactionEntity = transactionEntity("mine", ownerId = "me", requesterId = "camille")
    private val other: TransactionEntity = transactionEntity("other", ownerId = "sacha", requesterId = "me", state = TransactionState.Returned)

    @Test
    fun keeps_the_transactions_with_that_reader_whoever_owns_the_copy() {
        val shared: TransactionSections = sections(theirs, mine, other, with = "camille")
        assertEquals(2, shared.count)
        assertEquals(setOf("theirs", "mine"), ids(shared.current).toSet())
    }

    @Test
    fun keeps_them_all_without_a_reader_and_none_with_a_stranger() {
        assertEquals(3, sections(theirs, mine, other).count)
        assertTrue(sections(theirs, mine, with = "lou").isEmpty)
    }

    @Test
    fun splits_ongoing_from_finished_each_by_its_last_action() {
        val all: TransactionSections = sections(
            transactionEntity("old", state = TransactionState.Accepted, lastActionAt = 10.0),
            transactionEntity("new", state = TransactionState.Requested, lastActionAt = 30.0),
            transactionEntity("middle", state = TransactionState.Confirmed, lastActionAt = 20.0),
            transactionEntity("long ago", state = TransactionState.Declined, lastActionAt = 5.0),
            transactionEntity("lately", state = TransactionState.Cancelled, lastActionAt = 40.0),
            transactionEntity("returned", state = TransactionState.Returned, lastActionAt = 15.0),
        )
        assertEquals(listOf("new", "middle", "old"), ids(all.current))
        assertEquals(listOf("lately", "returned", "long ago"), ids(all.finished))
    }

    @Test
    fun once_received_a_gift_or_a_sale_is_finished_and_a_loan_is_not() {
        val all: TransactionSections = sections(
            transactionEntity("loan", type = TransactionType.Lending, state = TransactionState.Confirmed),
            transactionEntity("gift", type = TransactionType.Giving, state = TransactionState.Confirmed, lastActionAt = 2.0),
            transactionEntity("sale", type = TransactionType.Selling, state = TransactionState.Confirmed, lastActionAt = 1.0),
        )
        assertEquals(listOf("loan"), ids(all.current))
        assertEquals(listOf("gift", "sale"), ids(all.finished))
    }

    @Test
    fun a_transaction_is_unread_while_my_sides_flag_is_false() {
        val asked: TransactionEntity = transactionEntity(isReadByRequester = false, isReadByOwner = true)
        val lent: TransactionEntity = transactionEntity(ownerId = "me", requesterId = "camille", isReadByOwner = false, isReadByRequester = true)
        assertFalse(asked.isRead("me"))
        assertTrue(asked.isRead("camille"))
        assertFalse(lent.isRead("me"))
        assertTrue(sections(asked).hasUnread("me"))
        assertFalse(sections(asked).hasUnread("camille"))
    }

    @Test
    fun a_request_just_sent_is_read_by_me_and_not_by_the_owner() {
        val sent: TransactionEntity = transactionEntity(isReadByRequester = true, isReadByOwner = false)
        assertFalse(sections(sent).hasUnread("me"))
        assertFalse(sent.isRead("camille"))
    }

    @Test
    fun nothing_waits_for_someone_who_is_on_neither_side() {
        assertTrue(transactionEntity(isReadByRequester = false, isReadByOwner = false).isRead(null))
    }
}
