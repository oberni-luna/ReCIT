package studio.lunabee.nouveaurecit.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import studio.lunabee.nouveaurecit.data.db.AppDatabase
import studio.lunabee.nouveaurecit.data.db.EntityListEntity
import studio.lunabee.nouveaurecit.data.db.EntityListItemEntity
import studio.lunabee.nouveaurecit.data.db.ListWithElements
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.lists.ListCreatorBatches
import studio.lunabee.nouveaurecit.data.lists.ListSyncPlan
import studio.lunabee.nouveaurecit.data.lists.NetworkListCreators
import studio.lunabee.nouveaurecit.data.model.EntityListType
import studio.lunabee.nouveaurecit.data.model.Merges
import studio.lunabee.nouveaurecit.data.model.Visibility
import studio.lunabee.nouveaurecit.network.ApiService
import studio.lunabee.nouveaurecit.network.NetworkError
import studio.lunabee.nouveaurecit.network.dto.AddToListDto
import studio.lunabee.nouveaurecit.network.dto.AddToListResponseDto
import studio.lunabee.nouveaurecit.network.dto.DeleteListElementsDto
import studio.lunabee.nouveaurecit.network.dto.ListDto
import studio.lunabee.nouveaurecit.network.dto.ListElementDto
import studio.lunabee.nouveaurecit.network.dto.ListsByIdDto
import studio.lunabee.nouveaurecit.network.dto.ListsDto
import studio.lunabee.nouveaurecit.network.dto.NewListDto
import studio.lunabee.nouveaurecit.network.dto.NewListResponseDto
import studio.lunabee.nouveaurecit.network.dto.OkStatusDto
import studio.lunabee.nouveaurecit.network.dto.RemoveElementsResponseDto
import studio.lunabee.nouveaurecit.network.dto.SingleIdsPayload
import studio.lunabee.nouveaurecit.network.dto.UpdateListElementDto

/**
 * `ListModel`: book lists against the `/api/lists` endpoints. The store holds mine and the ones my
 * friends let me see, told apart by `EntityListEntity.creatorId` against [myUserId].
 */
