package studio.lunabee.nouveaurecit.ui.network

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.SyncStatus
import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.data.db.ShelfWithItems
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.transactions.TransactionSections
import studio.lunabee.nouveaurecit.ui.common.CapsuleTab
import studio.lunabee.nouveaurecit.ui.lists.ListRowModel
import studio.lunabee.nouveaurecit.ui.navigation.Destination
import studio.lunabee.nouveaurecit.ui.navigation.Navigator

/**
 * `UserDetailView` + `UserProfilePager` (iOS features 0064, 0066, 0067), shaped like the Contacts card of
 * Messages: the header over pages side by side, each scrolling on its own — Inventaire, Listes,
 * Échanges, Présentation for a friend, the same without Échanges for me (feature 0086), one page for anyone else. A swipe turns the page and the capsule
 * follows the finger; the header folds by the page on screen, blended between two pages mid-swipe.
 */
@Composable
internal fun UserProfile(
    user: UserEntity,
    isMe: Boolean,
    showsTabs: Boolean,
    viewModel: UserViewModel,
    navigator: Navigator,
    onAskToAdd: () -> Unit,
    bottomPadding: Dp,
) {
    val tabs: List<UserProfileTab> = if (showsTabs) UserProfileTab.pages(isMine = isMe) else emptyList()
    val pageCount: Int = tabs.size.coerceAtLeast(1)
    val pagerState: PagerState = rememberPagerState { pageCount }
    val pageStates: List<LazyListState> = List(pageCount) { index -> key(index) { rememberLazyListState() } }
    val metrics: UserProfileHeaderMetrics = rememberUserProfileHeaderMetrics()
    val density: Density = LocalDensity.current
    val distance: Float = with(density) { metrics.foldDistance.toPx() }
    val collapse: ProfileHeaderCollapse = remember(distance) { ProfileHeaderCollapse(distance) }
    val position: () -> Float = { pagerState.currentPage + pagerState.currentPageOffsetFraction }
    val progress: State<Float> = remember(collapse, pageStates) {
        derivedStateOf { collapse.progress(pageStates.map { it.headerOffset() }, position()) }
    }
    val backdrop: State<Float> = remember(collapse, pageStates) {
        derivedStateOf {
            ProfileHeaderCollapse.blend(pageStates.map { if (collapse.isContentUnder(it.headerOffset())) 1f else 0f }, position())
        }
    }
    val items: List<ItemRow> by viewModel.items.collectAsStateWithLifecycle()
    val shelves: List<ShelfWithItems> by viewModel.shelves.collectAsStateWithLifecycle()
    val localCount: Int by viewModel.localItemCount.collectAsStateWithLifecycle()
    val syncProgress: Map<String, SyncStatus.Progress> by viewModel.firstSyncProgress.collectAsStateWithLifecycle()
    val lists: List<ListRowModel> by viewModel.lists.collectAsStateWithLifecycle()
    val listsLoad: UserListsLoad by viewModel.listsLoad.collectAsStateWithLifecycle()
    val transactions: TransactionSections by viewModel.transactions.collectAsStateWithLifecycle()
    val myUserId: String? by viewModel.myUserId.collectAsStateWithLifecycle()
    val syncState: FirstSyncState = FirstSyncState.of(user.lastInventorySync, syncProgress[user.id])
    // Mine is synced whole and kept in step locally; anyone else's count is the server's snapshot.
    val itemCount: Int = if (isMe && user.lastInventorySync != null) localCount else user.itemCount
    var expandedHeaderHeight: Int by remember { mutableIntStateOf(0) }
    val headerRoom: Dp = with(density) { expandedHeaderHeight.toDp() }.coerceAtLeast(metrics.topExpanded)

    Box(Modifier.fillMaxSize()) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            UserProfilePage(
                state = pageStates[page],
                collapse = collapse,
                headerRoom = headerRoom,
                bottomPadding = bottomPadding,
            ) {
                when (tabs.getOrNull(page)) {
                    null -> userClosedItems(user = user, actions = viewModel.actions, onAskToAdd = onAskToAdd)
                    UserProfileTab.Inventory -> userInventoryItems(user, shelves, items, syncState, navigator)
                    UserProfileTab.Lists -> userListsItems(user, lists, listsLoad) { navigator.push(Destination.EntityList(it)) }
                    UserProfileTab.Transactions -> userTransactionsItems(user, transactions, myUserId) {
                        navigator.push(Destination.Transaction(it))
                    }
                    UserProfileTab.Presentation -> userPresentationItems(user)
                }
            }
        }
        UserProfileHeader(
            user = user,
            progress = { progress.value },
            backdrop = { backdrop.value },
            metrics = metrics,
            tabs = tabs.map { tab ->
                when (tab) {
                    UserProfileTab.Inventory -> inventoryTab(itemCount)
                    UserProfileTab.Lists -> listsTab(lists.size, listsLoad)
                    UserProfileTab.Transactions -> transactionsTab(transactions, myUserId)
                    UserProfileTab.Presentation -> CapsuleTab(stringResource(R.string.network_user_tab_presentation))
                }
            },
            pagerState = pagerState,
            // The header's height at rest, whatever the fold it was measured at: folding takes the fold's
            // whole distance off it, its top rising and its picture and name shrinking.
            onHeightChange = { height -> expandedHeaderHeight = (height + distance * progress.value).toInt() },
        )
    }
}

/** « Inventaire • 540 ». */
@Composable
private fun inventoryTab(itemCount: Int): CapsuleTab = CapsuleTab(
    label = stringResource(R.string.network_user_tab_inventory, itemCount),
    description = pluralStringResource(R.plurals.network_user_tab_inventory_description, itemCount, itemCount),
)

/** « Listes • 4 » — « Listes » alone while the first fetch runs with nothing stored. */
@Composable
private fun listsTab(listCount: Int, listsLoad: UserListsLoad): CapsuleTab =
    if (listCount == 0 && listsLoad == UserListsLoad.Loading) {
        CapsuleTab(stringResource(R.string.network_user_tab_lists_loading))
    } else {
        CapsuleTab(
            label = stringResource(R.string.network_user_tab_lists, listCount),
            description = stringResource(R.string.network_user_tab_lists_description, listCount),
        )
    }

/** `UserTransactionsTabTitle`: « Échanges • 3 », and a dot while one waits to be read on my side. */
@Composable
private fun transactionsTab(sections: TransactionSections, myUserId: String?): CapsuleTab {
    val hasUnread: Boolean = sections.hasUnread(myUserId)
    return CapsuleTab(
        label = stringResource(R.string.user_transactions_tab, sections.count),
        description = stringResource(
            if (hasUnread) R.string.user_transactions_tab_description_unread else R.string.user_transactions_tab_description,
            sections.count,
        ),
        hasDot = hasUnread,
    )
}
