package studio.lunabee.nouveaurecit.ui.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.FormTextField
import studio.lunabee.nouveaurecit.designsystem.PrimaryButton
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.SheetHeader
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.ui.navigation.CoversTabs

/** `TransactionFormView` with no transition: a message in an Échange under way. */
@Composable
internal fun TransactionMessageSheet(onSend: (String) -> Unit, onDismiss: () -> Unit) {
    var message: String by rememberSaveable { mutableStateOf("") }

    CoversTabs()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = RecitTheme.colors.backgroundRaised,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = Spacing.medium).padding(bottom = Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            SheetHeader(
                title = stringResource(R.string.transaction_message_write),
                closeLabel = stringResource(R.string.action_close),
                onClose = onDismiss,
            )
            FormTextField(
                value = message,
                onValueChange = { message = it },
                label = stringResource(R.string.transaction_message_label),
                singleLine = false,
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.testTag("e2e.transaction.message.text"),
            )
            PrimaryButton(
                text = stringResource(R.string.action_submit),
                onClick = { onSend(message) },
                enabled = message.isNotBlank(),
                modifier = Modifier.fillMaxWidth().testTag("e2e.transaction.message.submit"),
            )
        }
    }
}
