package studio.lunabee.nouveaurecit.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import studio.lunabee.nouveaurecit.AppContainer

class AllTransactionsViewModel(container: AppContainer) : ViewModel() {
    /** `null` until Room answers. */
    val feed: StateFlow<TransactionsFeed?> = TransactionsFeed.of(container)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
