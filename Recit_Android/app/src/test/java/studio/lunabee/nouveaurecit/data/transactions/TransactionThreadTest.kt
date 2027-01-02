package studio.lunabee.nouveaurecit.data.transactions

import org.junit.Assert.assertEquals
import org.junit.Test
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.db.TransactionMessageEntity
import studio.lunabee.nouveaurecit.data.db.TransactionRow
import studio.lunabee.nouveaurecit.data.model.TransactionType

/** What an Échange's row and thread say, from either side. */
class TransactionThreadTest {
    @Test
    fun the_thread_mixes_steps_and_messages_the_oldest_first() {
        val transaction = transactionEntity().copy(
            actions = listOf(TransactionAction(TransactionState.Requested, 10.0), TransactionAction(TransactionState.Accepted, 30.0)),
        )
        val row: TransactionRow = transactionRow(
            transaction,
            messages = listOf(
                TransactionMessageEntity("m2", "t1", userId = "camille", text = "Oui", created = 40.0),
                TransactionMessageEntity("m1", "t1", userId = "me", text = "Je peux ?", created = 20.0),
            ),
        )

        val thread: List<TransactionThreadEntry> = TransactionThreadEntry.of(row)

        assertEquals(listOf("step:0", "m1", "step:1", "m2"), thread.map { it.id })
        assertEquals(listOf("me", "camille"), thread.filterIsInstance<TransactionThreadEntry.Message>().map { it.author?.id })
    }

    @Test
    fun the_row_names_the_other_reader() {
        val asked: TransactionRow = transactionRow(transactionEntity())
        assertEquals(TransactionDescription(R.string.transaction_desc_requester_lending, "camille"), TransactionDescription.of(asked, "me"))
        assertEquals(TransactionDescription(R.string.transaction_desc_owner_lending, "me"), TransactionDescription.of(asked, "camille"))
        val gift: TransactionRow = transactionRow(transactionEntity(type = TransactionType.Giving))
        assertEquals(TransactionDescription(R.string.transaction_desc_owner_giving, "me"), TransactionDescription.of(gift, "camille"))
    }

    @Test
    fun a_confirmation_told_to_the_owner_names_the_requester() {
        assertEquals(
            TransactionDescription(R.string.transaction_log_owner_confirmed, "camille"),
            TransactionDescription.of(TransactionState.Confirmed, TransactionRole.Owner, "camille"),
        )
        assertEquals(
            TransactionDescription(R.string.transaction_log_requester_confirmed),
            TransactionDescription.of(TransactionState.Confirmed, TransactionRole.Requester, "camille"),
        )
    }

    @Test
    fun a_copy_gone_from_the_store_leaves_the_servers_snapshot() {
        val row: TransactionRow = transactionRow(transactionEntity().copy(bookTitle = "Dune", bookImage = "https://inventaire.io/img/entities/abc"))
        assertEquals("Dune", row.bookTitle)
        assertEquals("https://inventaire.io/img/entities/abc", row.bookImage)
    }
}
