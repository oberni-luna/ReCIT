package studio.lunabee.nouveaurecit.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * `SyncStatusStore` and `InventorySyncProgress` together: which domain has had its first sync since
 * launch, and how far each user's first inventory sync has got (feature 0027).
 */
class SyncStatus {
    enum class Domain { Shelves, Inventory, Community, Groups, Lists, NetworkLists, Transactions }

    enum class State { Idle, Running, Completed, Failed }

    /** Items received over items announced, for a user whose inventory has never been synced. */
    data class Progress(val received: Int = 0, val announced: Int? = null) {
        val fraction: Float? get() = announced?.takeIf { it > 0 }?.let { (received.toFloat() / it).coerceIn(0f, 1f) }
    }

    private val _domains: MutableStateFlow<Map<Domain, State>> = MutableStateFlow(emptyMap())
    val domains: StateFlow<Map<Domain, State>> = _domains.asStateFlow()

    private val _firstSyncProgress: MutableStateFlow<Map<String, Progress>> = MutableStateFlow(emptyMap())
    val firstSyncProgress: StateFlow<Map<String, Progress>> = _firstSyncProgress.asStateFlow()

    private val completedDomains: MutableStateFlow<Set<Domain>> = MutableStateFlow(emptySet())
    private val settledDomains: MutableStateFlow<Set<Domain>> = MutableStateFlow(emptySet())

    /**
     * Whether [domain] has been synced, or has failed to, since launch: a refresh puts it back to [State.Running], and
     * what it holds is still known.
     */
    fun hasSettled(domain: Domain): Flow<Boolean> = settledDomains.map { domain in it }.distinctUntilChanged()

    /** Whether [domain] has been read since launch, at least once: a later refresh, or one that fails, does not take it back. */
    fun hasCompletedFirstSync(domain: Domain): Flow<Boolean> = completedDomains.map { domain in it }.distinctUntilChanged()

    fun mark(domain: Domain, state: State) {
        if (state == State.Completed) completedDomains.update { it + domain }
        if (state == State.Completed || state == State.Failed) settledDomains.update { it + domain }
        _domains.update { it + (domain to state) }
    }

    fun startFirstSync(userId: String) {
        _firstSyncProgress.update { it + (userId to Progress()) }
    }

    fun announce(userId: String, announced: Int) {
        _firstSyncProgress.update { map -> map[userId]?.let { map + (userId to it.copy(announced = announced)) } ?: map }
    }

    fun receive(userId: String, count: Int) {
        _firstSyncProgress.update { map -> map[userId]?.let { map + (userId to it.copy(received = it.received + count)) } ?: map }
    }

    fun endFirstSync(userId: String) {
        _firstSyncProgress.update { it - userId }
    }

    fun reset() {
        _domains.value = emptyMap()
        completedDomains.value = emptySet()
        settledDomains.value = emptySet()
        _firstSyncProgress.value = emptyMap()
    }
}
