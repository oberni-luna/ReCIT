package studio.lunabee.nouveaurecit.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * `POST /api/transactions/request`: the copy asked for, and the first message. Nothing else — the
 * server reads the transaction's type off the item (`createTransactionDoc` copies
 * `itemDoc.transaction`) and refuses a copy that is only inventoried.
 */
@Serializable
data class TransactionRequestDto(
    val item: String,
    val message: String,
)

/** The answer: the created transaction under `transaction`, maybe with `warnings` beside it, ignored. */
@Serializable
data class TransactionRequestResponseDto(
    val transaction: TransactionDto,
)

/** `GET /api/transactions`: every transaction I am the owner or the requester of. */
@Serializable
data class TransactionsDto(
    val transactions: List<TransactionDto> = emptyList(),
)

@Serializable
data class TransactionDto(
    @SerialName("_id") val id: String,
    @SerialName("_rev") val rev: String,
    val item: String,
    val owner: String,
    val requester: String,
    val transaction: String,
    val state: String,
    val created: Double,
    val actions: List<TransactionActionDto> = emptyList(),
    val read: TransactionReadDto,
    val snapshot: TransactionSnapshotDto? = null,
)

@Serializable
data class TransactionActionDto(
    val action: String,
    val timestamp: Double,
)

/**
 * Who has read the transaction. inventaire.io creates a request with `requester: true, owner: false`, sets the
 * writer's side to `true` and the other's to `false` on each message and state change, and `mark-as-read` sets
 * mine to `true` (`controllers/transactions/lib/transactions.ts`).
 */
@Serializable
data class TransactionReadDto(
    val owner: Boolean,
    val requester: Boolean,
)

/** What the server copied of the book when the request was made, for when the copy cannot be read any more. */
@Serializable
data class TransactionSnapshotDto(
    val entity: TransactionBookSnapshotDto? = null,
)

@Serializable
data class TransactionBookSnapshotDto(
    val title: String? = null,
    val image: String? = null,
)

/** `GET /api/transactions/messages?id=…`. */
@Serializable
data class TransactionMessagesDto(
    val messages: List<TransactionMessageDto> = emptyList(),
)

@Serializable
data class TransactionMessageDto(
    @SerialName("_id") val id: String,
    val user: String,
    val message: String,
    val created: Double,
)

/** `POST /api/transactions/messages`. */
@Serializable
data class TransactionNewMessageDto(
    val id: String,
    val message: String,
)

/** Its answer, CouchDB's own: the id the message got. */
@Serializable
data class TransactionMessageCreatedDto(
    val id: String? = null,
)

/** `PUT /api/transactions/update-state`. */
@Serializable
data class TransactionStateChangeDto(
    val id: String,
    val state: String,
)

@Serializable
data class TransactionStateChangeResponseDto(
    val transaction: TransactionDto? = null,
)

/** `PUT /api/transactions/mark-as-read`. */
@Serializable
data class TransactionIdDto(
    val id: String,
)
