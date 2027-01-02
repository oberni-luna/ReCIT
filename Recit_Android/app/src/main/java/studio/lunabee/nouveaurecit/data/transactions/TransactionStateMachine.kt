package studio.lunabee.nouveaurecit.data.transactions

import studio.lunabee.nouveaurecit.data.model.TransactionType

/** `TransactionStateMachine.swift`: who may do what to an Échange, and when. */
object TransactionStateMachine {
    val transitions: List<TransactionTransition> = listOf(
        TransactionTransition(TransactionEvent.Accept, TransactionState.Requested, TransactionState.Accepted, TransactionRole.Owner),
        TransactionTransition(TransactionEvent.Reject, TransactionState.Requested, TransactionState.Declined, TransactionRole.Owner),
        TransactionTransition(TransactionEvent.Cancel, TransactionState.Requested, TransactionState.Cancelled, TransactionRole.Requester),
        TransactionTransition(TransactionEvent.Confirm, TransactionState.Accepted, TransactionState.Confirmed, TransactionRole.Requester),
        TransactionTransition(TransactionEvent.Cancel, TransactionState.Accepted, TransactionState.Cancelled, TransactionRole.Requester),
        TransactionTransition(TransactionEvent.Cancel, TransactionState.Accepted, TransactionState.Cancelled, TransactionRole.Owner),
        TransactionTransition(TransactionEvent.Close, TransactionState.Confirmed, TransactionState.Returned, TransactionRole.Owner),
    )

    /**
     * What [role] can do from [state], in table order. Nothing once an Échange of that [type] is finished:
     * inventaire.io refuses to have a copy given or sold returned.
     */
    fun available(type: TransactionType, state: TransactionState, role: TransactionRole): List<TransactionTransition> =
        if (state.isFinished(type)) emptyList() else transitions.filter { it.from == state && it.actor == role }
}
