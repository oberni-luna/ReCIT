package studio.lunabee.nouveaurecit.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.groupedCell

/**
 * `SearchAddEditionRow`: « Ajouter une édition », a card of its own closing inventaire.io's answer, results or none —
 * a result may not be the book searched for. It opens « Nouveau livre » on the query.
 */
@Composable
internal fun SearchAddEditionRow(onClick: () -> Unit) {
    Text(
        text = stringResource(R.string.search_results_add_edition),
        style = RecitTheme.typography.action300,
        color = RecitTheme.colors.foregroundTinted,
        modifier = Modifier
            .padding(vertical = Spacing.large)
            .groupedCell(index = 0, count = 1, color = RecitTheme.colors.backgroundGroupedCell)
            .testTag("e2e.searchAddEdition")
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.medium, vertical = Spacing.sMedium),
    )
}
