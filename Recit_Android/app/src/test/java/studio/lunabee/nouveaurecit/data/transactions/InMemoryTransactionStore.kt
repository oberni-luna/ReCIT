package studio.lunabee.nouveaurecit.data.transactions

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import studio.lunabee.nouveaurecit.data.db.TransactionEntity
import studio.lunabee.nouveaurecit.data.db.TransactionMessageEntity
import studio.lunabee.nouveaurecit.data.db.TransactionRow

class InMemoryTransactionStore : TransactionStore {
    private val rows: MutableStateFlow<Map<String, TransactionRow>> = MutableStateFlow(emptyMap())

    override fun observeAll(): Flow<List<TransactionRow>> = rows.map { it.values.toList() }

    override fun observe(id: String): Flow<TransactionRow?> = rows.map { it[id] }

    override suspend fun get(id: String): TransactionEntity? = rows.value[id]?.transaction

    override suspend fun messages(transactionId: String): List<TransactionMessageEntity> = rows.value[transactionId]?.messages.orEmpty()

    override suspend fun upsert(transactions: List<TransactionEntity>) = rows.update { stored ->
        stored + transactions.associate { it.id to transactionRow(it, stored[it.id]?.messages.orEmpty()) }
    }

    override suspend fun update(id: String, transform: (TransactionEntity) -> TransactionEntity) {
        get(id)?.let { upsert(listOf(transform(it))) }
    }

    override suspend fun replaceMessages(removedIds: List<String>, added: List<TransactionMessageEntity>) = rows.update { stored ->
        stored.mapValues { (id, row) ->
            val arriving: List<TransactionMessageEntity> = added.filter { it.transactionId == id }
            val replaced: Set<String> = removedIds.toSet() + arriving.map { it.id }
            row.copy(messages = row.messages.filterNot { it.id in replaced } + arriving)
        }
    }
}
