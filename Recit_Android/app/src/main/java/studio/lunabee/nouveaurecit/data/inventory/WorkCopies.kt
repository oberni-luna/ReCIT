package studio.lunabee.nouveaurecit.data.inventory

import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.data.transactions.TransactionRequestRule
import java.text.Collator

/**
 * The copies of one work the store holds, in any edition, as `ListWhereToFindSection` reads them. They
 * carry [workUri], so the copies of a book just left are never shown under the next one.
 */
data class WorkCopies(val workUri: String, private val copies: List<ItemRow>, private val myUserId: String?) {
    /** The copies that are not mine and whose owner is known, by the owner's name, then by id. */
    val friendsCopies: List<ItemRow> = copies
        .filter { it.item.ownerId != myUserId && it.owner != null }
        .distinctBy { it.item.id }
        .sortedWith(compareBy<ItemRow, String>(Collator.getInstance()) { it.owner?.username.orEmpty() }.thenBy { it.item.id })

    /** Which of [friendsCopies] may be asked for. */
    val requestRule: TransactionRequestRule = TransactionRequestRule(copies, myUserId)
}
