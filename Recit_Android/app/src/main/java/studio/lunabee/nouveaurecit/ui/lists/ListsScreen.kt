package studio.lunabee.nouveaurecit.ui.lists

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.RecitSearchField
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.SectionHeader
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.SyncingPlaceholder
import studio.lunabee.nouveaurecit.ui.common.LargeTitleRefreshBox
import studio.lunabee.nouveaurecit.ui.common.LocalMessenger
import studio.lunabee.nouveaurecit.ui.common.Messenger
import studio.lunabee.nouveaurecit.ui.common.RecitLargeTopBar
import studio.lunabee.nouveaurecit.ui.common.emptystate.EmptyStatePainting
import studio.lunabee.nouveaurecit.ui.common.emptystate.PaintedEmptyState
import studio.lunabee.nouveaurecit.ui.common.emptystate.PaintedEmptyStateAction
import studio.lunabee.nouveaurecit.ui.common.emptystate.PaintedEmptyStatePage
import studio.lunabee.nouveaurecit.ui.common.recitViewModel
import studio.lunabee.nouveaurecit.ui.navigation.Destination
import studio.lunabee.nouveaurecit.ui.navigation.LocalTabRouter
import studio.lunabee.nouveaurecit.ui.navigation.Navigator
import studio.lunabee.nouveaurecit.ui.navigation.TabRouter
import studio.lunabee.nouveaurecit.ui.profile.ProfileAvatarButton

/**
 * `EntityListView` — the Listes tab: the placeholder until the first lists sync, the painting of
 * feature 0106 with neither a list of mine nor one of my network's, or the lists with their covers (feature 0024) in two sections
 * (`ListsTabList`, feature 0068): « Mes listes » by name, swiped to delete, then « Dans mon réseau », my
 * friends' lists, read-only. The search filters both; pulled to refresh.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListsScreen(navigator: Navigator) {
    val viewModel: ListsViewModel = recitViewModel { ListsViewModel(it.lists, it.users, it.groups, it.entities, it.session, it.syncStatus) }
    val hasSynced: Boolean by viewModel.hasSynced.collectAsState()
    val hasSyncedNetwork: Boolean by viewModel.hasSyncedNetwork.collectAsState()
    val hasNoList: Boolean by viewModel.hasNoList.collectAsState()
    val showsHeaders: Boolean by viewModel.showsHeaders.collectAsState()
    val rows: ListsViewModel.Rows by viewModel.rows.collectAsState()
    val query: String by viewModel.query.collectAsState()
    val isRefreshing: Boolean by viewModel.isRefreshing.collectAsState()
    var showsForm: Boolean by rememberSaveable { mutableStateOf(false) }
    val scrollBehavior: TopAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val messenger: Messenger = LocalMessenger.current
    val genericError: String = stringResource(R.string.error_generic)
    val router: TabRouter = LocalTabRouter.current
    val listState: LazyListState = rememberLazyListState()
    // Without a list of mine while my friends have some, « Mes listes » keeps one row that
    // creates the first: the section says where mine will go.
    val showsMine: Boolean = rows.mine.isNotEmpty() || (showsHeaders && query.isEmpty())
    val networkHeaderIndex: Int = 1 + (if (showsMine && showsHeaders) 1 else 0) + (if (showsMine && rows.mine.isEmpty()) 1 else 0) + rows.mine.size

    // « Tout voir » of Activité's Listes récentes: « Dans mon réseau » brought into view, once it is drawn.
    LaunchedEffect(router.wantsNetworkLists, rows.network.isNotEmpty()) {
        if (rows.network.isNotEmpty() && router.consumeNetworkLists()) listState.animateScrollToItem(networkHeaderIndex)
    }

    Scaffold(
        topBar = {
            RecitLargeTopBar(
                title = stringResource(R.string.nav_lists),
                scrollBehavior = scrollBehavior,
                navigationIcon = { ProfileAvatarButton() },
                containerColor = RecitTheme.colors.backgroundDefault,
                actions = {
                    IconButton(onClick = { showsForm = true }) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_add))
                    }
                },
            )
        },
        containerColor = RecitTheme.colors.backgroundDefault,
    ) { padding ->
        LargeTitleRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = viewModel::refresh,
            scrollBehavior = scrollBehavior,
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            when {
                !hasSynced || (hasNoList && !hasSyncedNetwork) -> SyncingPlaceholder(message = stringResource(R.string.sync_loading))
                hasNoList && query.isEmpty() -> EmptyLists(onCreate = { showsForm = true })
                else -> LazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
                    item(key = "search") {
                        ListsSearchField(query = query, onQueryChange = viewModel::setQuery)
                    }
                    if (showsMine) {
                        if (showsHeaders) {
                            item(key = "header-mine") { SectionHeader(stringResource(R.string.lists_section_mine)) }
                        }
                        if (rows.mine.isEmpty()) {
                            item(key = "create") { ListsCreateRow(onClick = { showsForm = true }) }
                        }
                    }
                    items(rows.mine, key = { it.id }) { row ->
                        SwipeToDeleteRow(
                            key = row.id,
                            onDelete = { viewModel.deleteList(row.id) { messenger.showError(genericError, it.localizedMessage) } },
                            modifier = Modifier.animateItem(),
                        ) {
                            ListRow(row = row, onClick = { navigator.push(Destination.EntityList(row.id)) })
                        }
                        ListRowDivider()
                    }
                    if (rows.network.isNotEmpty()) {
                        item(key = "header-network") { SectionHeader(stringResource(R.string.lists_section_network)) }
                    }
                    items(rows.network, key = { it.id }) { row ->
                        Column(Modifier.animateItem()) {
                            ListRow(row = row, onClick = { navigator.push(Destination.EntityList(row.id)) })
                            ListRowDivider()
                        }
                    }
                }
            }
        }
    }

    if (showsForm) {
        ListFormSheet(listId = null, fileWorkUri = null, onDismiss = { showsForm = false })
    }
}

/** « Créer une liste » in the accent, heading « Mes listes » while I have none: the same form as the « + ». */
@Composable
private fun ListsCreateRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(RecitTheme.colors.backgroundDefault)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.medium, vertical = Spacing.sMedium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Add, contentDescription = null, tint = RecitTheme.colors.foregroundTinted, modifier = Modifier.size(20.dp))
        Text(
            text = stringResource(R.string.lists_empty_action_create_title),
            style = RecitTheme.typography.content300,
            color = RecitTheme.colors.foregroundTinted,
        )
    }
}

/** `.searchable(text:)`: filters the lists by name. */
@Composable
private fun ListsSearchField(query: String, onQueryChange: (String) -> Unit) {
    RecitSearchField(
        query = query,
        onQueryChange = onQueryChange,
        placeholder = stringResource(R.string.lists_search_prompt),
        clearLabel = stringResource(R.string.lists_search_clear),
        modifier = Modifier.padding(horizontal = Spacing.medium, vertical = Spacing.small),
    )
}

@Composable
private fun EmptyLists(onCreate: () -> Unit) {
    PaintedEmptyStatePage {
        PaintedEmptyState(
            painting = EmptyStatePainting.Easel,
            title = stringResource(R.string.lists_empty_heading),
            message = stringResource(R.string.empty_state_lists_message),
            primary = PaintedEmptyStateAction(stringResource(R.string.lists_empty_action_create_title), "e2e.lists.empty.create", onCreate),
        )
    }
}
