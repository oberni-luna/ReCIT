package studio.lunabee.nouveaurecit.ui.transactions

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.EmptyState
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.SyncingPlaceholder
import studio.lunabee.nouveaurecit.ui.common.RecitTopBar
import studio.lunabee.nouveaurecit.ui.common.recitViewModel
import studio.lunabee.nouveaurecit.ui.navigation.Destination
import studio.lunabee.nouveaurecit.ui.navigation.Navigator

/** `AllTransactionsView`: every Échange of mine, those under way then those that are over, the newest action first. */
@Composable
fun AllTransactionsScreen(navigator: Navigator) {
    val viewModel: AllTransactionsViewModel = recitViewModel { AllTransactionsViewModel(it) }
    val feed: TransactionsFeed? by viewModel.feed.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { RecitTopBar(title = stringResource(R.string.transactions_title), onBack = navigator::pop) },
        containerColor = RecitTheme.colors.backgroundDefault,
    ) { padding: PaddingValues ->
        val shown: TransactionsFeed = feed ?: return@Scaffold
        when {
            shown.isSyncing -> SyncingPlaceholder(message = stringResource(R.string.sync_loading), modifier = Modifier.padding(padding))
            shown.sections.isEmpty -> EmptyState(
                title = stringResource(R.string.transactions_empty),
                icon = Icons.Filled.SwapHoriz,
                modifier = Modifier.padding(padding).fillMaxWidth().padding(top = Spacing.xxLarge),
            )
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
                val open: (String) -> Unit = { navigator.push(Destination.Transaction(it)) }
                transactionSectionItems(R.string.transactions_current, shown.sections.current, shown.myUserId, open)
                transactionSectionItems(R.string.transactions_finished, shown.sections.finished, shown.myUserId, open)
            }
        }
    }
}
