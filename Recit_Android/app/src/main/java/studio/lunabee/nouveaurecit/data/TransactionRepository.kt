package studio.lunabee.nouveaurecit.data

import android.util.Log
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import studio.lunabee.nouveaurecit.data.db.TransactionEntity
import studio.lunabee.nouveaurecit.data.db.TransactionMessageEntity
import studio.lunabee.nouveaurecit.data.db.TransactionRow
import studio.lunabee.nouveaurecit.data.model.Merges
import studio.lunabee.nouveaurecit.data.transactions.TransactionAction
import studio.lunabee.nouveaurecit.data.transactions.TransactionEvent
import studio.lunabee.nouveaurecit.data.transactions.TransactionStore
import studio.lunabee.nouveaurecit.data.transactions.TransactionTransition
import studio.lunabee.nouveaurecit.data.transactions.TransactionWrites
import studio.lunabee.nouveaurecit.network.ApiService
import studio.lunabee.nouveaurecit.network.NetworkError
import studio.lunabee.nouveaurecit.network.dto.OkStatusDto
import studio.lunabee.nouveaurecit.network.dto.TransactionDto
import studio.lunabee.nouveaurecit.network.dto.TransactionIdDto
import studio.lunabee.nouveaurecit.network.dto.TransactionMessageCreatedDto
import studio.lunabee.nouveaurecit.network.dto.TransactionMessagesDto
import studio.lunabee.nouveaurecit.network.dto.TransactionNewMessageDto
import studio.lunabee.nouveaurecit.network.dto.TransactionRequestDto
import studio.lunabee.nouveaurecit.network.dto.TransactionRequestResponseDto
import studio.lunabee.nouveaurecit.network.dto.TransactionStateChangeDto
import studio.lunabee.nouveaurecit.network.dto.TransactionStateChangeResponseDto
import studio.lunabee.nouveaurecit.network.dto.TransactionsDto

/**
 * `TransactionModel`: my Échanges, their messages, and what I do to them. Asking for a copy is server-first;
 * everything after it shows at once and is sent behind (ADR 0001).
 *
 * The writes on one Échange leave one after the other: two messages arrive in the order they were typed, and a
 * sync that started before a write never puts the older state back over it.
 *
 * [fetchReaders] brings into the store those of the given readers it does not hold.
 */
