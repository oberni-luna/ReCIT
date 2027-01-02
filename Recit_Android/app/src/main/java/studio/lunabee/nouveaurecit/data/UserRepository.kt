package studio.lunabee.nouveaurecit.data

import androidx.room.withTransaction
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import studio.lunabee.nouveaurecit.data.db.AppDatabase
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.groups.GroupPeople
import studio.lunabee.nouveaurecit.data.model.Merges
import studio.lunabee.nouveaurecit.data.model.UserRelation
import studio.lunabee.nouveaurecit.data.user.MyProfileStore
import studio.lunabee.nouveaurecit.network.ApiService
import studio.lunabee.nouveaurecit.network.NetworkError
import studio.lunabee.nouveaurecit.network.dto.OkStatusDto
import studio.lunabee.nouveaurecit.network.dto.RelationActionPayload
import studio.lunabee.nouveaurecit.network.dto.UserDto
import studio.lunabee.nouveaurecit.network.dto.UserNetworkDto
import studio.lunabee.nouveaurecit.network.dto.UserSearchResultsDto
import studio.lunabee.nouveaurecit.network.dto.UsersDto

/** `UserModel`: me, the readers I know, the relations between us, and the account itself. */
class UserRepository(
    private val api: ApiService,
    private val db: AppDatabase,
    private val runner: OptimisticRunner,
    private val preferences: UserPreferences,
) : GroupPeople, MyProfileStore {
    private val dao = db.userDao()

    /** Whose friend request is being sent. */
    private val relationsRequested: MutableStateFlow<Set<String>> = MutableStateFlow(emptySet())

    private val _myUserId: MutableStateFlow<String?> = MutableStateFlow(null)

    /**
     * `myUser`'s id: the one remembered from the last session at launch, so the cached store shows
     * before the network answers, then the one `GET /api/user` returns.
     */
    val myUserId: StateFlow<String?> = _myUserId.asStateFlow()

    val myUser: Flow<UserEntity?> = _myUserId.flatMapLatest { id -> id?.let(dao::observe) ?: flowOf(null) }

    /** Who a book's link says it comes from. */
    val myUsername: Flow<String?> = myUser.map { it?.username }.distinctUntilChanged()

    fun observeUser(id: String): Flow<UserEntity?> = dao.observe(id)

    /** The readers among [ids] the store holds, by id — the people a group names. */
    fun observeUsers(ids: Collection<String>): Flow<Map<String, UserEntity>> =
        if (ids.isEmpty()) flowOf(emptyMap()) else dao.observeMany(ids.toList()).map { users -> users.associateBy { it.id } }

    /** Every reader the store holds: me, my friends, my groups' members, and those met elsewhere. */
    fun observeAll(): Flow<List<UserEntity>> = dao.observeAll()

    fun observeByRelation(relation: UserRelation): Flow<List<UserEntity>> =
        _myUserId.flatMapLatest { id -> dao.observeByRelation(id.orEmpty(), relation) }

    /** What the Réseau tab's badge counts: the invitations waiting on an answer from me. */
    val receivedRequestCount: Flow<Int> = _myUserId.flatMapLatest { id -> dao.observeReceivedRequestCount(id.orEmpty()) }

    suspend fun myUser(): UserEntity? = _myUserId.value?.let { dao.get(it) }

    /** What « Modifier le profil » writes once the server has taken it (feature 0055). */
    override suspend fun updateMyUser(transform: (UserEntity) -> UserEntity) {
        val me: UserEntity = myUser() ?: return
        dao.upsert(listOf(transform(me)))
    }

    /** Puts back the id of the last session's user, when its row is still in the store. */
    suspend fun restoreMyUserId() {
        if (_myUserId.value != null) return
        val id: String = preferences.string(MY_USER_ID_KEY) ?: return
        if (dao.get(id) != null) _myUserId.value = id
    }

    /** Returns my user as the server served it: the owner's settings ride along, and are not stored (feature 0055). */
    suspend fun syncMyUser(): UserDto {
        val dto: UserDto = api.get("/api/user")
        dao.upsert(listOf(Merges.user(dao.get(dto.id), dto, ApiService.BASE_URL)))
        _myUserId.value = dto.id
        preferences.setString(MY_USER_ID_KEY, dto.id)
        return dto
    }

    suspend fun getOrFetchUsers(ids: List<String>): List<UserEntity> {
        if (ids.isEmpty()) return emptyList()
        val dtos: Collection<UserDto> = ids.distinct().chunked(50).flatMap { batch ->
            api.get<UsersDto>("/api/users/by-ids", "ids" to batch.joinToString("|")).users.values
        }
        val existing: Map<String, UserEntity> = dao.get(dtos.map { it.id }).associateBy { it.id }
        val merged: List<UserEntity> = dtos.map { Merges.user(existing[it.id], it, ApiService.BASE_URL) }
        dao.upsert(merged)
        return merged
    }

    /**
     * The reader inventaire.io knows under [username], in any case, stored like any other; `null` when nobody goes
     * by it. `by-usernames` answers under the lower-cased name, so its key is matched without regard to case; the
     * id it gives goes through `by-ids`, the request that stores every other reader.
     */
    suspend fun getOrFetchUser(username: String): UserEntity? {
        val answer: UsersDto = api.get("/api/users/by-usernames", "usernames" to username)
        val match: UserDto = answer.users.entries.firstOrNull { it.key.equals(username, ignoreCase = true) }?.value
            ?: return null
        return getOrFetchUsers(listOf(match.id)).firstOrNull()
    }

    /** `User.upsert(_:baseUrl:in:)`: readers a group's `by-id` answer sends along, already shaped as users. */
    override suspend fun store(users: List<UserDto>) {
        if (users.isEmpty()) return
        val existing: Map<String, UserEntity> = dao.get(users.map { it.id }).associateBy { it.id }
        dao.upsert(users.map { Merges.user(existing[it.id], it, ApiService.BASE_URL) })
    }

    /** The people among [ids] the store does not hold yet, fetched by fifty. A group of strangers is blank lines without them. */
    override suspend fun fetchMissing(ids: Set<String>) {
        if (ids.isEmpty()) return
        val stored: Set<String> = dao.get(ids.toList()).map { it.id }.toSet()
        getOrFetchUsers((ids - stored).sorted())
    }

    suspend fun syncRelations() {
        val myId: String = _myUserId.value ?: return
        val network: UserNetworkDto = api.get("/api/relations")
        val states: Map<String, UserRelation> = relationsById(network)
        val ids: List<String> = (network.network + states.keys).distinct().filter { it != myId }
        getOrFetchUsers(ids)
        db.withTransaction {
            val users: List<UserEntity> = dao.all()
            val relations: Map<String, UserRelation> = users.associate { user ->
                user.id to if (user.id == myId) UserRelation.None else states[user.id] ?: UserRelation.None
            }
            relations.forEach { (id, relation) -> dao.setRelation(id, relation) }
            endedFriendships(users.associate { it.id to it.relation }, relations).forEach { db.listDao().deleteCreatedBy(it) }
        }
    }

    /** `/api/search?types=user`, best match first, me left out, returned in the server's order. */
    suspend fun searchReaders(query: String, limit: Int = 15): List<UserEntity> {
        val trimmed: String = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val response: UserSearchResultsDto = api.get("/api/search", "types" to "user", "search" to trimmed, "limit" to "$limit")
        val ids: List<String> = response.results
            .sortedByDescending { it.score ?: 0.0 }
            .map { it.id }
            .filter { it != _myUserId.value }
        val byId: Map<String, UserEntity> = getOrFetchUsers(ids).associateBy { it.id }
        return ids.mapNotNull(byId::get)
    }

    /** Asks [userId] to be a friend, once: a request already under way for them is not sent again. */
    suspend fun requestRelation(userId: String) {
        val previous: Set<String> = relationsRequested.getAndUpdate { it + userId }
        if (userId in previous) return
        try {
            changeRelation(userId, UserRelation.RequestSent, "request").join()
        } finally {
            relationsRequested.update { it - userId }
        }
    }

    suspend fun cancelRelation(userId: String) = changeRelation(userId, UserRelation.None, "cancel")

    suspend fun acceptRelation(userId: String, onAccepted: suspend () -> Unit = {}) =
        changeRelation(userId, UserRelation.Friend, "accept", onAccepted)

    suspend fun discardRelation(userId: String) = changeRelation(userId, UserRelation.None, "discard")

    /** Their books, étagères and lists go with them: nothing syncs them again once the relation is gone. */
    suspend fun unfriend(userId: String) = changeRelation(userId, UserRelation.None, "unfriend") {
        db.withTransaction {
            db.inventoryDao().deleteOwnedBy(userId)
            db.shelfDao().deleteOwnedBy(userId)
            db.listDao().deleteCreatedBy(userId)
            dao.setLastInventorySync(userId, null)
        }
    }

    private suspend fun changeRelation(
        userId: String,
        to: UserRelation,
        action: String,
        reconcile: suspend () -> Unit = {},
    ): Job {
        val previous: UserRelation = dao.get(userId)?.relation ?: UserRelation.None
        return runner.run(
            apply = { dao.setRelation(userId, to) },
            revert = { dao.setRelation(userId, previous) },
            request = { api.send<RelationActionPayload, OkStatusDto>("/api/relations/$action", body = RelationActionPayload(userId)) },
            reconcile = reconcile,
            stillThere = { dao.get(userId) != null },
        )
    }

    suspend fun friends(): List<UserEntity> {
        val myId: String? = _myUserId.value
        return dao.all().filter { it.id != myId && it.relation == UserRelation.Friend }
    }

    suspend fun setLastInventorySync(userId: String, value: Double?) = dao.setLastInventorySync(userId, value)

    /** `DELETE /api/user`, then the whole local store — only once the server has said `ok`. */
    suspend fun deleteAccount() {
        val response: OkStatusDto = api.sendEmpty("/api/user", "DELETE")
        if (!response.ok) throw NetworkError.BadResponse()
        wipeLocalStore(includingEntities = true)
    }

    /** Signing out forgets the user and keeps the books (feature 0025). */
    suspend fun wipeUserData() = wipeLocalStore(includingEntities = false)

    private suspend fun wipeLocalStore(includingEntities: Boolean) {
        _myUserId.value = null
        preferences.setString(MY_USER_ID_KEY, null)
        db.withTransaction {
            db.inventoryDao().deleteAll()
            db.shelfDao().deleteAll()
            db.listDao().deleteAll()
            db.transactionDao().deleteAll()
            dao.deleteAll()
            if (includingEntities) {
                with(db.entityDao()) {
                    deleteExtracts()
                    deleteEditionWorks()
                    deleteWorkAuthors()
                    deleteEditions()
                    deleteWorks()
                    deleteAuthors()
                }
            }
        }
    }

    companion object {
        private const val MY_USER_ID_KEY: String = "session.myUserId"

        /** The readers who were friends in [before] and no longer are in [after]: their lists are not mine to keep. */
        fun endedFriendships(before: Map<String, UserRelation>, after: Map<String, UserRelation>): Set<String> =
            before.filter { (id, relation) -> relation == UserRelation.Friend && after[id] != UserRelation.Friend }.keys

        /** `UserRelation.byUserID`: requests first, and a friendship wins over both. */
        fun relationsById(dto: UserNetworkDto): Map<String, UserRelation> = buildMap {
            dto.userRequested.forEach { put(it, UserRelation.RequestSent) }
            dto.otherRequested.forEach { put(it, UserRelation.RequestReceived) }
            dto.friends.forEach { put(it, UserRelation.Friend) }
        }
    }
}
