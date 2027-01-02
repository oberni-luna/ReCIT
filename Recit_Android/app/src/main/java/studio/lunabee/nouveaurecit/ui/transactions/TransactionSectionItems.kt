package studio.lunabee.nouveaurecit.ui.transactions

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.data.db.TransactionRow
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.SectionHeader
import studio.lunabee.nouveaurecit.designsystem.Spacing

/** `TransactionsSection`: a header over its Échanges, and nothing at all when there are none. */
internal fun LazyListScope.transactionSectionItems(
    @StringRes title: Int,
    rows: List<TransactionRow>,
    myUserId: String?,
    onOpen: (String) -> Unit,
) {
    if (rows.isEmpty()) return
    item(key = "transactions-header-$title") { SectionHeader(stringResource(title)) }
    transactionItems(rows, myUserId, onOpen)
}

internal fun LazyListScope.transactionItems(rows: List<TransactionRow>, myUserId: String?, onOpen: (String) -> Unit) {
    items(rows, key = { "transaction-${it.transaction.id}" }) { row ->
        Column(Modifier.animateItem()) {
            TransactionCell(
                row = row,
                myUserId = myUserId,
                onClick = { onOpen(row.transaction.id) },
                modifier = Modifier.testTag("e2e.transactions.row"),
            )
            HorizontalDivider(Modifier.padding(start = Spacing.medium), color = RecitTheme.colors.borderDefault)
        }
    }
}
