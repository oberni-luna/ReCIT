package studio.lunabee.nouveaurecit.ui.network.groups

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing

/** My groups could not be read, on Groupes and on Activité: pulling down tries again. */
@Composable
internal fun GroupsLoadFailed() {
    Text(
        text = stringResource(R.string.groups_load_failed),
        style = RecitTheme.typography.content300,
        color = RecitTheme.colors.foregroundSecondary,
        modifier = Modifier.fillMaxWidth().padding(Spacing.medium),
    )
}
