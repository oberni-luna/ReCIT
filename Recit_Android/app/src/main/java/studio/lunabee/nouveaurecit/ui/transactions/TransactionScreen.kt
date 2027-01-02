package studio.lunabee.nouveaurecit.ui.transactions

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.data.db.TransactionRow
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.report.ReportMailDraft
import studio.lunabee.nouveaurecit.data.transactions.TransactionRole
import studio.lunabee.nouveaurecit.data.transactions.TransactionThreadEntry
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.SectionHeader
import studio.lunabee.nouveaurecit.ui.common.RecitTopBar
import studio.lunabee.nouveaurecit.ui.common.ReportMenuItem
import studio.lunabee.nouveaurecit.ui.common.recitViewModel
import studio.lunabee.nouveaurecit.ui.navigation.BookAnchor
import studio.lunabee.nouveaurecit.ui.navigation.Destination
import studio.lunabee.nouveaurecit.ui.navigation.Navigator

/**
 * `TransactionDetailView`: one Échange — its book, then its steps and its messages in order, and pinned under them
 * what my side can do now. Once it is over, only « Signalement » is left, in the « … ».
 */
@Composable
fun TransactionScreen(destination: Destination.Transaction, navigator: Navigator) {
    val viewModel: TransactionViewModel = recitViewModel(key = destination.id) { TransactionViewModel(it, destination.id) }
    val row: TransactionRow? by viewModel.row.collectAsStateWithLifecycle()
    val myUserId: String? by viewModel.myUserId.collectAsStateWithLifecycle()
    val myUsername: String? by viewModel.myUsername.collectAsStateWithLifecycle()
    val isActing: Boolean by viewModel.isActing.collectAsStateWithLifecycle()
    var isWriting: Boolean by rememberSaveable { mutableStateOf(false) }

    val shown: TransactionRow? = row
    val role: TransactionRole? = shown?.transaction?.role(myUserId)
    val other: UserEntity? = shown?.otherReader(myUserId)

    Scaffold(
        topBar = {
            RecitTopBar(
                title = stringResource(R.string.transaction_title),
                onBack = navigator::pop,
                actions = {
                    if (role != null && other != null) {
                        TransactionMenu(
                            ReportMailDraft(
                                reportedUsername = other.username,
                                reportedUserId = other.id,
                                transactionId = destination.id,
                                reporterUsername = myUsername,
                            ),
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (shown != null && role != null && shown.transaction.isCurrent) {
                TransactionActionsBar(
                    transitions = shown.transaction.availableTransitions(myUserId),
                    isActing = isActing,
                    onEvent = viewModel::perform,
                    onMessage = { isWriting = true },
                )
            }
        },
        containerColor = RecitTheme.colors.backgroundDefault,
    ) { padding: PaddingValues ->
        if (shown == null || role == null) return@Scaffold
        val thread: List<TransactionThreadEntry> = remember(shown) { TransactionThreadEntry.of(shown) }
        val copy: ItemRow? = shown.item
        LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
            item(key = "book") {
                TransactionCell(
                    row = shown,
                    myUserId = myUserId,
                    onClick = copy?.let { { navigator.push(Destination.Book(BookAnchor.Item(it.item.id))) } },
                )
                HorizontalDivider(color = RecitTheme.colors.borderDefault)
            }
            item(key = "messages-header") { SectionHeader(stringResource(R.string.transaction_messages)) }
            items(thread, key = { it.id }) { entry ->
                when (entry) {
                    is TransactionThreadEntry.Message -> TransactionMessageRow(entry, Modifier.animateItem())
                    is TransactionThreadEntry.Step -> TransactionStepRow(entry.action, role, other?.username.orEmpty(), Modifier.animateItem())
                }
            }
        }
    }

    if (isWriting) {
        TransactionMessageSheet(
            onSend = { message ->
                isWriting = false
                viewModel.send(message)
            },
            onDismiss = { isWriting = false },
        )
    }
}

/** It outlives the action bar: a thread that can be read can be reported. */
@Composable
private fun TransactionMenu(report: ReportMailDraft) {
    var expanded: Boolean by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.testTag("e2e.transaction.menu")) {
            Icon(painterResource(R.drawable.ic_more), contentDescription = stringResource(R.string.action_more))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = RecitTheme.colors.backgroundDefault,
        ) {
            ReportMenuItem(report, onClick = { expanded = false })
        }
    }
}
