package studio.lunabee.nouveaurecit.ui.inventory

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.SyncingInlineRow

/**
 * What stands where books are missing because their owner's first sync is not over: the syncing row while it runs,
 * « En attente » without a spinner while it does not — its turn has not come, or it failed.
 */
@Composable
internal fun PendingBooks(syncState: FirstSyncState, modifier: Modifier = Modifier) {
    when (syncState) {
        FirstSyncState.Synced -> Unit
        FirstSyncState.Waiting -> Text(
            text = stringResource(R.string.inventory_sync_waiting),
            style = RecitTheme.typography.content300,
            color = RecitTheme.colors.foregroundSecondary,
            modifier = modifier.fillMaxWidth().padding(Spacing.medium),
        )
        is FirstSyncState.Running -> SyncingInlineRow(
            message = stringResource(R.string.sync_loading),
            modifier = modifier.padding(horizontal = Spacing.medium, vertical = Spacing.small),
        )
    }
}
