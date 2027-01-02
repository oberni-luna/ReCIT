package studio.lunabee.nouveaurecit.data.transactions

import androidx.annotation.StringRes
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.db.TransactionRow
import studio.lunabee.nouveaurecit.data.model.TransactionType

/**
 * A sentence about an Échange as I see it, and the reader it names — drawn in bold — when it names one:
 * « Tu souhaites l'emprunter à **Camille** », « Tu as accepté la demande ».
 */
data class TransactionDescription(@StringRes val text: Int, val name: String? = null) {
    companion object {
        /** `TransactionCellView.transactionDescription`: what the Échange is about, on its row. */
        fun of(row: TransactionRow, myUserId: String?): TransactionDescription {
            val isRequester: Boolean = row.transaction.role(myUserId) == TransactionRole.Requester
            val other: String = row.otherReader(myUserId)?.username.orEmpty()
            return when (row.transaction.type) {
                TransactionType.Inventorying -> TransactionDescription(R.string.transaction_desc_inventoried)
                TransactionType.Lending -> TransactionDescription(
                    if (isRequester) R.string.transaction_desc_requester_lending else R.string.transaction_desc_owner_lending,
                    other,
                )
                TransactionType.Selling -> TransactionDescription(
                    if (isRequester) R.string.transaction_desc_requester_selling else R.string.transaction_desc_owner_selling,
                    other,
                )
                TransactionType.Giving -> TransactionDescription(
                    if (isRequester) R.string.transaction_desc_requester_giving else R.string.transaction_desc_owner_giving,
                    other,
                )
            }
        }

        /** `UserTransaction.getActionMessageContent(action:amIRequester:)`: one [step] of the Échange, among its messages. */
        fun of(step: TransactionState, role: TransactionRole, otherName: String): TransactionDescription = when (role) {
            TransactionRole.Requester -> when (step) {
                TransactionState.Requested -> TransactionDescription(R.string.transaction_log_requester_requested, otherName)
                TransactionState.Accepted -> TransactionDescription(R.string.transaction_log_requester_accepted, otherName)
                TransactionState.Confirmed -> TransactionDescription(R.string.transaction_log_requester_confirmed)
                TransactionState.Returned -> TransactionDescription(R.string.transaction_log_requester_returned)
                TransactionState.Declined -> TransactionDescription(R.string.transaction_log_requester_declined, otherName)
                TransactionState.Cancelled -> TransactionDescription(R.string.transaction_log_cancelled)
            }
            TransactionRole.Owner -> when (step) {
                TransactionState.Requested -> TransactionDescription(R.string.transaction_log_owner_requested, otherName)
                TransactionState.Accepted -> TransactionDescription(R.string.transaction_log_owner_accepted)
                TransactionState.Confirmed -> TransactionDescription(R.string.transaction_log_owner_confirmed, otherName)
                TransactionState.Returned -> TransactionDescription(R.string.transaction_log_owner_returned)
                TransactionState.Declined -> TransactionDescription(R.string.transaction_log_owner_declined)
                TransactionState.Cancelled -> TransactionDescription(R.string.transaction_log_cancelled)
            }
        }
    }
}
