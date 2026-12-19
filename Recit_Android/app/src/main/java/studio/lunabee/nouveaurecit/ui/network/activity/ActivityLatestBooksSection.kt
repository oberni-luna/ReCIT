package studio.lunabee.nouveaurecit.ui.network.activity

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.data.sorting.DeterministicTilt
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.TintedTextButton
import studio.lunabee.nouveaurecit.ui.search.CarouselCover
import studio.lunabee.nouveaurecit.ui.search.FriendsCarouselMetrics

/**
 * `ActivityLatestBooksSection`: Nouveautés — my friends' copies, the most recently added first, in the cards of
 * « Chez mes amis », each saying whose it is. A card opens the book; « Tout voir » every one of them.
 */
@Composable
internal fun ActivityLatestBooksSection(items: List<ItemRow>, showsSeeAll: Boolean, onOpen: (String) -> Unit, onSeeAll: () -> Unit) {
    Column {
        ActivitySectionHeader(
            title = stringResource(R.string.activity_latest_title),
            trailing = if (showsSeeAll) {
                {
                    TintedTextButton(
                        text = stringResource(R.string.inventory_search_see_all),
                        onClick = onSeeAll,
                        modifier = Modifier.testTag("e2e.activity.latestBooks.seeAll"),
                    )
                }
            } else {
                null
            },
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val metrics: FriendsCarouselMetrics = FriendsCarouselMetrics(maxWidth.value)
            LazyRow(
                contentPadding = PaddingValues(horizontal = FriendsCarouselMetrics.MARGIN.dp, vertical = Spacing.small),
                horizontalArrangement = Arrangement.spacedBy(FriendsCarouselMetrics.SPACING.dp),
                verticalAlignment = Alignment.Top,
            ) {
                items(items, key = { it.item.id }) { row ->
                    LatestBookCard(row = row, metrics = metrics, onOpen = { onOpen(row.item.id) })
                }
            }
        }
    }
}

/**
 * `ActivityLatestBookCard`: one book of Nouveautés — its cover, its title on two lines at most, then « chez Camille »
 * right under it, level; only the cover leans a little, always the same way for the same copy.
 */
@Composable
private fun LatestBookCard(row: ItemRow, metrics: FriendsCarouselMetrics, onOpen: () -> Unit) {
    val owner: String? = row.owner?.username
    val spoken: String = if (owner != null) stringResource(R.string.inventory_search_friends_section_cover, row.title, owner) else row.title
    Column(
        modifier = Modifier
            .width(metrics.cardWidth.dp)
            .clickable(onClick = onOpen)
            .clearAndSetSemantics {
                contentDescription = spoken
                testTag = "e2e.activity.latestBook"
                onClick {
                    onOpen()
                    true
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xSmall),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(FriendsCarouselMetrics.ART_HEIGHT.dp)
                .rotate(DeterministicTilt.degrees(row.item.id, TILT_AMPLITUDE).toFloat()),
            contentAlignment = Alignment.Center,
        ) {
            CarouselCover(row = row, width = metrics.coverWidth.dp, height = metrics.coverHeight.dp)
        }
        Column(modifier = Modifier.padding(horizontal = Spacing.small), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = row.title,
                style = RecitTheme.typography.content300,
                color = RecitTheme.colors.foregroundDefault,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (owner != null) {
                Text(
                    text = stringResource(R.string.activity_latest_owner, owner),
                    style = RecitTheme.typography.footnote200,
                    color = RecitTheme.colors.foregroundSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The widest a cover leans, either way: twice a paper label's. */
private const val TILT_AMPLITUDE: Double = 2.0