class ListRepository(
    private val api: ApiService,
    private val db: AppDatabase,
    private val runner: OptimisticRunner,
    private val myUserId: StateFlow<String?>,
) {
    private val dao = db.listDao()

    /** Mine only: the Lists tab, the « … » menus, « Déplacer ». */
    fun observeMyLists(): Flow<List<ListWithElements>> = myUserId.flatMapLatest(dao::observeMine)

    /** The lists a reader's profile shows: mine on my own, theirs on anyone else's. */
    fun observeListsOf(userId: String): Flow<List<ListWithElements>> =
        myUserId.flatMapLatest { myId -> if (userId == myId) dao.observeMine(myId) else dao.observeCreatedBy(userId) }

    /** Mine and everyone else's, for the Lists tab to tell apart ([studio.lunabee.nouveaurecit.ui.lists.ListsTabSections]). */
    fun observeAllLists(): Flow<List<ListWithElements>> = dao.observeAll()

    fun observeList(id: String): Flow<ListWithElements?> = dao.observeList(id)

    /** The lists holding one of [uris] — a book's works —, mine and everyone else's: nothing is fetched. */
    fun observeListsHolding(uris: List<String>): Flow<List<ListWithElements>> = dao.observeHolding(uris)

    /** Syncs **my** lists — the one sync allowed to prune the lists stored before `creatorId` was read. */
    suspend fun syncLists(user: UserEntity) = syncLists(creatorIds = setOf(user.id), claimsUnstamped = true)

    /**
     * The lists a friend lets me see, for their profile, fetched each time it opens. The server applies
     * the visibility; nothing is filtered here.
     */
    suspend fun syncFriendLists(userId: String) = syncLists(creatorIds = setOf(userId), claimsUnstamped = false)

    /**
     * `ListModel.syncNetworkLists`: the lists of my friends and of my groups' members ([NetworkListCreators]) at
     * once, for « Dans mon réseau » in the Lists tab, [ListCreatorBatches.PER_REQUEST] readers per request. Each
     * batch prunes only the lists of the readers it asked about, so mine, and a stranger's opened on their
     * profile, stay.
     */
    suspend fun syncNetworkLists(creatorIds: List<String>) {
        ListCreatorBatches.of(creatorIds).forEach { syncLists(creatorIds = it, claimsUnstamped = false) }
    }

    /** The list [id] names, as Room holds it with its elements, or `null`. */
    suspend fun storedList(id: String): ListWithElements? = dao.observeList(id).first()

    /**
     * `ListModel.fetchList`: one list and its elements, whoever made it, upserted beside the others without pruning
     * any. It is stamped with its creator, so a stranger's list is never taken for mine
     * ([EntityListEntity.isCreatedByMe]): an answer that does not name one is not stored. Throws
     * [NetworkError.BadStatus] 404 when the list is unknown or not mine to see.
     */
    suspend fun fetchList(id: String): ListWithElements? {
        val response: ListsByIdDto = api.get("/api/lists/by-ids", "ids" to id, "with-elements" to "true")
        val dto: ListDto = response.lists[id]?.takeIf { it.creator != null } ?: return null
        db.withTransaction {
            dao.upsert(listOf(Merges.list(dao.get(id), dto)))
            mergeElements(dto)
        }
        return storedList(id)
    }

    /** Upsert in place, the missing lists of [creatorIds] deleted ([ListSyncPlan]); each list's elements likewise. */
    private suspend fun syncLists(creatorIds: Set<String>, claimsUnstamped: Boolean) {
        val response: ListsDto = api.get(
            "/api/lists/by-creators",
            "users" to creatorIds.sorted().joinToString("|"),
            "with-elements" to "true",
        )
        db.withTransaction {
            val plan: ListSyncPlan = ListSyncPlan.plan(dao.all(), response.lists, creatorIds, claimsUnstamped)
            dao.upsert(plan.upserts)
            dao.delete(plan.deletions)
            plan.synced.forEach { mergeElements(it) }
        }
    }

    private suspend fun mergeElements(dto: ListDto) {
        val elements: List<ListElementDto> = dto.elements ?: return
        val type: EntityListType = EntityListType.from(dto.type)
        val local: List<EntityListItemEntity> = dao.elements(dto.id)
        dao.upsertElements(elements.map { Merges.listElement(it, dto.id, type) })
        val gone: List<String> = local.map { it.id }.filter { id -> elements.none { it.id == id } && !OptimisticRunner.isOptimistic(id) }
        dao.deleteElements(gone)
    }

    /** Server-first. Returns the new list's id. */
    suspend fun createList(name: String, description: String, type: EntityListType, visibility: List<Visibility>): String {
        val response: NewListResponseDto = api.send(
            "/api/lists",
            body = NewListDto(name = name.trim(), description = description.trim(), visibility = visibility.map { it.raw }, type = type.raw),
        )
        dao.upsert(listOf(Merges.list(null, response.list)))
        return response.list.id
    }

    suspend fun createListAndAddWork(name: String, description: String, visibility: List<Visibility>, workUri: String): String {
        val id: String = createList(name, description, EntityListType.Work, visibility)
        addEntities(id, listOf(workUri))
        return id
    }

    suspend fun updateList(id: String, name: String, description: String, visibility: List<Visibility>) {
        api.send<NewListDto, NewListResponseDto>(
            "/api/lists",
            method = "PUT",
            body = NewListDto(id = id, name = name.trim(), description = description.trim(), visibility = visibility.map { it.raw }),
        )
        dao.get(id)?.let { dao.upsert(listOf(it.copy(name = name.trim(), explanation = description.trim(), visibility = visibility))) }
    }

    /** `POST /api/lists/delete` — note `ids` is a single string there, not an array. */
    suspend fun deleteList(id: String) {
        api.send<SingleIdsPayload, OkStatusDto>("/api/lists/delete", body = SingleIdsPayload(id))
        dao.delete(listOf(id))
    }

    /** Optimistic placeholders, replaced by the server's `createdElements`. */
    suspend fun addEntities(listId: String, uris: List<String>, comment: String? = null) {
        val list: EntityListEntity = dao.get(listId) ?: return
        val placeholders: List<EntityListItemEntity> = uris.map { uri ->
            EntityListItemEntity(
                id = OptimisticRunner.makeId(),
                listId = listId,
                uri = uri,
                comment = comment.orEmpty(),
                created = System.currentTimeMillis().toDouble(),
                entityType = list.type,
            )
        }
        runner.run(
            apply = { dao.upsertElements(placeholders) },
            revert = { dao.deleteElements(placeholders.map { it.id }) },
            request = {
                val response: AddToListResponseDto = api.send("/api/lists/add-elements", method = "PUT", body = AddToListDto(listId, uris))
                if (!response.ok) throw NetworkError.BadResponse()
                val created: List<ListElementDto> = response.createdElements.map { element ->
                    if (!comment.isNullOrEmpty()) runCatching { updateElement(element.id, comment) }
                    element.copy(comment = comment ?: element.comment)
                }
                db.withTransaction {
                    dao.deleteElements(placeholders.map { it.id })
                    dao.upsertElements(created.map { Merges.listElement(it, listId, list.type) })
                }
            },
            stillThere = { dao.get(listId) != null },
        )
    }

    /** Server-first; `uris` are entity uris, not element ids. */
    suspend fun removeEntities(listId: String, uris: List<String>) {
        val response: RemoveElementsResponseDto = api.send("/api/lists/remove-elements", method = "PUT", body = DeleteListElementsDto(listId, uris))
        if (response.list == null) throw NetworkError.BadResponse()
        dao.deleteElementsByUri(listId, uris)
    }

    /**
     * `ListModel.moveElement` (iOS feature 0061): an element moved into another list, with its comment.
     *
     * **Server-first, not optimistic**, in three calls that each wait for the one before: add the uri to
     * [destinationId], write the comment on the element just created, take the uri out of [sourceId]. A
     * failure stops the rest, so the element is never taken out of a list before it has landed in the
     * other — at worst it is in both. What did land on the server is in the store before the error is
     * thrown. A destination already holding the uri creates nothing: the element then only leaves the
     * source, and the destination keeps its own comment.
     */
    suspend fun moveElement(uri: String, comment: String, sourceId: String, destinationId: String) {
        val destination: EntityListEntity = dao.get(destinationId) ?: throw NetworkError.BadResponse()
        val response: AddToListResponseDto = api.send("/api/lists/add-elements", method = "PUT", body = AddToListDto(destinationId, listOf(uri)))
        if (!response.ok) throw NetworkError.BadResponse()
        var landed: List<ListElementDto> = response.createdElements
        try {
            val element: ListElementDto? = landed.firstOrNull()
            if (comment.isNotEmpty() && element != null) {
                updateElement(element.id, comment)
                landed = listOf(element.copy(comment = comment))
            }
        } finally {
            file(landed, destination)
        }
        removeEntities(sourceId, listOf(uri))
    }

    /** Elements the server has created, into a list of the store — unless the list left it during the round trip. */
    private suspend fun file(elements: List<ListElementDto>, list: EntityListEntity) {
        if (elements.isEmpty() || dao.get(list.id) == null) return
        dao.upsertElements(elements.map { Merges.listElement(it, list.id, list.type) })
    }

    /**
     * `ListModel.updateComment`: the reader's comment on an element, written to the store at once and to
     * `/api/lists/update-element` behind it; a failure puts the previous text back and is reported
     * (ADR 0001). Nothing is sent when the text has not changed, nor for an element still on its
     * optimistic id: the server does not know that id yet.
     */
    suspend fun updateComment(elementId: String, comment: String) {
        val element: EntityListItemEntity = dao.element(elementId) ?: return
        if (comment == element.comment || OptimisticRunner.isOptimistic(elementId)) return
        runner.run(
            apply = { dao.upsertElements(listOf(element.copy(comment = comment))) },
            revert = { dao.element(elementId)?.let { dao.upsertElements(listOf(it.copy(comment = element.comment))) } },
            request = { updateElement(elementId, comment) },
            stillThere = { dao.element(elementId) != null },
        )
    }

    suspend fun updateElement(elementId: String, comment: String) {
        api.send<UpdateListElementDto, OkStatusDto>("/api/lists/update-element", method = "PUT", body = UpdateListElementDto(elementId, comment))
    }

    fun observeMyCount(): Flow<Int> = myUserId.flatMapLatest(dao::observeMyCount)
}
