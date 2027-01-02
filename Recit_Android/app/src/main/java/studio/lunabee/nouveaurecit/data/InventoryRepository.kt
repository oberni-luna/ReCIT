package studio.lunabee.nouveaurecit.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import studio.lunabee.nouveaurecit.data.db.AppDatabase
import studio.lunabee.nouveaurecit.data.db.EditionEntity
import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.inventory.InventoryItemTextAttribute
import studio.lunabee.nouveaurecit.data.inventory.InventoryItemTextWriter
import studio.lunabee.nouveaurecit.data.inventory.RoomInventoryItemTextStore
import studio.lunabee.nouveaurecit.data.inventory.bulkUpdateItem
import studio.lunabee.nouveaurecit.data.model.Merges
import studio.lunabee.nouveaurecit.data.model.TransactionType
import studio.lunabee.nouveaurecit.data.model.Visibility
import studio.lunabee.nouveaurecit.network.ApiService
import studio.lunabee.nouveaurecit.network.NetworkError
import studio.lunabee.nouveaurecit.network.dto.IdsPayload
import studio.lunabee.nouveaurecit.network.dto.InventoryResultDto
import studio.lunabee.nouveaurecit.network.dto.ItemDto
import studio.lunabee.nouveaurecit.network.dto.ItemsDto
import studio.lunabee.nouveaurecit.network.dto.NewItemDto
import studio.lunabee.nouveaurecit.network.dto.OkMapDto
import studio.lunabee.nouveaurecit.network.dto.PostItemResponseDto