class TransactionRepository(
    private val api: ApiService,
    private val store: TransactionStore,
    private val runner: OptimisticRunner,
    private val myUserId: StateFlow<String?>,
    private val fetchReaders: suspend (Set<String>) -> Unit,
) {
    private val lastWrites: MutableMap<String, Job> = mutableMapOf()
    private val writes: TransactionWrites = TransactionWrites()

    /** Held while a sync checks what was written to and stores the rest, and while a write shows. */
    private val storing: Mutex = Mutex()

    /** Every Échange of mine whose two readers are known: one has no row without them. */
    fun observeAll(): Flow<List<TransactionRow>> = combine(store.observeAll(), myUserId) { rows, me ->
        rows.filter { it.owner != null && it.requester != null && it.transaction.role(me) != null }
    }

    fun observe(id: String): Flow<TransactionRow?> = store.observe(id)

    /**
     * `GET /api/transactions`, then each one's messages. An Échange written to since the sync began is left alone,
     * and nothing is stored once the reader it began for has signed out.
     */
    suspend fun syncTransactions() {
        val me: String? = myUserId.value
        val start: TransactionWrites.Moment = writes.now()

        val dtos: List<TransactionDto> = api.get<TransactionsDto>(TRANSACTIONS_PATH).transactions
        if (myUserId.value != me) return
        fetchReaders(dtos.flatMap { listOf(it.owner, it.requester) }.toSet())
        storing.withLock {
            if (myUserId.value != me) return
            val now: TransactionWrites.Moment = writes.now()
            store.upsert(dtos.filter { start.isUntouched(it.id, now) }.map { Merges.transaction(store.get(it.id), it) })
        }
        for (dto in dtos) {
            val messages: List<TransactionMessageEntity> = fetchMessages(dto.id)
            storing.withLock {
                if (myUserId.value != me) return
                if (start.isUntouched(dto.id, writes.now())) storeMessages(dto.id, messages)
            }
        }
    }

    /**
     * `POST /api/transactions/request` with `{ item, message }`, server-first like every create
     * (ADR 0001). Stores the Échange and answers its id. The canonical path, not the legacy
     * `POST /api/transactions` + `action=request` that iOS still sends.
     */
    suspend fun request(itemId: String, message: String): String {
        val payload = TransactionRequestDto(item = itemId, message = message.trim())
        val created: TransactionDto = api.send<TransactionRequestDto, TransactionRequestResponseDto>(REQUEST_PATH, body = payload).transaction
        store.upsert(listOf(Merges.transaction(store.get(created.id), created)))
        try {
            storeMessages(created.id, fetchMessages(created.id))
        } catch (error: NetworkError) {
            // The request went through: its first message comes with the next sync.
            Log.w(TAG, "messages of a new transaction", error)
        }
        return created.id
    }

    /** `TransactionModel.perform(event:on:…)`. `null` when the Échange, as stored now, does not let me do [event]. */
    suspend fun perform(event: TransactionEvent, transactionId: String): Job? {
        val before: TransactionEntity = store.get(transactionId) ?: return null
        val transition: TransactionTransition = before.availableTransitions(myUserId.value).firstOrNull { it.event == event } ?: return null
        var changed: TransactionDto? = null
        return write(
            transactionId = transactionId,
            apply = {
                store.update(transactionId) {
                    it.copy(state = transition.to, actions = it.actions + TransactionAction(transition.to, now()))
                }
            },
            revert = {
                store.update(transactionId) {
                    if (it.state == transition.to) it.copy(state = before.state, actions = before.actions) else it
                }
            },
            request = {
                val payload = TransactionStateChangeDto(id = transactionId, state = transition.to.raw)
                changed = api.send<TransactionStateChangeDto, TransactionStateChangeResponseDto>(STATE_PATH, method = "PUT", body = payload).transaction
            },
            reconcile = { changed?.let { dto -> store.update(transactionId) { Merges.transaction(it, dto) } } },
        )
    }

    /** `TransactionModel.postMessageOptimistic`. `null` when there is nothing to send, or no Échange to send it in. */
    suspend fun postMessage(transactionId: String, text: String): Job? {
        val trimmed: String = text.trim()
        val me: String = myUserId.value ?: return null
        if (trimmed.isEmpty() || store.get(transactionId) == null) return null
        val placeholder: TransactionMessageEntity = TransactionMessageEntity(
            id = OptimisticRunner.makeId(),
            transactionId = transactionId,
            userId = me,
            text = trimmed,
            created = now(),
        )
        var sentId: String? = null
        return write(
            transactionId = transactionId,
            apply = { store.replaceMessages(removedIds = emptyList(), added = listOf(placeholder)) },
            revert = { store.replaceMessages(removedIds = listOf(placeholder.id), added = emptyList()) },
            request = {
                val payload = TransactionNewMessageDto(id = transactionId, message = trimmed)
                sentId = api.send<TransactionNewMessageDto, TransactionMessageCreatedDto>(MESSAGES_PATH, body = payload).id
            },
            // Without the server's id, the placeholder stands until the next sync replaces it.
            reconcile = { sentId?.let { store.replaceMessages(listOf(placeholder.id), listOf(placeholder.copy(id = it))) } },
        )
    }

    /** `PUT /api/transactions/mark-as-read`, on my side. `null` when it is read already, or not mine. A failure shows nothing. */
    suspend fun markAsRead(transactionId: String): Job? {
        val me: String? = myUserId.value
        if (store.get(transactionId)?.isRead(me) != false) return null
        return write(
            transactionId = transactionId,
            apply = { store.update(transactionId) { it.withRead(me, isRead = true) } },
            revert = { store.update(transactionId) { it.withRead(me, isRead = false) } },
            request = {
                api.send<TransactionIdDto, OkStatusDto>(READ_PATH, method = "PUT", body = TransactionIdDto(transactionId))
            },
            reportsFailure = false,
        )
    }

    /** [OptimisticRunner.run], the [request] waiting for the Échange's previous write to be answered. */
    private suspend fun write(
        transactionId: String,
        apply: suspend () -> Unit,
        revert: suspend () -> Unit,
        request: suspend () -> Unit,
        reconcile: suspend () -> Unit = {},
        reportsFailure: Boolean = true,
    ): Job {
        val earlierWrite: Job? = lastWrites[transactionId]
        writes.begin(transactionId)
        val job: Job = try {
            runner.run(
                apply = { storing.withLock { apply() } },
                revert = revert,
                request = {
                    earlierWrite?.join()
                    request()
                },
                reconcile = reconcile,
                stillThere = { store.get(transactionId) != null },
                reportsFailure = reportsFailure,
            )
        } catch (error: Throwable) {
            writes.end(transactionId)
            throw error
        }
        job.invokeOnCompletion { writes.end(transactionId) }
        lastWrites[transactionId] = job
        return job
    }

    private suspend fun fetchMessages(transactionId: String): List<TransactionMessageEntity> =
        api.get<TransactionMessagesDto>(MESSAGES_PATH, "id" to transactionId).messages.map { Merges.transactionMessage(transactionId, it) }

    /** The server's messages, and none of the placeholders a killed app left behind. */
    private suspend fun storeMessages(transactionId: String, messages: List<TransactionMessageEntity>) {
        val placeholders: List<String> = store.messages(transactionId).map { it.id }.filter(OptimisticRunner::isOptimistic)
        store.replaceMessages(removedIds = placeholders, added = messages)
    }

    private fun now(): Double = System.currentTimeMillis().toDouble()

    companion object {
        const val TRANSACTIONS_PATH: String = "/api/transactions"
        const val REQUEST_PATH: String = "/api/transactions/request"
        const val MESSAGES_PATH: String = "/api/transactions/messages"
        const val STATE_PATH: String = "/api/transactions/update-state"
        const val READ_PATH: String = "/api/transactions/mark-as-read"

        private const val TAG: String = "Transactions"
    }
}
