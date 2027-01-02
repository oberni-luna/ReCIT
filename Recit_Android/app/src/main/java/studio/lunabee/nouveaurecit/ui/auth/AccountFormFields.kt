package studio.lunabee.nouveaurecit.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.auth.model.AccountTab
import studio.lunabee.nouveaurecit.auth.model.AuthFailure
import studio.lunabee.nouveaurecit.designsystem.Primitive
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.TintedTextButton
import studio.lunabee.nouveaurecit.ui.common.CapsuleTab
import studio.lunabee.nouveaurecit.ui.common.CapsuleTabs

/**
 * `AccountFormView`, under its two tabs. The address comes and goes between the other two fields, which stay:
 * picking a tab keeps what is typed and the keyboard. Folded, the gaps tighten: the keyboards here carry a row
 * of suggestions, and the three fields have to stand over them.
 */
@Composable
fun AccountFormFields(
    form: AccountForm,
    viewModel: AccountFormViewModel,
    fold: AuthWallFold,
    onForgotPassword: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val usernameFocus: FocusRequester = remember { FocusRequester() }
    var isEmailFocused: Boolean by remember { mutableStateOf(false) }
    val fieldRequesters: Map<AuthFailure.SignupField, BringIntoViewRequester> =
        remember { AuthFailure.SignupField.entries.associateWith { BringIntoViewRequester() } }
    val messageRequester: BringIntoViewRequester = remember { BringIntoViewRequester() }
    val isFolded: Boolean = fold != AuthWallFold.Open
    val isCompact: Boolean = fold == AuthWallFold.Compact
    val gap: Dp by animateDpAsState(if (isFolded) Spacing.small else Spacing.medium, label = "gap")
    val fieldGap: Dp by animateDpAsState(if (isFolded) Spacing.small else Spacing.sMedium, label = "fieldGap")

    // On a small screen the failure may land behind the keyboard or the button.
    LaunchedEffect(form.failure) {
        if (form.failure == null) return@LaunchedEffect
        withFrameNanos { }
        (form.failedField?.let(fieldRequesters::getValue) ?: messageRequester).bringIntoView()
    }

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.medium).padding(bottom = gap),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        AccountTabs(
            selected = form.tab,
            onSelect = { tab ->
                // The address leaves with its tab: the keyboard goes to the field that stays.
                if (isEmailFocused) usernameFocus.requestFocus()
                viewModel.pick(tab)
            },
        )
        Column {
            VeiledField(
                label = stringResource(R.string.login_username),
                value = form.username.text,
                onValueChange = viewModel::onUsername,
                isCompact = isCompact,
                contentType = ContentType.Username,
                isChecking = form.isChecking(AuthFailure.SignupField.Username),
                message = form.message(AuthFailure.SignupField.Username)?.let { stringResource(it) },
                modifier = Modifier.bringIntoViewRequester(fieldRequesters.getValue(AuthFailure.SignupField.Username)),
                inputModifier = Modifier
                    .focusRequester(usernameFocus)
                    .testTag("auth.account.username"),
            )
            AnimatedVisibility(visible = form.tab == AccountTab.CreateAccount) {
                VeiledField(
                    label = stringResource(R.string.signup_email),
                    value = form.email.text,
                    onValueChange = viewModel::onEmail,
                    isCompact = isCompact,
                    contentType = ContentType.EmailAddress,
                    keyboardType = KeyboardType.Email,
                    isChecking = form.isChecking(AuthFailure.SignupField.Email),
                    message = form.message(AuthFailure.SignupField.Email)?.let { stringResource(it) },
                    modifier = Modifier
                        .padding(top = fieldGap)
                        .bringIntoViewRequester(fieldRequesters.getValue(AuthFailure.SignupField.Email)),
                    inputModifier = Modifier
                        .onFocusChanged { isEmailFocused = it.hasFocus }
                        .testTag("auth.account.email"),
                )
            }
            VeiledField(
                label = stringResource(R.string.login_password),
                value = form.password,
                onValueChange = viewModel::onPassword,
                isCompact = isCompact,
                contentType = if (form.tab == AccountTab.CreateAccount) ContentType.NewPassword else ContentType.Password,
                isSecure = true,
                imeAction = ImeAction.Done,
                message = form.message(AuthFailure.SignupField.Password)?.let { stringResource(it) },
                modifier = Modifier
                    .padding(top = fieldGap)
                    .bringIntoViewRequester(fieldRequesters.getValue(AuthFailure.SignupField.Password)),
                inputModifier = Modifier.testTag("auth.account.password"),
            )
        }
        form.formMessage?.let { message ->
            Text(
                text = stringResource(message),
                style = RecitTheme.typography.content200,
                color = Primitive.Red200,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .bringIntoViewRequester(messageRequester)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag("e2e.login.failure"),
            )
        }
        when (form.tab) {
            AccountTab.CreateAccount -> InventaireFootnote(stringResource(R.string.auth_signup_footnote))
            AccountTab.SignIn -> TintedTextButton(
                text = stringResource(R.string.login_button_forgot_password),
                onClick = onForgotPassword,
                modifier = Modifier.testTag("auth.signIn.forgotPassword"),
            )
        }
    }
}

/** « Créer un compte » | « Se connecter ». The tinted capsule is the green of this screen: it would not show. */
@Composable
private fun AccountTabs(selected: AccountTab, onSelect: (AccountTab) -> Unit) {
    val position: State<Float> = animateFloatAsState(selected.ordinal.toFloat(), label = "tab")
    val tabs: List<CapsuleTab> = AccountTab.entries.map { tab ->
        val label: Int = when (tab) {
            AccountTab.CreateAccount -> R.string.login_button_create_account
            AccountTab.SignIn -> R.string.login_button_signin
        }
        CapsuleTab(stringResource(label))
    }
    CapsuleTabs(
        tabs = tabs,
        selectedIndex = selected.ordinal,
        position = { position.value },
        onSelect = { index -> onSelect(AccountTab.entries[index]) },
        capsule = RecitTheme.colors.backgroundDisable,
        modifier = Modifier.testTag("auth.tabs"),
    )
}
