package studio.lunabee.nouveaurecit.ui.book

import android.content.res.Resources
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import studio.lunabee.nouveaurecit.AppContainer
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.SyncStatus
import studio.lunabee.nouveaurecit.data.db.EditionWithWorks
import studio.lunabee.nouveaurecit.data.db.InventoryItemEntity
import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.data.db.ShelfWithItems
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.inventory.BookAdditionRule
import studio.lunabee.nouveaurecit.data.inventory.borrowableCopy
import studio.lunabee.nouveaurecit.data.model.EntityListType
import studio.lunabee.nouveaurecit.data.transactions.TransactionRequestTarget
import studio.lunabee.nouveaurecit.ui.common.Messenger

/** `MembershipMenuEntry`: one étagère or list of the « … » menu, and whether the book is in it. */
data class MembershipEntry(val id: String, val name: String, val isMember: Boolean)

/**
 * The copies of [editionUri], split on the ownership line: mine, and other people's. They carry the
 * edition they were read for, so an edition just shown is never taken for one nobody has.
 * [borrowable] is the one of mine that the book's link names.
 */
data class EditionOwnership(
    val editionUri: String?,
    val mine: ItemRow?,
    val others: List<ItemRow>,
    val borrowable: InventoryItemEntity?,
)

/** What the book's menu needs to know about one edition, read from Room. */
data class BookActionsState(
    val editionUri: String,
    val myItemId: String?,
    val myShelves: List<MembershipEntry>,
    val myLists: List<MembershipEntry>,
    val singleWorkUri: String?,
    val requests: List<TransactionRequestTarget> = emptyList(),
) {
    val lines: List<BookMenuLine>
        get() = BookMenuLine.of(
            ownsCopy = myItemId != null,
            shelves = myShelves,
            lists = myLists,
            singleWorkUri = singleWorkUri,
            requests = requests,
        )

    /**
     * A book row's menu: it asks for the row's own copy only, when someone else's, rather than for
     * every friend's copy of the edition as the book screen does.
     */
    fun forCopy(row: ItemRow): BookActionsState =
        copy(requests = if (row.item.id == myItemId) emptyList() else TransactionRequestTarget.of(listOf(row)))
}

/** One line of the book's menu, before it is worded — what `BookActions.menuContent` decides on iOS. */
sealed interface BookMenuLine {
    /** Étagères hold a specific copy, so filing is offered only on mine. */
    data class Shelves(val entries: List<MembershipEntry>) : BookMenuLine

    data class Lists(val entries: List<MembershipEntry>) : BookMenuLine

    data object Remove : BookMenuLine

    data object AddToInventory : BookMenuLine

    /** « Emprunter à %s », « Acheter à %s », « Récupérer de %s »: asking for someone else's copy. */
    data class Request(val target: TransactionRequestTarget) : BookMenuLine

    companion object {
        /**
         * Two menus, one per side of the ownership line. Listes hold works: an edition behind
         * several works ([singleWorkUri] `null`) offers no list line at all, creation included.
         * The copies I can ask for head the other side, as « Emprunter à » does on iOS; holding a
         * copy of my own, I am not offered anyone else's.
         */
        fun of(
            ownsCopy: Boolean,
            shelves: List<MembershipEntry>,
            lists: List<MembershipEntry>,
            singleWorkUri: String?,
            requests: List<TransactionRequestTarget> = emptyList(),
        ): List<BookMenuLine> {
            val listLine: BookMenuLine? = singleWorkUri?.let { Lists(lists) }
            return if (ownsCopy) {
                listOfNotNull(Shelves(shelves), listLine, Remove)
            } else {
                requests.map(::Request) + listOfNotNull(listLine, AddToInventory)
            }
        }
    }
}

/**
 * `BookActionsModifier`'s reads and writes, keyed by an edition uri: my copy, my étagères and my
 * work lists with the book's membership, and the four things the menu does. The book screen and
 * the long press of a row both hold one.
 *
 * Every flow is cold: a row's holder opens nothing in Room until its menu is collected. Writes that
 * must outlive the menu run on [AppContainer.applicationScope].
 */
