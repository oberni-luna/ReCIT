package studio.lunabee.nouveaurecit.ui.book

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import studio.lunabee.nouveaurecit.AppContainer
import studio.lunabee.nouveaurecit.data.SyncStatus
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.user.SenderCardState
import studio.lunabee.nouveaurecit.ui.network.RelationActions

/** The « Partagé par » card: who sent the book's link, and what it offers. */
data class BookSenderCard(val sender: UserEntity, val state: SenderCardState)

/**
 * `BookSenderSection` and `BookSenderCardSection`'s reads: the reader [username] names, asked of inventaire.io once my
 * relations have landed — before, they would read as a stranger —, then read from Room, so that the card follows the
 * relation. No card when inventaire.io knows no such reader, or cannot be asked.
 */
class BookSenderViewModel(
    private val container: AppContainer,
    private val username: String,
) : ViewModel() {
    private val relationsAreSynced: Flow<Boolean> = container.syncStatus.hasCompletedFirstSync(SyncStatus.Domain.Community)

    private val senderId: MutableStateFlow<String?> = MutableStateFlow(null)

    private val sender: Flow<UserEntity?> = senderId.flatMapLatest { id -> id?.let(container.users::observeUser) ?: flowOf(null) }

    val card: StateFlow<BookSenderCard?> = combine(sender, container.users.myUserId, relationsAreSynced) { user, myUserId, areSynced ->
        user?.let { found ->
            SenderCardState.of(found.id, myUserId, found.relation, areSynced)?.let { BookSenderCard(found, it) }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val actions: RelationActions = RelationActions(container, viewModelScope)

    init {
        viewModelScope.launch {
            relationsAreSynced.first { it }
            senderId.value = try {
                container.users.getOrFetchUser(username)?.id
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                null
            }
        }
    }
}
