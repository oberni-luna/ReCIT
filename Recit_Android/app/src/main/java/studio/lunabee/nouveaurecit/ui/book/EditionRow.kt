package studio.lunabee.nouveaurecit.ui.book

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.duplicates.EditionDuplicateTag
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.TagLabel
import studio.lunabee.nouveaurecit.designsystem.TagStyle
import studio.lunabee.nouveaurecit.ui.common.BookRow

/**
 * `EditionCell`: an edition's title, « publisher · collection · year », then its ISBN, or « Sans ISBN », and its tag —
 * under it when the line no longer fits. [copyCount] is the duplicate review's, where it helps choose.
 */
@Composable
internal fun EditionRow(
    row: EditionListing.Row,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    copyCount: Int? = null,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    BookRow(
        title = row.title,
        imageUrl = row.image,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        trailing = trailing,
        footer = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xSmall)) {
                val copies: String? = copyCount?.let { pluralStringResource(R.plurals.duplicates_copies, it, it) }
                listOfNotNull(row.details, copies).takeIf { it.isNotEmpty() }?.let { details ->
                    Text(details.joinToString(" · "), style = RecitTheme.typography.content300, color = RecitTheme.colors.foregroundSecondary)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xSmall),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = row.isbn?.let { stringResource(R.string.edition_isbn, it) } ?: stringResource(R.string.edition_no_isbn),
                        style = RecitTheme.typography.footnote200Bold,
                        color = RecitTheme.colors.foregroundDefault,
                    )
                    row.tag?.let { DuplicateTagLabel(it) }
                }
            }
        },
    )
}

/** `EditionDuplicateTagLabel`: the reported one is grey, with a clock, since it waits on inventaire.io's team. */
@Composable
private fun DuplicateTagLabel(tag: EditionDuplicateTag) = when (tag) {
    EditionDuplicateTag.SameIsbn -> TagLabel(stringResource(R.string.duplicates_tag_same_isbn), icon = Icons.Outlined.ErrorOutline)
    EditionDuplicateTag.Probable -> TagLabel(stringResource(R.string.duplicates_tag_probable), icon = Icons.Outlined.ErrorOutline)
    EditionDuplicateTag.Reported -> TagLabel(
        text = stringResource(R.string.duplicates_tag_reported),
        style = TagStyle.Secondary,
        icon = Icons.Outlined.Schedule,
    )
}
