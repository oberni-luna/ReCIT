package studio.lunabee.nouveaurecit.ui.transactions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ContactSupport
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MarkChatRead
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.db.TransactionRow
import studio.lunabee.nouveaurecit.data.transactions.TransactionDescription
import studio.lunabee.nouveaurecit.data.transactions.TransactionState
import studio.lunabee.nouveaurecit.designsystem.CellThumbnail
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.TagLabel
import studio.lunabee.nouveaurecit.designsystem.TagStyle
import studio.lunabee.nouveaurecit.ui.common.UnreadDot

/**
 * `TransactionCellView`: one Échange as the whole app draws it — the book, the dot while it is unread on my side,
 * who wants it from whom, and where it stands. With no [onClick], it leads nowhere.
 */
@Composable
internal fun TransactionCell(row: TransactionRow, myUserId: String?, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = Spacing.medium, vertical = Spacing.sMedium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sMedium),
    ) {
        CellThumbnail(url = row.bookImage)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xSmall)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small), verticalAlignment = Alignment.CenterVertically) {
                if (!row.transaction.isRead(myUserId)) UnreadDot(stringResource(R.string.transactions_unread))
                Text(
                    text = row.bookTitle,
                    style = RecitTheme.typography.content400Bold,
                    color = RecitTheme.colors.foregroundDefault,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = descriptionText(TransactionDescription.of(row, myUserId)),
                style = RecitTheme.typography.content300,
                color = RecitTheme.colors.foregroundDefault,
            )
            TagLabel(
                text = stringResource(row.transaction.state.label),
                style = TagStyle.Secondary,
                icon = row.transaction.state.icon,
            )
        }
        if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = RecitTheme.colors.foregroundSecondary,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
    }
}

/** `TransactionState.systemImage`, on its tag and in the thread. */
internal val TransactionState.icon: ImageVector
    get() = when (this) {
        TransactionState.Requested -> Icons.AutoMirrored.Filled.ContactSupport
        TransactionState.Accepted -> Icons.Filled.MarkChatRead
        TransactionState.Confirmed -> Icons.Filled.ThumbUp
        TransactionState.Returned -> Icons.Filled.CheckBox
        TransactionState.Declined -> Icons.Filled.ThumbDown
        TransactionState.Cancelled -> Icons.Filled.Delete
    }
