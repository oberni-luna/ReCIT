package studio.lunabee.nouveaurecit.ui.book.duplicates

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.duplicates.EditionDuplicateReason
import studio.lunabee.nouveaurecit.data.duplicates.EditionDuplicates
import studio.lunabee.nouveaurecit.designsystem.CornerRadius
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing

/** `EditionDuplicatesBanner`: how many pairs « Éditions » sees, a sentence per reason, « Les comparer » and a cross. */
@Composable
internal fun EditionDuplicatesBanner(
    duplicates: EditionDuplicates,
    onCompare: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .padding(start = Spacing.medium, end = Spacing.medium, top = Spacing.medium)
            .fillMaxWidth()
            .clip(RoundedCornerShape(CornerRadius.medium))
            .background(RecitTheme.colors.backgroundTinted)
            .padding(start = Spacing.medium, top = Spacing.sMedium, bottom = Spacing.sMedium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sMedium),
    ) {
        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = RecitTheme.colors.foregroundTinted)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xSmall)) {
            val count: Int = duplicates.pairs.size
            Text(
                text = pluralStringResource(R.plurals.duplicates_banner_title, count, count),
                style = RecitTheme.typography.content300,
                color = RecitTheme.colors.foregroundDefault,
            )
            ReasonLine(R.plurals.duplicates_banner_same_isbn, duplicates.count(EditionDuplicateReason.SameIsbn))
            ReasonLine(R.plurals.duplicates_banner_probable, duplicates.count(EditionDuplicateReason.Probable))
            Text(
                text = stringResource(R.string.duplicates_banner_compare),
                style = RecitTheme.typography.footnote200Bold,
                color = RecitTheme.colors.foregroundTinted,
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onCompare)
                    .padding(vertical = Spacing.small)
                    .testTag("e2e.duplicates.compare"),
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close), tint = RecitTheme.colors.foregroundSecondary)
        }
    }
}

@Composable
private fun ReasonLine(sentence: Int, count: Int) {
    if (count == 0) return
    Text(pluralStringResource(sentence, count, count), style = RecitTheme.typography.footnote200, color = RecitTheme.colors.foregroundDefault)
}
