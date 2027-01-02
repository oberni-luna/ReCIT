package studio.lunabee.nouveaurecit.ui.transactions

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import studio.lunabee.nouveaurecit.AppContainer
import studio.lunabee.nouveaurecit.data.SyncStatus
import studio.lunabee.nouveaurecit.data.transactions.TransactionSections

/**
 * What a screen shows of my Échanges, as the store holds them. [isSyncing] only while there are none to show and the
 * launch's sync has not ended: what the store holds never waits behind a spinner.
 */
data class TransactionsFeed(
    val sections: TransactionSections,
    val myUserId: String?,
    val isSyncing: Boolean,
) {
    companion object {
        fun of(container: AppContainer): Flow<TransactionsFeed> = combine(
            container.transactions.observeAll(),
            container.users.myUserId,
            container.syncStatus.domains,
        ) { rows, myUserId, domains ->
            val hasEnded: Boolean = domains[SyncStatus.Domain.Transactions] in setOf(SyncStatus.State.Completed, SyncStatus.State.Failed)
            TransactionsFeed(TransactionSections(rows), myUserId, isSyncing = rows.isEmpty() && !hasEnded)
        }
    }
}
