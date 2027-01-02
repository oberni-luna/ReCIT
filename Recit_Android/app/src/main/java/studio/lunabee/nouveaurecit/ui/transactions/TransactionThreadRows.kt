package studio.lunabee.nouveaurecit.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import studio.lunabee.nouveaurecit.data.transactions.TransactionAction
import studio.lunabee.nouveaurecit.data.transactions.TransactionDescription
import studio.lunabee.nouveaurecit.data.transactions.TransactionRole
import studio.lunabee.nouveaurecit.data.transactions.TransactionThreadEntry
import studio.lunabee.nouveaurecit.designsystem.CellThumbnail
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.ThumbnailShape
import studio.lunabee.nouveaurecit.designsystem.ThumbnailSize
import studio.lunabee.nouveaurecit.ui.common.Formatting

/** A message: who wrote it, what, and when. */
@Composable
internal fun TransactionMessageRow(entry: TransactionThreadEntry.Message, modifier: Modifier = Modifier) {
    val authorName: String = entry.author?.username.orEmpty()
    ThreadRow(
        timestamp = entry.timestamp,
        modifier = modifier,
        leading = {
            CellThumbnail(
                url = entry.author?.avatarUrl,
                size = ThumbnailSize.Small,
                shape = ThumbnailShape.Circle,
                fallbackName = authorName,
            )
        },
    ) {
        Text(authorName, style = RecitTheme.typography.content400Bold, color = RecitTheme.colors.foregroundDefault)
        SelectionContainer {
            Text(entry.message.text, style = RecitTheme.typography.content300, color = RecitTheme.colors.foregroundDefault)
        }
    }
}

/** A step of the Échange, told from my side: « **Camille** a accepté la demande ». */
@Composable
internal fun TransactionStepRow(action: TransactionAction, role: TransactionRole, otherName: String, modifier: Modifier = Modifier) {
    ThreadRow(
        timestamp = action.timestamp,
        modifier = modifier,
        leading = {
            Box(
                Modifier.size(ThumbnailSize.Small.width).background(RecitTheme.colors.backgroundTinted, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = action.state.icon,
                    contentDescription = null,
                    tint = RecitTheme.colors.foregroundTinted,
                    modifier = Modifier.size(ThumbnailSize.Small.width / 2),
                )
            }
        },
    ) {
        Text(
            text = descriptionText(TransactionDescription.of(action.state, role, otherName)),
            style = RecitTheme.typography.content300,
            color = RecitTheme.colors.foregroundDefault,
        )
    }
}

@Composable
private fun ThreadRow(
    timestamp: Double,
    modifier: Modifier,
    leading: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.medium, vertical = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sMedium),
    ) {
        leading()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xSmall)) {
            content()
            Text(
                text = Formatting.dateTime(timestamp),
                style = RecitTheme.typography.footnote200,
                color = RecitTheme.colors.foregroundSecondary,
            )
        }
    }
}
