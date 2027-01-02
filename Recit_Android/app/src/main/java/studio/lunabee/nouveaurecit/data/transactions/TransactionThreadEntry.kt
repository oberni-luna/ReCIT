package studio.lunabee.nouveaurecit.data.transactions

import studio.lunabee.nouveaurecit.data.db.TransactionMessageEntity
import studio.lunabee.nouveaurecit.data.db.TransactionRow
import studio.lunabee.nouveaurecit.data.db.UserEntity

/** One line of an Échange's thread: a message and who wrote it, or a step it went through. */
sealed interface TransactionThreadEntry {
    val id: String
    val timestamp: Double

    data class Message(val message: TransactionMessageEntity, val author: UserEntity?) : TransactionThreadEntry {
        override val id: String get() = message.id
        override val timestamp: Double get() = message.created
    }

    data class Step(override val id: String, val action: TransactionAction) : TransactionThreadEntry {
        override val timestamp: Double get() = action.timestamp
    }

    companion object {
        /** `UserTransaction.getUIMessages(for:)`: the steps and the messages together, the oldest first. */
        fun of(row: TransactionRow): List<TransactionThreadEntry> {
            val steps: List<TransactionThreadEntry> = row.transaction.actions.mapIndexed { index, action -> Step("step:$index", action) }
            val messages: List<TransactionThreadEntry> = row.messages.map { message ->
                Message(message, listOfNotNull(row.owner, row.requester).firstOrNull { it.id == message.userId })
            }
            return (steps + messages).sortedBy { it.timestamp }
        }
    }
}
