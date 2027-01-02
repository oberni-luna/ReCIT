package studio.lunabee.nouveaurecit.data.transactions

/** One move of the [TransactionStateMachine]: [event], done by [actor], takes an Échange from [from] to [to]. */
data class TransactionTransition(
    val event: TransactionEvent,
    val from: TransactionState,
    val to: TransactionState,
    val actor: TransactionRole,
)
