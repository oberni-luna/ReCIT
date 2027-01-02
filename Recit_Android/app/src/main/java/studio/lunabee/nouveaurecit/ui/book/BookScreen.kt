package studio.lunabee.nouveaurecit.ui.book

import android.content.res.Resources
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.creation.EditionClaims
import studio.lunabee.nouveaurecit.data.inventory.InventoryItemTextAttribute
import studio.lunabee.nouveaurecit.data.transactions.TransactionRequestRule
import studio.lunabee.nouveaurecit.designsystem.EmptyState
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.SectionHeader
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.ui.book.qrcode.BookQrCodeSheet
import studio.lunabee.nouveaurecit.ui.book.qrcode.qrCodeMenuLine
import studio.lunabee.nouveaurecit.ui.common.LocalMessenger
import studio.lunabee.nouveaurecit.ui.common.Messenger
import studio.lunabee.nouveaurecit.ui.common.RecitTopBar
import studio.lunabee.nouveaurecit.ui.common.recitViewModel
import studio.lunabee.nouveaurecit.ui.navigation.BookAnchor
import studio.lunabee.nouveaurecit.ui.navigation.DeepLink
import studio.lunabee.nouveaurecit.ui.navigation.Destination
import studio.lunabee.nouveaurecit.ui.navigation.Navigator
import studio.lunabee.nouveaurecit.ui.transactions.TransactionRequestSheet

/**
 * `Features/Book/BookDetailView.swift` (ADR 0002): the unified book screen, for an edition, a copy,
 * or the best edition of a searched work. Asking for a friend's copy (« Emprunter à », « Acheter à »,
 * « Récupérer de ») is a line of the « … » menu, since feature 0072, and of the copy's long press.
 */
@Composable
fun BookScreen(destination: Destination.Book, navigator: Navigator) {
    BookDetail(anchor = destination.anchor, navigator = navigator, senderUsername = destination.senderUsername)
}

/**
 * The whole book screen — top bar included — so the work gateway can show it inline. [senderUsername] is who sent the
 * link this opening comes from, `null` for any other way in.
 */
@Composable
internal fun BookDetail(anchor: BookAnchor, navigator: Navigator, senderUsername: String? = null) {
    val viewModel: BookViewModel = recitViewModel(key = "book:${anchor.stableId}") { BookViewModel(it, anchor) }
    val state: BookUiState by viewModel.state.collectAsStateWithLifecycle()
    val listState: LazyListState = rememberLazyListState()
    var showsQrCode: Boolean by rememberSaveable { mutableStateOf(false) }
    // The bar is see-through over the header's blurred cover, and takes the page's colour, with the
    // title, once the header has scrolled away under it.
    val isScrolled: Boolean by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > HeaderScrollThreshold }
    }
    val headerTop: Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarHeight

    Scaffold(
        modifier = Modifier.testTag("e2e.book"),
        contentWindowInsets = WindowInsets(0),
        containerColor = RecitTheme.colors.backgroundBook,
    ) { padding: PaddingValues ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val phase: BookPhase = state.phase) {
                BookPhase.Loading -> BookLoading(viewModel.placeholder, headerTop)
                is BookPhase.Error -> Absence(
                    title = stringResource(R.string.book_resolve_error_title),
                    message = stringResource(if (phase.offline) R.string.book_resolve_error_message else R.string.book_resolve_error_unreadable),
                    icon = if (phase.offline) Icons.Filled.WifiOff else Icons.Filled.ErrorOutline,
                    actionTitle = stringResource(R.string.action_retry),
                    onAction = viewModel::load,
                )
                BookPhase.NoResult -> Absence(
                    title = stringResource(R.string.book_no_edition_title),
                    message = stringResource(R.string.book_no_edition_message),
                )
                is BookPhase.Loaded -> BookContent(state, viewModel, navigator, listState, headerTop, senderUsername)
            }
            RecitTopBar(
                title = if (isScrolled) state.edition?.title.orEmpty() else "",
                containerColor = if (isScrolled || state.phase !is BookPhase.Loaded) RecitTheme.colors.backgroundBook else Color.Transparent,
                onBack = navigator::pop,
                actions = {
                    val actionsState: BookActionsState? = state.actions
                    if (state.phase is BookPhase.Loaded && actionsState != null) {
                        // The edition, whoever's copy this is: the link names a book, and my copy to lend beside it.
                        val link: DeepLink? = state.link
                        val share: MenuLine? = link?.let { shareMenuLine(it, state.edition?.title.orEmpty()) }
                        val qrCode: MenuLine? = link?.let { qrCodeMenuLine(it, onShow = { showsQrCode = true }) }
                        BookActionsHost(
                            actions = viewModel.actions,
                            state = actionsState,
                            onPush = navigator::push,
                            onRemoved = navigator::pop,
                        ) { lines ->
                            MoreActionsMenu(listOfNotNull(share, qrCode) + lines)
                        }
                    }
                },
            )
        }
    }

    val url: String? = state.link?.url
    if (showsQrCode && url != null) {
        BookQrCodeSheet(url = url, title = state.edition?.title.orEmpty(), onDismiss = { showsQrCode = false })
    }
}

