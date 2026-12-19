package studio.lunabee.nouveaurecit.ui.network.activity

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.TintedTextButton
import studio.lunabee.nouveaurecit.ui.lists.ListRowMetaLine
import studio.lunabee.nouveaurecit.ui.sort.SortPileView

/**
 * `ActivityRecentListsSection`: Listes récentes — the lists of my friends and my groups' members, the most recently
 * created first, on two columns. A card opens the list; « Tout voir » the Lists tab on « Dans mon réseau ».
 */
@Composable
internal fun ActivityRecentListsSection(
    cards: List<ActivityListCardModel>,
    showsSeeAll: Boolean,
    onOpen: (String) -> Unit,
    onSeeAll: () -> Unit,
) {
    Column {
        ActivitySectionHeader(
            title = stringResource(R.string.activity_lists_title),
            trailing = if (showsSeeAll) {
                {
                    TintedTextButton(
                        text = stringResource(R.string.inventory_search_see_all),
                        onClick = onSeeAll,
                        modifier = Modifier.testTag("e2e.activity.lists.seeAll"),
                    )
                }
            } else {
                null
            },
        )
        Column(
            modifier = Modifier.padding(horizontal = Spacing.medium, vertical = Spacing.small),
            verticalArrangement = Arrangement.spacedBy(Spacing.large),
        ) {
            cards.chunked(COLUMNS).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.medium), verticalAlignment = Alignment.Top) {
                    pair.forEach { card ->
                        ListCard(card = card, onClick = { onOpen(card.row.id) }, modifier = Modifier.weight(1f))
                    }
                    repeat(COLUMNS - pair.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** `ActivityListCard`: one list — its first covers piled, whose it is and how much it holds, its name, the start of its description. */
@Composable
private fun ListCard(card: ActivityListCardModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .testTag("e2e.activity.list"),
        verticalArrangement = Arrangement.spacedBy(Spacing.xSmall),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            SortPileView(pile = card.pile, width = maxWidth)
        }
        ListRowMetaLine(card.row)
        Text(
            text = card.row.name,
            style = RecitTheme.typography.content400Bold,
            color = RecitTheme.colors.foregroundDefault,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (card.row.explanation.isNotEmpty()) {
            Text(
                text = card.row.explanation,
                style = RecitTheme.typography.content200,
                color = RecitTheme.colors.foregroundSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val COLUMNS: Int = 2
