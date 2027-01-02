package studio.lunabee.nouveaurecit.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import studio.lunabee.nouveaurecit.ui.common.recitViewModel

/**
 * `AuthFlowView`: one screen, where the welcome and the account form follow each other over the same wall of
 * covers, and the sheet that asks for a reset link.
 */
@Composable
fun AuthFlow() {
    val viewModel: AccountFormViewModel = recitViewModel { AccountFormViewModel(it.auth) }
    var isAskingForResetLink: Boolean by rememberSaveable { mutableStateOf(false) }

    AuthWallScreen(viewModel = viewModel, onForgotPassword = { isAskingForResetLink = true })
    if (isAskingForResetLink) {
        ForgotPasswordSheet(onDismiss = { isAskingForResetLink = false })
    }
}
