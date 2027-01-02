package studio.lunabee.nouveaurecit.ui.network

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.model.UserRelation
import studio.lunabee.nouveaurecit.designsystem.CellThumbnail
import studio.lunabee.nouveaurecit.designsystem.PrimaryButton
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.ThumbnailShape
import studio.lunabee.nouveaurecit.designsystem.ThumbnailSize
import studio.lunabee.nouveaurecit.ui.common.LocalMessenger
import studio.lunabee.nouveaurecit.ui.common.LocalStackClose
import studio.lunabee.nouveaurecit.ui.common.Messenger
import studio.lunabee.nouveaurecit.ui.navigation.CoversTabs
import studio.lunabee.nouveaurecit.ui.navigation.LocalTabRouter
import studio.lunabee.nouveaurecit.ui.navigation.TabRouter

/**
 * iOS `invitationSheet(for:)`: the Feuille d'invitation over the profile of [user], once, when their Lien d'invitation
 * opened it or reached it again while it was on screen; not before my relations have landed.
 */
@Composable
internal fun InvitationSheetPresenter(user: UserEntity, viewModel: UserViewModel) {
    val router: TabRouter = LocalTabRouter.current
    val messenger: Messenger = LocalMessenger.current
    val acceptedMessage: String = stringResource(R.string.network_invitation_accepted, user.username)
    val relationsAreSynced: Boolean by viewModel.relationsAreSynced.collectAsStateWithLifecycle()
    var isPresented: Boolean by rememberSaveable { mutableStateOf(false) }
    // The same reader's profile left on a tab under an overlay would take the invitation from the link dialog's.
    val isOnTop: Boolean = LocalStackClose.current != null || !router.isCovered

    LaunchedEffect(router.invitingUserId, relationsAreSynced, isOnTop) {
        if (router.invitingUserId != user.id || !isOnTop) return@LaunchedEffect
        val relation: UserRelation = viewModel.storedRelation()
        if (router.consumeInvitation(user.id, relation, relationsAreSynced)) isPresented = true
    }

    if (isPresented) {
        InvitationSheet(
            user = user,
            onBefriend = {
                isPresented = false
                viewModel.actions.befriend(user, onAccepted = { messenger.show(acceptedMessage) })
            },
            onDismiss = { isPresented = false },
        )
    }
}

/**
 * `InvitationSheet`: who invites me, what friendship gives, and « Ajouter à mes ami·es ». No other button: a swipe
 * down closes it and sends nothing. As tall as what it holds.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvitationSheet(user: UserEntity, onBefriend: () -> Unit, onDismiss: () -> Unit) {
    CoversTabs()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = RecitTheme.colors.backgroundRaised,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.large)
                .padding(bottom = Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CellThumbnail(
                url = user.avatarUrl,
                size = ThumbnailSize.XLarge,
                shape = ThumbnailShape.Circle,
                fallbackName = user.username,
            )
            Text(
                text = stringResource(R.string.invitation_title, user.username),
                style = RecitTheme.typography.title50,
                color = RecitTheme.colors.foregroundDefault,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.invitation_message),
                style = RecitTheme.typography.content300,
                color = RecitTheme.colors.foregroundSecondary,
                textAlign = TextAlign.Center,
            )
            PrimaryButton(text = stringResource(R.string.invitation_add), onClick = onBefriend)
        }
    }
}
