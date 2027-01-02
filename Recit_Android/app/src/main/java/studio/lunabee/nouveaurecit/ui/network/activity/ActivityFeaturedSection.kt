package studio.lunabee.nouveaurecit.ui.network.activity

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.network.NetworkFeaturedPeriod
import studio.lunabee.nouveaurecit.data.sorting.SortBook
import studio.lunabee.nouveaurecit.designsystem.CellThumbnail
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.ThumbnailShape
import studio.lunabee.nouveaurecit.designsystem.ThumbnailSize
import studio.lunabee.nouveaurecit.ui.common.Formatting
import studio.lunabee.nouveaurecit.ui.sort.SortCover

/**
 * `ActivityFeaturedSection`: « Le livre du mois » — the work with the best score over the last 30 days, the days
 * counted, its cover centred, its title, then the friends who hold it and how many lists cite it. Opens the work.
 */
@Composable
internal fun ActivityFeaturedSection(work: ActivityEntity, holders: List<UserEntity>, period: NetworkFeaturedPeriod, onOpen: () -> Unit) {
    val shape: Shape = RoundedCornerShape(2.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .semantics(mergeDescendants = true) {}
            .testTag("e2e.activity.featured")
            .padding(horizontal = Spacing.medium, vertical = Spacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xxSmall)) {
            Text(
                text = stringResource(R.string.activity_featured_caption),
                style = RecitTheme.typography.title50,
                color = RecitTheme.colors.foregroundDefault,
            )
            Text(
                text = periodLabel(period),
                style = RecitTheme.typography.footnote200,
                color = RecitTheme.colors.foregroundSecondary,
            )
        }
        SortCover(
            book = SortBook(id = work.entry.uri, title = work.title, coverImageUrl = work.imageUrl),
            width = CoverWidth,
            height = CoverHeight,
            modifier = Modifier.padding(vertical = Spacing.xSmall).shadow(elevation = 2.dp, shape = shape).clip(shape),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xxSmall)) {
            Text(
                text = work.title,
                style = RecitTheme.typography.content400Bold,
                color = RecitTheme.colors.foregroundDefault,
                textAlign = TextAlign.Center,
            )
            if (!work.subtitle.isNullOrEmpty()) {
                Text(
                    text = work.subtitle,
                    style = RecitTheme.typography.content200,
                    color = RecitTheme.colors.foregroundSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        FeaturedHolders(holders = holders, copyCount = work.entry.copyCount, listCount = work.entry.listCount)
    }
}

/** « du 12 au 18 décembre », or « du 28 novembre au 4 décembre » when the days fall in two months. */
@Composable
private fun periodLabel(period: NetworkFeaturedPeriod): String =
    if (period.withinOneMonth) {
        stringResource(
            R.string.activity_featured_period_month,
            period.start.dayOfMonth.toString(),
            period.end.dayOfMonth.toString(),
            Formatting.month(period.end),
        )
    } else {
        stringResource(R.string.activity_featured_period, Formatting.dayAndMonth(period.start), Formatting.dayAndMonth(period.end))
    }

/**
 * `ActivityFeaturedHolders`: up to four of the friends who hold the work, overlapping, then « Chez N ami·es · dans M
 * listes », each half left out when it is zero.
 */
@Composable
private fun FeaturedHolders(holders: List<UserEntity>, copyCount: Int, listCount: Int) {
    val summary: String = listOfNotNull(
        if (copyCount > 0) pluralStringResource(R.plurals.activity_featured_holders, copyCount, copyCount) else null,
        if (listCount > 0) pluralStringResource(R.plurals.activity_featured_lists, listCount, listCount) else null,
    ).joinToString(" · ")
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small), verticalAlignment = Alignment.CenterVertically) {
        if (holders.isNotEmpty()) {
            Row(
                modifier = Modifier.clearAndSetSemantics {},
                horizontalArrangement = Arrangement.spacedBy(-ThumbnailSize.XSmall.width / 4),
            ) {
                holders.take(AVATAR_LIMIT).forEach { holder ->
                    CellThumbnail(url = holder.avatarUrl, size = ThumbnailSize.XSmall, shape = ThumbnailShape.Circle, fallbackName = holder.username)
                }
            }
        }
        Text(text = summary, style = RecitTheme.typography.caption200, color = RecitTheme.colors.foregroundSecondary)
    }
}

private const val AVATAR_LIMIT: Int = 4
private val CoverWidth: Dp = 176.dp
private val CoverHeight: Dp = 264.dp
