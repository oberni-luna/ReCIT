package studio.lunabee.nouveaurecit.ui.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import studio.lunabee.nouveaurecit.AppContainer
import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.data.db.ShelfWithItems
import studio.lunabee.nouveaurecit.data.db.UserEntity

/** `ShelfDetailView`'s state: one shelf, its copies newest first, whether it is mine, and where its owner's first sync stands. */
@OptIn(ExperimentalCoroutinesApi::class)
class ShelfViewModel(private val container: AppContainer, private val shelfId: String) : ViewModel() {
    data class State(
        val shelf: ShelfWithItems? = null,
        val books: List<ItemRow> = emptyList(),
        val isMine: Boolean = false,
        val syncState: FirstSyncState = FirstSyncState.Synced,
        val isLoaded: Boolean = false,
    )

    private val shelf: SharedFlow<ShelfWithItems?> = container.shelves.observeShelf(shelfId)
        .shareIn(viewModelScope, SharingStarted.Eagerly, replay = 1)

    private val owner: Flow<UserEntity?> = shelf
        .map { it?.shelf?.ownerId }
        .distinctUntilChanged()
        .flatMapLatest { id -> id?.let(container.users::observeUser) ?: flowOf(null) }

    val state: StateFlow<State> = combine(
        shelf,
        container.users.myUserId,
        combine(owner, container.syncStatus.firstSyncProgress, FirstSyncState::of),
    ) { shelf, myId, syncState ->
        State(
            shelf = shelf,
            books = shelf?.items.orEmpty().sortedByDescending { it.item.created },
            isMine = shelf != null && shelf.shelf.ownerId == myId,
            syncState = syncState,
            isLoaded = true,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, State())

    /** Optimistic: the row leaves at once, and comes back with a snackbar if the server refuses. */
    fun remove(itemId: String) {
        viewModelScope.launch { container.shelves.removeItem(shelfId, itemId) }
    }
}
