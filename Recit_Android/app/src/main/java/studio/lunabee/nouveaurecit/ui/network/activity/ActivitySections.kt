package studio.lunabee.nouveaurecit.ui.network.activity

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.network.NetworkFeaturedPeriod
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.SyncingInlineRow
import studio.lunabee.nouveaurecit.ui.navigation.BookAnchor
import studio.lunabee.nouveaurecit.ui.navigation.Destination
import studio.lunabee.nouveaurecit.ui.navigation.LocalTabRouter
import studio.lunabee.nouveaurecit.ui.navigation.Navigator
import studio.lunabee.nouveaurecit.ui.navigation.TabRouter
import studio.lunabee.nouveaurecit.ui.search.SearchFriendsInvitationTag

/**
 * `NetworkActivityView` + `ActivitySections`: Réseau › Activité — the syncing row while my network is first read
 * ([isSyncing]), the paper tag of « Chez mes amis » alone when I have neither friends nor groups ([activity] `null`),
 * else À la une, Nouveautés, the palmarès and Listes récentes, each left out when empty.
 */
@Composable
internal fun ActivitySections(activity: NetworkActivity?, isSyncing: Boolean, navigator: Navigator) {
    val router: TabRouter = LocalTabRouter.current
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Spacing.large)) {
        when {
            isSyncing -> item(key = "syncing") {
                SyncingInlineRow(message = stringResource(R.string.sync_loading), modifier = Modifier.padding(horizontal = Spacing.medium))
            }
            activity == null -> item(key = "invitation") {
                Box(Modifier.fillMaxWidth().padding(vertical = Spacing.large), contentAlignment = Alignment.Center) {
                    SearchFriendsInvitationTag(
                        onClick = { navigator.push(Destination.AddFriends) },
                        modifier = Modifier.testTag("e2e.activity.invitation"),
                    )
                }
            }
            else -> {
                val featured: ActivityEntity? = activity.featured
                val period: NetworkFeaturedPeriod? = activity.featuredPeriod
                if (featured != null && period != null) {
                    item(key = "featured") {
                        ActivityFeaturedSection(
                            work = featured,
                            holders = activity.featuredHolders,
                            period = period,
                            onOpen = { navigator.push(featured.destination) },
                        )
                    }
                }
                if (activity.latestBooks.isNotEmpty()) {
                    item(key = "latest") {
                        ActivityLatestBooksSection(
                            items = activity.latestBooks,
                            showsSeeAll = activity.hasMoreLatestBooks,
                            onOpen = { navigator.push(Destination.Book(BookAnchor.Item(it))) },
                            onSeeAll = { navigator.push(Destination.FriendsLatestBooks) },
                        )
                    }
                }
                if (activity.podiumWorks.isNotEmpty()) {
                    item(key = "podium") {
                        ActivityPodiumSection(
                            works = activity.podiumWorks,
                            authors = activity.podiumAuthors,
                            onOpen = { navigator.push(it.destination) },
                        )
                    }
                }
                if (activity.recentLists.isNotEmpty()) {
                    item(key = "lists") {
                        ActivityRecentListsSection(
                            cards = activity.recentLists,
                            showsSeeAll = activity.hasMoreLists,
                            onOpen = { navigator.push(Destination.EntityList(it)) },
                            onSeeAll = router::openNetworkLists,
                        )
                    }
                }
            }
        }
    }
}

/** `ActivitySectionHeader`: a section's title, and what acts on it at the trailing edge — « Tout voir », or the palmarès' toggle. */
@Composable
internal fun ActivitySectionHeader(title: String, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.medium, end = Spacing.xSmall, top = Spacing.large, bottom = Spacing.xSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = RecitTheme.typography.title50,
            color = RecitTheme.colors.foregroundDefault,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing?.invoke()
    }
}