/** `EntityListMenu`: my work lists, each with « Ajouter à » / « Retirer de », then a new one. */
internal fun listMenuLine(
    resources: Resources,
    entries: List<MembershipEntry>,
    onToggle: (MembershipEntry) -> Unit,
    onCreate: () -> Unit,
): MenuLine = MenuLine.Membership(
    label = resources.getString(R.string.action_list),
    icon = Icons.AutoMirrored.Filled.List,
    entries = entries,
    creationLabel = resources.getString(R.string.action_add_to_new_list),
    onToggle = onToggle,
    onCreate = onCreate,
)

/** « Ajouté à %s » / « Retiré de %s », said as the write goes out. */
internal fun membershipMessage(resources: Resources, entry: MembershipEntry): String = if (entry.isMember) {
    resources.getString(R.string.list_removed_from_named, entry.name)
} else {
    resources.getString(R.string.list_added_to_named, entry.name)
}

/** [membershipMessage] as a snackbar; an addition offers « Voir », which opens the étagère or list. */
internal fun showMembership(messenger: Messenger, resources: Resources, entry: MembershipEntry, open: () -> Unit) {
    if (entry.isMember) {
        messenger.show(membershipMessage(resources, entry))
    } else {
        messenger.show(membershipMessage(resources, entry), resources.getString(R.string.action_see), open)
    }
}

/** How far the header scrolls before the bar turns opaque, and the bar's own height. */
private val HeaderScrollThreshold: Int = 120
private val TopBarHeight: Dp = 64.dp

/** `BookResolvingView`: the search result's header already drawn, a spinner under it. */
@Composable
private fun BookLoading(placeholder: BookAnchor.BestEditionOfWork?, headerTop: Dp) {
    if (placeholder == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = RecitTheme.colors.foregroundSecondary)
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        item { EntityHeader(title = placeholder.title, subtitle = null, imageUrl = placeholder.imageUrl, topInset = headerTop) }
        item { LoadingCell() }
    }
}

/** `BookAbsenceView`: the failed call (with « Réessayer ») and the work without an edition. */
@Composable
internal fun Absence(
    title: String,
    message: String,
    icon: ImageVector = Icons.AutoMirrored.Filled.LibraryBooks,
    actionTitle: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        EmptyState(
            title = title,
            message = message,
            icon = icon,
            actionTitle = actionTitle,
            onAction = onAction,
        )
    }
}

