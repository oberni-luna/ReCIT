package studio.lunabee.nouveaurecit.ui.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import studio.lunabee.nouveaurecit.AppContainer
import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.ui.common.RecitTopBar
import studio.lunabee.nouveaurecit.ui.common.recitViewModel
import studio.lunabee.nouveaurecit.ui.navigation.Destination
import studio.lunabee.nouveaurecit.ui.navigation.Navigator

/**
 * `SearchAllMatchesView` — « Tout voir »: every match of one section for the query, found by the same rule as the
 * capped section so the two never disagree, in the same rows.
 */
@Composable
fun LocalSearchResultsScreen(destination: Destination.LocalSearchResults, navigator: Navigator) {
    when (destination.kind) {
        LocalSearchKind.Books -> {
            val viewModel: LocalBookResultsViewModel = recitViewModel(key = "localBooks:${destination.query}") {
                LocalBookResultsViewModel(it, destination.query)
            }
            val state: LocalBookResultsViewModel.State by viewModel.state.collectAsStateWithLifecycle()
            AllMatchesList(destination.kind, state.items, id = { it.item.id }, onBack = navigator::pop) {
                SearchBookRow(row = it, myUserId = state.myUserId, onPush = navigator::push)
            }
        }
        LocalSearchKind.Lists -> {
            val sections: LocalSearchSections = everyMatch(destination.query)
            AllMatchesList(destination.kind, sections.lists.items, id = { it.id }, onBack = navigator::pop) {
                SearchListRow(row = it, background = RecitTheme.colors.backgroundDefault, onPush = navigator::push)
            }
        }
        LocalSearchKind.Friends -> {
            val sections: LocalSearchSections = everyMatch(destination.query)
            AllMatchesList(destination.kind, sections.friends.items, id = { it.id }, onBack = navigator::pop) {
                SearchFriendRow(user = it, progress = sections.syncProgress[it.id], onPush = navigator::push)
            }
        }
        LocalSearchKind.Groups -> {
            val sections: LocalSearchSections = everyMatch(destination.query)
            AllMatchesList(destination.kind, sections.groups.items, id = { it.id }, onBack = navigator::pop) {
                SearchGroupRow(group = it, myUserId = sections.myUserId, onPush = navigator::push)
            }
        }
    }
}

@Composable
private fun everyMatch(query: String): LocalSearchSections {
    val viewModel: LocalMatchesViewModel = recitViewModel(key = "localMatches:$query") { LocalMatchesViewModel(it, query) }
    val sections: LocalSearchSections by viewModel.sections.collectAsStateWithLifecycle()
    return sections
}

@Composable
private fun <T> AllMatchesList(
    kind: LocalSearchKind,
    items: List<T>,
    id: (T) -> String,
    onBack: () -> Unit,
    row: @Composable (T) -> Unit,
) {
    Scaffold(
        topBar = { RecitTopBar(title = stringResource(kind.title), onBack = onBack) },
        containerColor = RecitTheme.colors.backgroundDefault,
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            items(items, key = id) { match ->
                Column(Modifier.testTag(kind.rowTag)) {
                    row(match)
                    HorizontalDivider(Modifier.padding(start = Spacing.medium), color = RecitTheme.colors.borderDefault)
                }
            }
        }
    }
}

class LocalBookResultsViewModel(container: AppContainer, query: String) : ViewModel() {
    data class State(val items: List<ItemRow>, val myUserId: String?)

    val state: StateFlow<State> = combine(container.inventory.observeAll(), container.users.myUserId) { items, myId ->
        val ranked: List<ItemRow> = myId?.let {
            InventorySearchRanking.rankItems(items, query, it, limit = InventorySearchRanking.NO_LIMIT).items
        }.orEmpty()
        State(ranked, myId)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, State(emptyList(), null))
}

class LocalMatchesViewModel(container: AppContainer, query: String) : ViewModel() {
    val sections: StateFlow<LocalSearchSections> =
        LocalSearchFeed(container, viewModelScope, flowOf(query), InventorySearchRanking.NO_LIMIT).sections
}
