package studio.lunabee.nouveaurecit.ui.network.activity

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.SyncingInlineRow
import studio.lunabee.nouveaurecit.ui.common.emptystate.EmptyStatePainting
import studio.lunabee.nouveaurecit.ui.common.emptystate.PaintedEmptyState
import studio.lunabee.nouveaurecit.ui.common.emptystate.PaintedEmptyStateAction
import studio.lunabee.nouveaurecit.ui.navigation.BookAnchor
import studio.lunabee.nouveaurecit.ui.navigation.Destination
import studio.lunabee.nouveaurecit.ui.navigation.LocalTabRouter
import studio.lunabee.nouveaurecit.ui.navigation.Navigator
import studio.lunabee.nouveaurecit.ui.navigation.TabRouter
import studio.lunabee.nouveaurecit.ui.network.groups.GroupsLoadFailed

/**
 * `NetworkActivityView` + `ActivitySections`: Réseau › Activité. With neither friends nor groups in the store
 * ([activity] `null`), what [absence] says: the syncing row while my network is first read, a sentence when my groups
 * could not be, or a painting alone. Else À la une, Nouveautés, the palmarès and Listes récentes, each left out when empty.
 */
@Composable
internal fun ActivitySections(activity: NetworkActivity?, absence: NetworkAbsence, navigator: Navigator) {
    val router: TabRouter = LocalTabRouter.current
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Spacing.large)) {
        when (activity) {
            null -> when (absence) {
                NetworkAbsence.Syncing -> item(key = "syncing") {
                    SyncingInlineRow(message = stringResource(R.string.sync_loading), modifier = Modifier.padding(horizontal = Spacing.medium))
                }
                NetworkAbsence.GroupsFailed -> item(key = "failed") { GroupsLoadFailed() }
                NetworkAbsence.Empty -> item(key = "empty") {
                    NoNetwork(
                        onAddFriends = { navigator.push(Destination.AddFriends) },
                        onFindGroup = { navigator.push(Destination.FindGroups) },
                    )
                }
            }
            else -> {
                val featured: ActivityFeatured? = activity.featured
                if (featured != null) {
                    item(key = "featured") {
                        ActivityFeaturedSection(
                            work = featured.entity,
                            holders = featured.holders,
                            period = featured.period,
                            onOpen = { navigator.push(featured.entity.destination) },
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

@Composable
private fun NoNetwork(onAddFriends: () -> Unit, onFindGroup: () -> Unit) {
    PaintedEmptyState(
        painting = EmptyStatePainting.DrawingRoom,
        title = stringResource(R.string.empty_state_activity_title),
        message = stringResource(R.string.empty_state_activity_message),
        primary = PaintedEmptyStateAction(stringResource(R.string.network_add_friends), "e2e.activity.empty.addFriends", onAddFriends),
        secondary = PaintedEmptyStateAction(stringResource(R.string.network_join_group), "e2e.activity.empty.findGroups", onFindGroup),
    )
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
