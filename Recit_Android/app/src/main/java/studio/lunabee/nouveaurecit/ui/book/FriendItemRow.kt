package studio.lunabee.nouveaurecit.ui.book

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.DoNotTouch
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.transactions.TransactionRequestWording
import studio.lunabee.nouveaurecit.designsystem.CellThumbnail
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.TagLabel
import studio.lunabee.nouveaurecit.designsystem.ThumbnailShape
import studio.lunabee.nouveaurecit.designsystem.ThumbnailSize
import studio.lunabee.nouveaurecit.ui.common.Formatting

/**
 * `FriendItemRow`: a friend's copy of a book, as the book screen and a list show it. A tap opens the
 * friend's profile ([onOpenFriend]); a long press asks them for the copy ([onRequest]) — or says why it
 * cannot be asked for: I own the book already ([isRequestOffered] is false), or they do not lend it.
 *
 * It draws no background: the caller's [modifier] or card does.
 */
@Composable
internal fun FriendItemRow(
    row: ItemRow,
    isRequestOffered: Boolean,
    onOpenFriend: () -> Unit,
    onRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val owner: UserEntity = row.owner ?: return
    val haptics: HapticFeedback = LocalHapticFeedback.current
    var expanded: Boolean by remember { mutableStateOf(false) }
    Box(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onLongClickLabel = stringResource(R.string.action_more),
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        expanded = true
                    },
                    onClick = onOpenFriend,
                )
                .padding(horizontal = Spacing.medium, vertical = Spacing.sMedium),
        ) {
            FriendItemContent(row, owner)
        }
        ActionsDropdown(
            expanded = expanded,
            onDismiss = { expanded = false },
            lines = listOf(requestMenuLine(row, owner, isRequestOffered, onRequest)),
        )
    }
}

/** `UserItemCellView`: the owner, « Depuis le %s », the transaction tag, and the owner's notes. */
@Composable
private fun FriendItemContent(row: ItemRow, owner: UserEntity) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small), verticalAlignment = Alignment.CenterVertically) {
            CellThumbnail(url = owner.avatarUrl, size = ThumbnailSize.Medium, shape = ThumbnailShape.Circle, fallbackName = owner.username)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                Text(owner.username, style = RecitTheme.typography.content400Bold, color = RecitTheme.colors.foregroundDefault)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.inventory_item_since_date, Formatting.longDate(row.item.created)),
                        style = RecitTheme.typography.content300,
                        color = RecitTheme.colors.foregroundSecondary,
                    )
                    TagLabel(text = stringResource(row.item.transaction.label), painter = painterResource(row.item.transaction.icon))
                }
            }
        }
        if (row.item.details.isNotBlank()) {
            Text(row.item.details, style = RecitTheme.typography.content300, color = RecitTheme.colors.foregroundDefault)
        }
    }
}

/** The long press's one line: the request, or the reason there is none. */
@Composable
private fun requestMenuLine(row: ItemRow, owner: UserEntity, isRequestOffered: Boolean, onRequest: () -> Unit): MenuLine.Action {
    val wording: TransactionRequestWording? = TransactionRequestWording.of(row.item.transaction)
    return when {
        !isRequestOffered -> MenuLine.Action(
            label = stringResource(R.string.community_book_in_my_inventory),
            icon = Icons.AutoMirrored.Filled.LibraryBooks,
            onClick = {},
            isEnabled = false,
        )
        wording == null -> MenuLine.Action(
            label = stringResource(R.string.community_owner_not_lending, owner.username),
            icon = Icons.Filled.DoNotTouch,
            onClick = {},
            isEnabled = false,
        )
        else -> MenuLine.Action(
            label = stringResource(wording.menu, owner.username),
            icon = Icons.Filled.WavingHand,
            onClick = onRequest,
        )
    }
}
