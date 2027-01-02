package studio.lunabee.nouveaurecit.ui.network

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.transactions.TransactionSections
import studio.lunabee.nouveaurecit.designsystem.EmptyState
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.ui.transactions.transactionSectionItems

/** `UserTransactionsTab`: the Échanges between this reader and me, those under way then those that are over. */
internal fun LazyListScope.userTransactionsItems(
    user: UserEntity,
    sections: TransactionSections,
    myUserId: String?,
    onOpen: (String) -> Unit,
) {
    if (sections.isEmpty) {
        item(key = "transactions-empty") {
            EmptyState(
                title = stringResource(R.string.user_transactions_empty_title, user.username),
                message = stringResource(R.string.user_transactions_empty_message),
                icon = Icons.Filled.SwapHoriz,
                modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.large),
            )
        }
    } else {
        transactionSectionItems(R.string.user_transactions_current, sections.current, myUserId, onOpen)
        transactionSectionItems(R.string.user_transactions_finished, sections.finished, myUserId, onOpen)
    }
}