class BookActions(
    private val container: AppContainer,
    editionUri: Flow<String?>,
) {
    val editionWithWorks: Flow<EditionWithWorks?> = editionUri.flatMapLatest { uri ->
        uri?.let(container.entities.entities::observeEditionWithWorks) ?: flowOf(null)
    }

    private val items: Flow<Pair<String?, List<ItemRow>>> = editionUri.flatMapLatest { uri ->
        uri?.let(container.inventory::observeItemsOfEdition)?.map { uri to it } ?: flowOf(null to emptyList())
    }

    private val myUserId: Flow<String?> = container.users.myUserId

    val ownership: Flow<EditionOwnership> = combine(items, myUserId) { (uri, rows), me ->
        val mine: ItemRow? = rows.firstOrNull { me != null && it.item.ownerId == me }
        EditionOwnership(
            editionUri = uri,
            mine = mine,
            others = rows.filter { it.item.ownerId != me && it.owner != null },
            borrowable = rows.map(ItemRow::item).borrowableCopy(ownerId = me),
        )
    }

    /** Whether a book missing from the store is one I lack: see [BookAdditionRule.isInventoryRead]. */
    val isInventoryRead: Flow<Boolean> = combine(
        container.users.myUser,
        container.syncStatus.firstSyncProgress,
        container.syncStatus.domains,
    ) { me, progress, domains ->
        me != null && BookAdditionRule.isInventoryRead(
            isFirstSyncRunning = me.id in progress,
            hasBeenSynced = me.lastInventorySync != null,
            hasSyncEnded = domains[SyncStatus.Domain.Inventory] in setOf(SyncStatus.State.Completed, SyncStatus.State.Failed),
        )
    }.distinctUntilChanged()

    val editionsBeingAdded: Flow<Set<String>> = container.inventory.editionsBeingAdded

    val myShelves: Flow<List<MembershipEntry>> = combine(myUserId, ownership.map { it.mine?.item?.id }.distinctUntilChanged()) { me, itemId ->
        me to itemId
    }.flatMapLatest { (me, itemId) ->
        if (me == null || itemId == null) {
            flowOf(emptyList())
        } else {
            combine(container.shelves.observeShelvesOf(me), container.shelves.observeShelfIdsOf(itemId)) { all: List<ShelfWithItems>, memberIds: List<String> ->
                all.map { MembershipEntry(it.shelf.id, it.shelf.name, it.shelf.id in memberIds) }
            }
        }
    }

    private val singleWorkUri: Flow<String?> = editionWithWorks.map { it?.works?.singleOrNull()?.uri }.distinctUntilChanged()

    val myLists: Flow<List<MembershipEntry>> = combine(container.lists.observeMyLists(), singleWorkUri) { all, workUri ->
        if (workUri == null) {
            emptyList()
        } else {
            all.filter { it.list.type == EntityListType.Work }
                .sortedBy { it.list.name.lowercase() }
                .map { list -> MembershipEntry(list.list.id, list.list.name, list.elements.any { it.uri == workUri }) }
        }
    }

    /** Everything the menu reads; `null` until the edition is in the store. */
    val state: Flow<BookActionsState?> = combine(editionWithWorks, ownership, myShelves, myLists) { edition, owned, shelves, lists ->
        edition?.let {
            BookActionsState(
                editionUri = it.edition.uri,
                myItemId = owned.mine?.item?.id,
                myShelves = shelves,
                myLists = lists,
                singleWorkUri = it.works.singleOrNull()?.uri,
                requests = TransactionRequestTarget.of(owned.others),
            )
        }
    }

    /** Optimistic, in the application scope. */
    fun toggleShelf(itemId: String, entry: MembershipEntry) {
        container.applicationScope.launch {
            if (entry.isMember) container.shelves.removeItem(entry.id, itemId) else container.shelves.addItems(entry.id, listOf(itemId))
        }
    }

    /** Adding is optimistic; removing is server-first, so it answers whether it worked. */
    suspend fun toggleList(workUri: String, entry: MembershipEntry): Boolean = if (entry.isMember) {
        report { container.lists.removeEntities(entry.id, listOf(workUri)) }
    } else {
        container.lists.addEntities(entry.id, listOf(workUri))
        true
    }

    /** Server-first: `true` once the server said `ok` and the row is gone. */
    suspend fun removeItem(itemId: String): Boolean = report { container.inventory.removeItem(itemId) }

    /**
     * `BookInventoryAddition.add`, for the « … » menu and the book screen's button: server-first, in the
     * application scope, and [messenger] says how it went. A failure is reported.
     */
    fun addToInventory(editionUri: String, messenger: Messenger, resources: Resources) {
        container.applicationScope.launch {
            val me: UserEntity? = container.users.myUser()
            if (me == null) {
                messenger.show(resources.getString(R.string.edition_error_no_user))
                return@launch
            }
            report {
                if (container.inventory.addBook(editionUri, me)) messenger.show(resources.getString(R.string.edition_added_to_inventory))
            }
        }
    }

    private suspend fun report(block: suspend () -> Unit): Boolean = try {
        block()
        true
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        container.errorReporter.report(error)
        false
    }
}
