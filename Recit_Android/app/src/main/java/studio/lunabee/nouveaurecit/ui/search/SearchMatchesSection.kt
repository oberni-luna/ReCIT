package studio.lunabee.nouveaurecit.ui.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.SectionHeader
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.TintedTextButton
import studio.lunabee.nouveaurecit.designsystem.groupedCell
import studio.lunabee.nouveaurecit.ui.navigation.Destination

/**
 * `SearchMatchesSection`: one section of what the phone holds, as an inset-grouped card — nothing at all without a
 * match, « Tout voir » in its header only when the cap hides some.
 */
internal fun <T> LazyListScope.searchMatchesSection(
    kind: LocalSearchKind,
    query: String,
    matches: LocalSearchMatches<T>,
    id: (T) -> String,
    onPush: (Destination) -> Unit,
    row: @Composable (T) -> Unit,
) {
    if (matches.items.isEmpty()) return
    item(key = "local.$kind.header") {
        SectionHeader(
            title = stringResource(kind.title),
            modifier = Modifier.padding(horizontal = Spacing.medium),
            trailing = if (matches.isCapped) {
                {
                    TintedTextButton(
                        text = stringResource(R.string.inventory_search_see_all),
                        onClick = { onPush(Destination.LocalSearchResults(query, kind)) },
                        modifier = Modifier.testTag(kind.seeAllTag),
                    )
                }
            } else {
                null
            },
        )
    }
    itemsIndexed(matches.items, key = { _, match -> "local.$kind.${id(match)}" }) { index, match ->
        Column(
            Modifier
                .groupedCell(index, matches.items.size, RecitTheme.colors.backgroundGroupedCell)
                .testTag(kind.rowTag),
        ) {
            row(match)
            if (index < matches.items.lastIndex) {
                HorizontalDivider(Modifier.padding(start = Spacing.medium), color = RecitTheme.colors.borderDefault)
            }
        }
    }
}

/** `SearchListsFriendsGroupsSections`: Listes, Ami·es, then Groupes, after the books. */
internal fun LazyListScope.searchListsFriendsGroupsSections(
    sections: LocalSearchSections,
    onPush: (Destination) -> Unit,
) {
    searchMatchesSection(LocalSearchKind.Lists, sections.query, sections.lists, id = { it.id }, onPush = onPush) {
        SearchListRow(row = it, background = RecitTheme.colors.backgroundGroupedCell, onPush = onPush)
    }
    searchMatchesSection(LocalSearchKind.Friends, sections.query, sections.friends, id = { it.id }, onPush = onPush) {
        SearchFriendRow(user = it, progress = sections.syncProgress[it.id], onPush = onPush)
    }
    searchMatchesSection(LocalSearchKind.Groups, sections.query, sections.groups, id = { it.id }, onPush = onPush) {
        SearchGroupRow(group = it, myUserId = sections.myUserId, onPush = onPush)
    }
}
