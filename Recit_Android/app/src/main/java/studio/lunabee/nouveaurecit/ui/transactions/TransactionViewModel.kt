package studio.lunabee.nouveaurecit.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import studio.lunabee.nouveaurecit.AppContainer
import studio.lunabee.nouveaurecit.data.db.TransactionEntity
import studio.lunabee.nouveaurecit.data.db.TransactionRow
import studio.lunabee.nouveaurecit.data.transactions.TransactionEvent

/**
 * `TransactionDetailView`'s state: the Échange as the store holds it, and what I do to it. What I send runs in the
 * application scope, so that leaving the screen does not take it back.
 */
class TransactionViewModel(private val container: AppContainer, private val transactionId: String) : ViewModel() {
    val row: StateFlow<TransactionRow?> = container.transactions.observe(transactionId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val myUserId: StateFlow<String?> = container.users.myUserId

    /** Who a « Signalement » says it comes from. */
    val myUsername: StateFlow<String?> = container.users.myUser.map { it?.username }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _isActing: MutableStateFlow<Boolean> = MutableStateFlow(false)

    /** While inventaire.io answers an action: the next one waits, since a refusal would put the Échange back under it. */
    val isActing: StateFlow<Boolean> = _isActing.asStateFlow()

    init {
        viewModelScope.launch { markAsReadWhileOpen() }
    }

    fun perform(event: TransactionEvent) {
        if (_isActing.value) return
        _isActing.value = true
        container.applicationScope.launch {
            try {
                container.transactions.perform(event, transactionId)?.join()
            } finally {
                _isActing.value = false
            }
        }
    }

    fun send(message: String) {
        container.applicationScope.launch { container.transactions.postMessage(transactionId, message) }
    }

    /** Read once shown, and again when a sync brings something new; a refusal is not asked again for the same revision. */
    private suspend fun markAsReadWhileOpen() {
        var askedRevision: String? = null
        combine(row.filterNotNull(), myUserId) { shown, me -> shown.transaction.takeUnless { it.isRead(me) } }
            .filterNotNull()
            .filter { it.rev != askedRevision }
            .collect { unread: TransactionEntity ->
                askedRevision = unread.rev
                container.applicationScope.launch { container.transactions.markAsRead(transactionId) }
            }
    }
}
