package studio.lunabee.nouveaurecit.ui.book.duplicates

import android.icu.text.ListFormatter
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.TextLocale
import studio.lunabee.nouveaurecit.data.duplicates.EditionComparison
import studio.lunabee.nouveaurecit.data.duplicates.EditionDuplicateReason
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.SectionHeader
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.WithLabel
import studio.lunabee.nouveaurecit.ui.book.CellSurface
import studio.lunabee.nouveaurecit.ui.book.EditionRow

/**
 * `EditionDuplicatePairForm`: the two editions, the one kept checked, and « Ce qui diffère ». A Wikidata edition is
 * always the one kept, so the other cannot be checked, and the note says why.
 */
@Composable
internal fun EditionDuplicatePairForm(review: EditionDuplicateReview, isEnabled: Boolean, onKeep: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Spacing.large)) {
        item(key = "choices-header") {
            SectionHeader(
                stringResource(
                    when (review.pair.reason) {
                        EditionDuplicateReason.SameIsbn -> R.string.duplicates_review_header_same_isbn
                        EditionDuplicateReason.Probable -> R.string.duplicates_review_header_probable
                    },
                ),
            )
        }
        items(review.choices, key = { it.facts.uri }) { choice ->
            EditionRow(
                row = choice.row,
                onClick = { onKeep(choice.facts.uri) },
                enabled = isEnabled && choice.canBeKept,
                copyCount = choice.copyCount,
                trailing = { KeptMark(choice.isKept) },
                modifier = Modifier
                    .background(RecitTheme.colors.backgroundFormCell)
                    .semantics {
                        role = Role.RadioButton
                        selected = choice.isKept
                    }
                    .testTag("e2e.duplicates.keep"),
            )
        }
        item(key = "choices-note") {
            val keepsWikidata: Boolean = review.pair.editions.any { it.isWikidata }
            Footnote(stringResource(if (keepsWikidata) R.string.duplicates_review_keep_note_wikidata else R.string.duplicates_review_keep_note))
        }
        item(key = "differences-header") { SectionHeader(stringResource(R.string.duplicates_review_differences)) }
        if (review.comparison.differences.isEmpty()) {
            item(key = "no-difference") {
                CellSurface {
                    Text(
                        stringResource(R.string.duplicates_review_no_difference),
                        style = RecitTheme.typography.content300,
                        color = RecitTheme.colors.foregroundSecondary,
                    )
                }
            }
        }
        items(review.comparison.differences, key = { it.property }) { DifferenceRow(it) }
        item(key = "differences-note") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                SameProperties(review.comparison.sameProperties)
                Footnote(stringResource(R.string.duplicates_review_public_note))
            }
        }
    }
}

@Composable
private fun KeptMark(isKept: Boolean) {
    Icon(
        imageVector = if (isKept) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
        contentDescription = null,
        tint = if (isKept) RecitTheme.colors.foregroundTinted else RecitTheme.colors.foregroundSecondary,
    )
}

/** « 542 · — », a missing value as a dash. */
@Composable
private fun DifferenceRow(row: EditionComparison.Row) {
    CellSurface {
        WithLabel(label = stringResource(label(row.property))) {
            Text(
                text = "${valueText(row.property, row.first)}  ·  ${valueText(row.property, row.second)}",
                style = RecitTheme.typography.content300,
                color = RecitTheme.colors.foregroundDefault,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun valueText(property: EditionComparison.Property, value: EditionComparison.Value?): String = when (value) {
    null -> "—"
    is EditionComparison.Value.Cover -> stringResource(if (value.isThere) R.string.duplicates_cover_yes else R.string.duplicates_cover_no)
    is EditionComparison.Value.Text ->
        if (property == EditionComparison.Property.Title) stringResource(R.string.duplicates_review_quoted, value.text) else value.text
}

@Composable
private fun SameProperties(properties: List<EditionComparison.Property>) {
    if (properties.isEmpty()) return
    val names: List<String> = properties.map { stringResource(inlineName(it)) }
    Footnote(stringResource(R.string.duplicates_review_same, ListFormatter.getInstance(TextLocale.current).format(names)))
}

@Composable
private fun Footnote(text: String) {
    Text(
        text = text,
        style = RecitTheme.typography.footnote200,
        color = RecitTheme.colors.foregroundSecondary,
        modifier = Modifier.fillMaxWidth().padding(start = Spacing.medium, end = Spacing.medium, top = Spacing.small),
    )
}

@StringRes
private fun label(property: EditionComparison.Property): Int = when (property) {
    EditionComparison.Property.Title -> R.string.duplicates_property_title
    EditionComparison.Property.Isbn -> R.string.duplicates_property_isbn
    EditionComparison.Property.Publisher -> R.string.duplicates_property_publisher
    EditionComparison.Property.PublicationDate -> R.string.duplicates_property_publication_date
    EditionComparison.Property.Pages -> R.string.duplicates_property_pages
    EditionComparison.Property.Cover -> R.string.duplicates_property_cover
    EditionComparison.Property.Language -> R.string.duplicates_property_language
    EditionComparison.Property.Work -> R.string.duplicates_property_work
}

/** The property's name inside a sentence: « couverture », not « Couverture ». */
@StringRes
private fun inlineName(property: EditionComparison.Property): Int = when (property) {
    EditionComparison.Property.Title -> R.string.duplicates_property_inline_title
    EditionComparison.Property.Isbn -> R.string.duplicates_property_isbn
    EditionComparison.Property.Publisher -> R.string.duplicates_property_inline_publisher
    EditionComparison.Property.PublicationDate -> R.string.duplicates_property_inline_publication_date
    EditionComparison.Property.Pages -> R.string.duplicates_property_inline_pages
    EditionComparison.Property.Cover -> R.string.duplicates_property_inline_cover
    EditionComparison.Property.Language -> R.string.duplicates_property_inline_language
    EditionComparison.Property.Work -> R.string.duplicates_property_inline_work
}
