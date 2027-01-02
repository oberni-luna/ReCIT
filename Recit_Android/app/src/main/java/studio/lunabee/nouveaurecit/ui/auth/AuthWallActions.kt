package studio.lunabee.nouveaurecit.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.auth.model.AccountTab
import studio.lunabee.nouveaurecit.designsystem.PrimaryButton
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.SecondaryButton
import studio.lunabee.nouveaurecit.designsystem.Spacing

private const val DOORSTEP_FADE_OUT_MS: Int = 80

/**
 * `AuthWallActions`, pinned at the bottom of the wall: the welcome's two doors, whose first button becomes
 * « Continuer » once the form is there.
 */
@Composable
fun AuthWallActions(
    form: AccountForm,
    isLinkWaiting: Boolean,
    onOpen: (AccountTab) -> Unit,
    onSubmit: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.medium, vertical = Spacing.small)) {
        PrimaryButton(
            text = stringResource(if (form.isShown) R.string.auth_button_continue else R.string.welcome_button_join),
            onClick = { if (form.isShown) onSubmit() else onOpen(AccountTab.CreateAccount) },
            enabled = !form.isShown || form.canSubmit,
            isLoading = form.isSending,
            modifier = Modifier.testTag(if (form.isShown) "e2e.login.submit" else "auth.welcome.createAccount"),
        )
        AnimatedVisibility(
            visible = !form.isShown,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(tween(DOORSTEP_FADE_OUT_MS)),
        ) {
            Doorstep(isLinkWaiting = isLinkWaiting, onSignIn = { onOpen(AccountTab.SignIn) })
        }
    }
}

/** What leaves with the welcome: its second door, and the lines under it. */
@Composable
private fun Doorstep(isLinkWaiting: Boolean, onSignIn: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        SecondaryButton(
            text = stringResource(R.string.login_button_signin),
            onClick = onSignIn,
            modifier = Modifier.fillMaxWidth().testTag("e2e.welcome.signIn"),
        )
        if (isLinkWaiting) {
            Text(
                text = stringResource(R.string.welcome_link_waiting),
                style = RecitTheme.typography.content300,
                color = RecitTheme.colors.foregroundDefault,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("e2e.welcome.linkWaiting"),
            )
        }
        InventaireFootnote(
            text = stringResource(R.string.auth_welcome_footnote),
            modifier = Modifier.padding(vertical = Spacing.small),
        )
    }
}