@Composable
private fun BookContent(
    state: BookUiState,
    viewModel: BookViewModel,
    navigator: Navigator,
    listState: LazyListState,
    headerTop: Dp,
    senderUsername: String?,
) {
    val edition = state.edition ?: return
    val messenger: Messenger = LocalMessenger.current
    val resources: Resources = LocalResources.current
    var requestsItem: String? by rememberSaveable { mutableStateOf(null) }
    LazyColumn(Modifier.fillMaxSize(), state = listState) {
        item(key = "header") { EntityHeader(title = edition.title, subtitle = edition.subtitle, imageUrl = edition.image, topInset = headerTop) }
        if (senderUsername != null) {
            item(key = "sender") { BookSenderSection(senderUsername) { navigator.push(Destination.User(it)) } }
        }
        item(key = "summary") { SummaryRow(state.summary) }
        item(key = "authors") { AuthorsRow(state.authors) { navigator.push(Destination.Author(it)) } }
        addToInventory(state.addition) { viewModel.actions.addToInventory(edition.uri, messenger, resources) }
        otherEditions(state, navigator)
        community(state, navigator, onRequest = { requestsItem = it })
        myCopy(state, viewModel)
        bookLists(state.inLists, navigator)
        bibliographicData(edition.uri, navigator)
        // The screen is drawn edge to edge: its end scrolls clear of the system navigation bar, unless the
        // tab bar already stands there.
        item(key = "navigation-bar") { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
    }
    requestsItem?.let { itemId -> TransactionRequestSheet(itemId = itemId, onPush = navigator::push, onDismiss = { requestsItem = null }) }
}

/**
 * `BookBibliographicDataSection`: last, after the reader's own copy — correcting the record is the rarer
 * gesture. One tinted row, no section header (the row names the section), and the note on what it is for.
 * Offered for every edition but a Wikidata one, owned or not: inventaire.io's data are open to every
 * account. The store's uri is passed on, so the form writes what it saved back under it.
 */
private fun LazyListScope.bibliographicData(editionUri: String, navigator: Navigator) {
    if (!EditionClaims.canEdit(editionUri)) return
    item(key = "bibliographic-data-gap") { Spacer(Modifier.height(Spacing.large)) }
    item(key = "bibliographic-data") {
        CellSurface(onClick = { navigator.push(Destination.EditEdition(editionUri)) }) {
            Text(
                text = stringResource(R.string.book_bibliographic_data),
                style = RecitTheme.typography.action300,
                color = RecitTheme.colors.foregroundTinted,
            )
        }
    }
    item(key = "bibliographic-data-footer") {
        Text(
            text = stringResource(R.string.book_bibliographic_data_footer),
            style = RecitTheme.typography.footnote200,
            color = RecitTheme.colors.foregroundSecondary,
            modifier = Modifier.padding(horizontal = Spacing.medium, vertical = Spacing.small),
        )
    }
    item(key = "bibliographic-data-end") { Spacer(Modifier.height(Spacing.large)) }
}

private fun LazyListScope.otherEditions(state: BookUiState, navigator: Navigator) {
    if (state.worksWithOtherEditions.isEmpty()) return
    item(key = "other-editions-gap") { Spacer(Modifier.height(Spacing.large)) }
    items(state.worksWithOtherEditions, key = { "work:${it.uri}" }) { work ->
        OtherEditionsRow(work) { navigator.push(Destination.Work(work.uri)) }
    }
}

private fun LazyListScope.community(state: BookUiState, navigator: Navigator, onRequest: (itemId: String) -> Unit) {
    if (state.othersItems.isEmpty()) return
    val requestRule: TransactionRequestRule = state.requestRule
    item(key = "community-header") { SectionHeader(title = stringResource(R.string.nav_community)) }
    items(state.othersItems, key = { "item:${it.item.id}" }) { row ->
        FriendItemRow(
            row = row,
            isRequestOffered = requestRule.isRequestOffered(row.item.editionUri),
            onOpenFriend = { navigator.push(Destination.User(row.item.ownerId)) },
            onRequest = { onRequest(row.item.id) },
            modifier = Modifier.background(RecitTheme.colors.backgroundFormCell),
        )
    }
}

private fun LazyListScope.myCopy(state: BookUiState, viewModel: BookViewModel) {
    val mine = state.myItem ?: return
    item(key = "mine-header") { SectionHeader(title = stringResource(R.string.edition_my_inventory)) }
    InventoryItemTextAttribute.entries.forEach { attribute ->
        item(key = "mine-text-${attribute.name}:${mine.item.id}") {
            MyCopyTextCell(mine, attribute) { viewModel.commitText(mine.item.id, attribute, it) }
        }
    }
    item(key = "mine-transaction:${mine.item.id}") { MyCopyTransactionCell(mine) { viewModel.updateTransaction(mine.item.id, it) } }
}

/** `BookAnchor.stableId`: the same book is one entry however it was labelled. */
internal val BookAnchor.stableId: String
    get() = when (this) {
        is BookAnchor.Edition -> "edition:$uri"
        is BookAnchor.Item -> "item:$itemId"
        is BookAnchor.BestEditionOfWork -> "work:$uri"
    }
