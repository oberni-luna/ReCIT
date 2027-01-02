package studio.lunabee.nouveaurecit.ui.book

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.user.SenderCardState
import studio.lunabee.nouveaurecit.designsystem.CellThumbnail
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.ThumbnailShape
import studio.lunabee.nouveaurecit.designsystem.ThumbnailSize
import studio.lunabee.nouveaurecit.designsystem.WithLabel
import studio.lunabee.nouveaurecit.ui.common.LocalMessenger
import studio.lunabee.nouveaurecit.ui.common.Messenger
import studio.lunabee.nouveaurecit.ui.common.recitViewModel
import studio.lunabee.nouveaurecit.ui.lists.ListRowDivider

/**
 * `BookSenderSection` (iOS feature 0111): the « Partagé par » card of the reader [username] names, under the title of
 * a book opened by their link. Nothing until the card is known, then it pushes what follows down.
 */
@Composable
internal fun BookSenderSection(username: String, onOpenProfile: (userId: String) -> Unit) {
    val viewModel: BookSenderViewModel = recitViewModel(key = "sender:$username") { BookSenderViewModel(it, username) }
    val card: BookSenderCard? by viewModel.card.collectAsStateWithLifecycle()
    val messenger: Messenger = LocalMessenger.current

    Column(Modifier.fillMaxWidth().animateContentSize()) {
        card?.let { (sender, state) ->
            val acceptedMessage: String = stringResource(R.string.network_invitation_accepted, sender.username)
            SenderCard(
                sender = sender,
                state = state,
                onOpenProfile = { onOpenProfile(sender.id) },
                onBefriend = { viewModel.actions.befriend(sender, onAccepted = { messenger.show(acceptedMessage) }) },
                modifier = Modifier.padding(bottom = Spacing.large),
            )
        }
    }
}

/** `SenderCard`: « Partagé par » over the name, which opens the profile, then « Ajouter à mes ami·es » when it makes sense. */
@Composable
private fun SenderCard(
    sender: UserEntity,
    state: SenderCardState,
    onOpenProfile: () -> Unit,
    onBefriend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        CellSurface(onClick = onOpenProfile, modifier = Modifier.testTag("e2e.book.sender")) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sMedium), verticalAlignment = Alignment.CenterVertically) {
                CellThumbnail(url = sender.avatarUrl, size = ThumbnailSize.Medium, shape = ThumbnailShape.Circle, fallbackName = sender.username)
                WithLabel(label = stringResource(R.string.book_shared_by), modifier = Modifier.weight(1f)) {
                    Text(
                        text = sender.username,
                        style = RecitTheme.typography.content400Bold,
                        color = RecitTheme.colors.foregroundDefault,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (state == SenderCardState.RequestSent) {
                    Text(
                        text = stringResource(R.string.network_request_awaiting),
                        style = RecitTheme.typography.footnote200,
                        color = RecitTheme.colors.foregroundSecondary,
                    )
                }
            }
        }
        if (state == SenderCardState.CanBeAdded) {
            Column(Modifier.background(RecitTheme.colors.backgroundFormCell)) { ListRowDivider() }
            CellSurface(onClick = onBefriend, modifier = Modifier.testTag("e2e.book.sender.add")) {
                Text(
                    text = stringResource(R.string.invitation_add),
                    style = RecitTheme.typography.action300,
                    color = RecitTheme.colors.foregroundTinted,
                )
            }
        }
    }
}
