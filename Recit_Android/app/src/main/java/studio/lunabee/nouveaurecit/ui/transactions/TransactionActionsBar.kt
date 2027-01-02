package studio.lunabee.nouveaurecit.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.transactions.TransactionEvent
import studio.lunabee.nouveaurecit.data.transactions.TransactionTransition
import studio.lunabee.nouveaurecit.designsystem.ConfirmDialog
import studio.lunabee.nouveaurecit.designsystem.PrimaryButton
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing

/**
 * `TransactionActionsBar`: the step forward when my side has one, a message, and behind « Plus d'actions » the way
 * out — refusing or cancelling, one at most whatever the state —, which asks first.
 */
@Composable
internal fun TransactionActionsBar(
    transitions: List<TransactionTransition>,
    isActing: Boolean,
    onEvent: (TransactionEvent) -> Unit,
    onMessage: () -> Unit,
) {
    val forward: TransactionEvent? = transitions.map { it.event }.firstOrNull { it.isDefault }
    val wayOut: TransactionEvent? = transitions.map { it.event }.firstOrNull { !it.isDefault }
    var isConfirming: Boolean by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(RecitTheme.colors.backgroundDefault)
            .navigationBarsPadding()
            .padding(horizontal = Spacing.medium, vertical = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (forward != null) {
            PrimaryButton(
                text = stringResource(forward.label),
                onClick = { onEvent(forward) },
                enabled = !isActing,
                modifier = Modifier.weight(1f).testTag("e2e.transaction.forward"),
            )
        }
        RoundAction(
            painter = rememberVectorPainter(Icons.Outlined.Email),
            label = stringResource(R.string.transaction_message_write),
            onClick = onMessage,
            modifier = Modifier.testTag("e2e.transaction.message"),
        )
        if (wayOut != null) {
            RoundAction(
                painter = painterResource(R.drawable.ic_more),
                label = stringResource(R.string.transaction_actions_more),
                onClick = { isConfirming = true },
                enabled = !isActing,
                modifier = Modifier.testTag("e2e.transaction.more"),
            )
        }
    }

    if (isConfirming && wayOut != null) {
        ConfirmDialog(
            title = stringResource(R.string.transaction_actions_confirm_title),
            message = stringResource(R.string.transaction_actions_confirm_message),
            confirmLabel = stringResource(wayOut.label),
            cancelLabel = stringResource(R.string.action_close),
            onConfirm = {
                isConfirming = false
                onEvent(wayOut)
            },
            onDismiss = { isConfirming = false },
        )
    }
}

/** `.buttonStyle(.circularIcon)`. */
@Composable
private fun RoundAction(
    painter: Painter,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = RecitTheme.colors.backgroundTinted,
            contentColor = RecitTheme.colors.foregroundTinted,
        ),
        modifier = modifier,
    ) {
        Icon(painter, contentDescription = label)
    }
}
