package studio.lunabee.nouveaurecit.data.transactions

import kotlinx.serialization.Serializable

/** `UserTransaction.TransactionAction`: one step of an Échange, the state it led to and when, in epoch milliseconds. */
@Serializable
data class TransactionAction(val state: TransactionState, val timestamp: Double)
