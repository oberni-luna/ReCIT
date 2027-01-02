package studio.lunabee.nouveaurecit.data.transactions

import studio.lunabee.nouveaurecit.data.db.TransactionEntity
import studio.lunabee.nouveaurecit.data.db.TransactionMessageEntity
import studio.lunabee.nouveaurecit.data.db.TransactionRow
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.model.TransactionType

/** An Échange Camille owns the copy of and I asked for, unless told otherwise. */
fun transactionEntity(
    id: String = "t1",
    ownerId: String = "camille",
    requesterId: String = "me",
    type: TransactionType = TransactionType.Lending,
    state: TransactionState = TransactionState.Requested,
    lastActionAt: Double = 0.0,
    isReadByOwner: Boolean = true,
    isReadByRequester: Boolean = true,
): TransactionEntity = TransactionEntity(
    id = id,
    rev = "1-a",
    itemId = "item-$id",
    ownerId = ownerId,
    requesterId = requesterId,
    type = type,
    state = state,
    actions = listOf(TransactionAction(state, lastActionAt)),
    created = 0.0,
    isReadByOwner = isReadByOwner,
    isReadByRequester = isReadByRequester,
)

fun transactionRow(transaction: TransactionEntity, messages: List<TransactionMessageEntity> = emptyList()): TransactionRow = TransactionRow(
    transaction = transaction,
    item = null,
    owner = UserEntity(id = transaction.ownerId, username = transaction.ownerId),
    requester = UserEntity(id = transaction.requesterId, username = transaction.requesterId),
    messages = messages,
)
