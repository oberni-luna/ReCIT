package studio.lunabee.nouveaurecit.data.transactions

import androidx.annotation.StringRes
import studio.lunabee.nouveaurecit.R

/**
 * `TransactionEvent`: what a reader can do to an Échange under way, and the word on its button. Asking for a
 * copy is not one of them: it creates the Échange, through `TransactionRepository.request`.
 */
enum class TransactionEvent(@StringRes val label: Int) {
    Accept(R.string.transaction_action_accept),
    Reject(R.string.transaction_action_decline),
    Cancel(R.string.transaction_action_cancel),
    Confirm(R.string.transaction_action_confirm),
    Close(R.string.transaction_action_complete),
    ;

    /** The step forward, offered as the main button; the others sit behind a confirmation. */
    val isDefault: Boolean
        get() = when (this) {
            Accept, Confirm, Close -> true
            Reject, Cancel -> false
        }
}
