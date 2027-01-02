package studio.lunabee.nouveaurecit.data.transactions

import androidx.annotation.StringRes
import kotlinx.serialization.Serializable
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.model.TransactionType

/** `UserTransaction.TransactionState`: where an Échange stands. [raw] is inventaire.io's word for it. */
@Serializable
enum class TransactionState(val raw: String, @StringRes val label: Int) {
    Requested("requested", R.string.transaction_state_requested),
    Accepted("accepted", R.string.transaction_state_accepted),
    Confirmed("confirmed", R.string.transaction_state_confirmed),
    Returned("returned", R.string.transaction_state_returned),
    Declined("declined", R.string.transaction_state_declined),
    Cancelled("cancelled", R.string.transaction_state_cancelled),
    ;

    /** Over: nobody can act on it any more. Only a copy lent is still to come back once received. */
    fun isFinished(type: TransactionType): Boolean = when (this) {
        Returned, Declined, Cancelled -> true
        Confirmed -> type != TransactionType.Lending
        Requested, Accepted -> false
    }

    companion object {
        fun from(raw: String?): TransactionState = entries.firstOrNull { it.raw == raw } ?: Requested
    }
}
