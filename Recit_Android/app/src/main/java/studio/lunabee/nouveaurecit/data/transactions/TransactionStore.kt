package studio.lunabee.nouveaurecit.data.transactions

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import studio.lunabee.nouveaurecit.data.db.AppDatabase
import studio.lunabee.nouveaurecit.data.db.TransactionDao
import studio.lunabee.nouveaurecit.data.db.TransactionEntity
import studio.lunabee.nouveaurecit.data.db.TransactionMessageEntity
import studio.lunabee.nouveaurecit.data.db.TransactionRow

/** Where the Échanges are kept, for `TransactionRepository`: the store, or memory in the tests. */
interface TransactionStore {
    fun observeAll(): Flow<List<TransactionRow>>

    fun observe(id: String): Flow<TransactionRow?>

    suspend fun get(id: String): TransactionEntity?

    suspend fun messages(transactionId: String): List<TransactionMessageEntity>

    suspend fun upsert(transactions: List<TransactionEntity>)

    /** Rewrites one Échange in place; nothing when it has left the store. */
    suspend fun update(id: String, transform: (TransactionEntity) -> TransactionEntity)

    /** Takes [removedIds] out and puts [added] in, in one go: a placeholder gives way to the server's message unseen. */
    suspend fun replaceMessages(removedIds: List<String>, added: List<TransactionMessageEntity>)
}

/** The Échanges in Room. */
class RoomTransactionStore(private val db: AppDatabase) : TransactionStore {
    private val dao: TransactionDao = db.transactionDao()

    override fun observeAll(): Flow<List<TransactionRow>> = dao.observeAll()

    override fun observe(id: String): Flow<TransactionRow?> = dao.observe(id)

    override suspend fun get(id: String): TransactionEntity? = dao.get(id)

    override suspend fun messages(transactionId: String): List<TransactionMessageEntity> = dao.messages(transactionId)

    override suspend fun upsert(transactions: List<TransactionEntity>) = dao.upsert(transactions)

    override suspend fun update(id: String, transform: (TransactionEntity) -> TransactionEntity) = db.withTransaction {
        dao.get(id)?.let { dao.upsert(listOf(transform(it))) }
        Unit
    }

    override suspend fun replaceMessages(removedIds: List<String>, added: List<TransactionMessageEntity>) = db.withTransaction {
        dao.deleteMessages(removedIds)
        dao.upsertMessages(added)
    }
}