/** `InventoryModel`: my copies and my friends', synced work by work, edited optimistically. */
class InventoryRepository(
    private val api: ApiService,
    private val db: AppDatabase,
    private val entities: EntityRepository,
    private val runner: OptimisticRunner,
    private val syncStatus: SyncStatus,
) {
    private val dao = db.inventoryDao()
    private val textWriter: InventoryItemTextWriter = InventoryItemTextWriter(api, RoomInventoryItemTextStore(dao), runner)

    private val _editionsBeingAdded: MutableStateFlow<Set<String>> = MutableStateFlow(emptySet())

    /** The editions [addBook] is adding right now, whichever screen asked. */
    val editionsBeingAdded: StateFlow<Set<String>> = _editionsBeingAdded.asStateFlow()

    fun observeItemsOf(ownerId: String): Flow<List<ItemRow>> = dao.observeItemsOf(ownerId)

    fun observeAll(): Flow<List<ItemRow>> = dao.observeAll()

    fun observeItem(id: String): Flow<ItemRow?> = dao.observeItem(id)

    fun observeItemsOfEdition(editionUri: String): Flow<List<ItemRow>> = dao.observeItemsOfEdition(editionUri)

    fun observeItemsOfWorks(workUris: List<String>): Flow<List<ItemRow>> = dao.observeItemsOfWorks(workUris)

    fun observeCountOf(ownerId: String): Flow<Int> = dao.observeCountOf(ownerId)

    /** Whether Room holds the copy [id] names: mine or a friend's. */
    suspend fun isStored(id: String): Boolean = dao.get(id) != null

    /**
     * `InventoryModel.fetchEditionURI`: the uri of the edition a copy is of, read from inventaire.io for a copy Room
     * does not hold, or `null` when inventaire.io shows no such copy. Nothing of the answer is stored: a stranger's
     * copy in Room would be found by the local search and « Chez mes amis » as mine or a friend's.
     */
    suspend fun fetchEditionUri(itemId: String): String? =
        api.get<ItemsDto>("/api/items/by-ids", "ids" to itemId).items.firstOrNull { it.id == itemId }?.entity

    /**
     * `/api/items/inventory-view`, then each author's works, then each work's items. Skipped when
     * nothing was added since the last sync. Every row is merged in place, never re-inserted.
     */
    suspend fun syncInventory(user: UserEntity) {
        val lastSync: Double? = user.lastInventorySync
        if (lastSync != null && user.lastItemAdded <= lastSync) return
        val isFirstSync: Boolean = lastSync == null
        if (isFirstSync) syncStatus.startFirstSync(user.id)
        try {
            val result: InventoryResultDto = api.get("/api/items/inventory-view", "user" to user.id)
            if (isFirstSync) syncStatus.announce(user.id, result.workUriItemsMap.values.sumOf { it.size })
            // Authors are read again on every sync, as the works are below, so a name stored under an
            // older labels rule heals; the loop then finds them cached. A failure leaves it to the loop.
            runCatching { entities.refreshAuthors(result.worksTree.author.keys.filter { it != UNKNOWN_AUTHOR }) }
            val synced: MutableSet<String> = mutableSetOf()
            for ((authorUri, workUris) in result.worksTree.author) {
                val works = runCatching { entities.fetchEntities(workUris) }.getOrNull() ?: continue
                val authorUris: List<String> = if (authorUri == UNKNOWN_AUTHOR) {
                    emptyList()
                } else {
                    runCatching { entities.getOrFetchAuthors(listOf(authorUri)) }.getOrNull()?.map { it.uri } ?: continue
                }
                works.forEach { entities.upsertWork(it, authorUris) }
                for (workUri in workUris) {
                    if (synced.add(workUri)) syncItems(workUri, result, user)
                }
            }
            for (workUri in result.workUriItemsMap.keys) {
                if (synced.add(workUri)) syncItems(workUri, result, user)
            }
            db.userDao().setLastInventorySync(user.id, System.currentTimeMillis().toDouble())
        } finally {
            if (isFirstSync) syncStatus.endFirstSync(user.id)
        }
    }

    private suspend fun syncItems(workUri: String, result: InventoryResultDto, owner: UserEntity) {
        val itemIds: List<String> = result.workUriItemsMap[workUri].orEmpty()
        if (itemIds.isEmpty()) return
        try {
            if (db.entityDao().work(workUri) == null) return
            val dtos: List<ItemDto> = itemIds.chunked(50).flatMap { batch ->
                api.get<ItemsDto>("/api/items/by-ids", "ids" to batch.joinToString("|")).items
            }
            db.withTransaction { dtos.forEach { upsertItem(it, owner.username, linkedWorkUri = workUri) } }
        } finally {
            syncStatus.receive(owner.id, itemIds.size)
        }
    }

    /**
     * One item into the store: its edition (from the snapshot when the store has none, named after
     * the snapshot's authors when it has one), its row, its shelves.
     */
    private suspend fun upsertItem(dto: ItemDto, ownerUsername: String, linkedWorkUri: String?) {
        val entityDao = db.entityDao()
        val held: EditionEntity? = entityDao.edition(dto.entity)
        val edition: EditionEntity = held?.let { Merges.withSnapshotAuthors(it, dto.snapshot) } ?: Merges.edition(dto.entity, dto.snapshot)
        if (edition != held) entityDao.upsertEditions(listOf(edition))
        if (linkedWorkUri != null) entities.linkEdition(dto.entity, listOf(linkedWorkUri))
        dao.upsert(listOf(Merges.item(dao.get(dto.id), dto, ownerUsername)))
        val shelfIds: List<String> = db.shelfDao().existingIds(dto.shelves.orEmpty())
        db.shelfDao().replaceShelvesOfItem(dto.id, shelfIds)
    }

    /**
     * `InventoryModel.addBook`: a copy of an edition into my inventory, seen by my friends. `false`, and
     * nothing sent, when the edition is being added already or the store holds my copy.
     */
    suspend fun addBook(editionUri: String, me: UserEntity): Boolean {
        if (editionUri in _editionsBeingAdded.getAndUpdate { it + editionUri }) return false
        try {
            if (observeItemsOfEdition(editionUri).first().any { it.item.ownerId == me.id }) return false
            postNewItem(editionUri, me, TransactionType.Inventorying, listOf(Visibility.Friends))
            return true
        } finally {
            _editionsBeingAdded.update { it - editionUri }
        }
    }

    /** `POST /api/items` — server-first, like every create (ADR 0001). */
    suspend fun postNewItem(
        entityUri: String,
        owner: UserEntity,
        transaction: TransactionType = TransactionType.Inventorying,
        visibility: List<Visibility> = listOf(Visibility.Friends, Visibility.Groups),
    ): String {
        val payload = NewItemDto(entity = entityUri, transaction = transaction.raw, visibility = visibility.map { it.raw })
        val response: PostItemResponseDto = api.send("/api/items", body = payload)
        db.withTransaction { upsertItem(response.item, owner.username, linkedWorkUri = null) }
        db.entityDao().workUris(entityUri).forEach { entities.linkEdition(response.item.entity, listOf(it)) }
        return response.item.id
    }

    /** `POST /api/items/delete` — server-first: the row goes only once the server said `ok`. */
    suspend fun removeItem(itemId: String) {
        val response: OkMapDto = api.send("/api/items/delete", body = IdsPayload(listOf(itemId)))
        if (!response.ok) throw NetworkError.BadResponse()
        dao.delete(itemId)
    }

    suspend fun updateTransaction(itemId: String, newValue: TransactionType) {
        val previous: TransactionType = dao.get(itemId)?.transaction ?: return
        runner.run(
            apply = { dao.setTransaction(itemId, newValue.raw) },
            revert = { dao.setTransaction(itemId, previous.raw) },
            request = { api.bulkUpdateItem(itemId, "transaction", newValue.raw) },
            stillThere = { dao.get(itemId) != null },
        )
    }

    /** The Commentaire or the Note privée, optimistically — see [InventoryItemTextWriter]. */
    suspend fun updateText(itemId: String, attribute: InventoryItemTextAttribute, text: String) {
        textWriter.write(itemId, attribute, text)
    }

    private companion object {
        const val UNKNOWN_AUTHOR: String = "unknown"
    }
}
