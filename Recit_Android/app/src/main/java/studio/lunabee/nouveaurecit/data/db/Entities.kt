package studio.lunabee.nouveaurecit.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import studio.lunabee.nouveaurecit.data.book.EditionBibliographicClaims
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup
import studio.lunabee.nouveaurecit.data.lists.NetworkListOwner
import studio.lunabee.nouveaurecit.data.model.EntityListType
import studio.lunabee.nouveaurecit.data.model.TransactionType
import studio.lunabee.nouveaurecit.data.model.UserRelation
import studio.lunabee.nouveaurecit.data.model.Visibility
import studio.lunabee.nouveaurecit.data.transactions.TransactionAction
import studio.lunabee.nouveaurecit.data.transactions.TransactionRole
import studio.lunabee.nouveaurecit.data.transactions.TransactionState
import studio.lunabee.nouveaurecit.data.transactions.TransactionStateMachine
import studio.lunabee.nouveaurecit.data.transactions.TransactionTransition

/*
 * The SwiftData `@Model` types, as Room rows. The server owns identity, so every row is keyed by
 * its inventaire.io `_id` or `uri`, and the local store is a cache of server state (ADR 0001).
 *
 * SwiftData's many-to-many relationships become cross-reference tables:
 * edition ↔ work (`edition_works`), work ↔ author (`work_authors`), shelf ↔ item (`shelf_items`).
 * Dates are epoch milliseconds, as the server sends them.
 */

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val rev: String = "",
    val username: String,
    val email: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val avatarUrl: String? = null,
    val lastItemAdded: Double = 0.0,
    val itemCount: Int = 0,
    val created: Double? = null,
    val lastInventorySync: Double? = null,
    val relation: UserRelation = UserRelation.None,
    /** What the reader wrote about themselves — the Présentation tab of their profile. */
    val bio: String? = null,
)

@Entity(tableName = "editions")
data class EditionEntity(
    @PrimaryKey val uri: String,
    val title: String,
    val subtitle: String? = null,
    val lang: String? = null,
    val authorNames: List<String> = emptyList(),
    val image: String? = null,
    val series: String? = null,
    val numberOfPages: Int? = null,
    /*
     * What tells this edition apart from the others of its work (iOS feature 0051), added in version 5: the ISBN as
     * the server writes it, the publisher and the collection with their names, the publication date as given.
     */
    val isbn: String? = null,
    val publisherUri: String? = null,
    val publisherName: String? = null,
    val collectionUri: String? = null,
    val collectionName: String? = null,
    val publicationDate: String? = null,
    /** `inv:<id>`, the only uri a merge takes as `from`; none for a Wikidata edition. */
    val invUri: String? = null,
    /** The editions this one was declared different from (`wdt:P1889`): never proposed as its duplicates. */
    @ColumnInfo(defaultValue = "[]") val differentFromUris: List<String> = emptyList(),
    /** The editions inventaire.io's team may merge this one into, an open task each. The server's answer replaces it whole. */
    @ColumnInfo(defaultValue = "[]") val pendingMergeTargetUris: List<String> = emptyList(),
) {
    val publicationYear: String? get() = EditionBibliographicClaims.year(publicationDate)
}

@Entity(tableName = "works")
data class WorkEntity(
    @PrimaryKey val uri: String,
    val lastrevid: Long = 0,
    val title: String,
    val subtitle: String? = null,
    val originalLang: String? = null,
    val image: String? = null,
    val publicationDate: String? = null,
    val preferredEditionUri: String? = null,
    /** The duplicates the banner of « Éditions » showed when it was closed: it comes back when they change. */
    val dismissedDuplicatesSignature: String? = null,
    /** When every edition held was last read again, in milliseconds (`EditionsFreshness`). */
    val editionsRefreshedAt: Long? = null,
    /** When the open merge tasks of its editions were last all read, in milliseconds (`EditionsFreshness`). */
    val mergeReportsRefreshedAt: Long? = null,
)

@Entity(tableName = "authors")
data class AuthorEntity(
    @PrimaryKey val uri: String,
    val lastrevid: Long = 0,
    val name: String,
    val subtitle: String? = null,
    val dateOfBirth: String? = null,
    val dateOfDeath: String? = null,
    val image: String? = null,
)

@Entity(
    tableName = "edition_works",
    primaryKeys = ["editionUri", "workUri"],
    indices = [Index("workUri")],
)
data class EditionWorkCrossRef(val editionUri: String, val workUri: String)

@Entity(
    tableName = "work_authors",
    primaryKeys = ["workUri", "authorUri"],
    indices = [Index("authorUri")],
)
data class WorkAuthorCrossRef(val workUri: String, val authorUri: String)

@Entity(
    tableName = "inventory_items",
    indices = [Index("ownerId"), Index("editionUri")],
)
data class InventoryItemEntity(
    @PrimaryKey val id: String,
    val rev: String,
    val editionUri: String,
    @ColumnInfo(name = "transactionType") val transaction: TransactionType,
    val visibility: List<Visibility>,
    val ownerId: String,
    val created: Double,
    val updated: Double? = null,
    val busy: Boolean? = null,
    val details: String = "",
    /** The Note privée — added in version 3, hence the column default the migration fills old rows with. */
    @ColumnInfo(defaultValue = "") val notes: String = "",
    /** Owner, authors, title and subtitle, folded once — what the unified search matches against. */
    val searchIndex: String = "",
)

@Entity(tableName = "shelves", indices = [Index("ownerId")])
data class ShelfEntity(
    @PrimaryKey val id: String,
    val rev: String = "",
    val name: String,
    val description: String = "",
    val ownerId: String,
    val visibility: List<Visibility> = emptyList(),
    val color: String? = null,
    val created: Double = 0.0,
    val updated: Double? = null,
) {
    /**
     * `Shelf.isShareable(isMine:)`: whether the étagère offers « Partager ». One of mine without a visibility key is
     * mine alone, so a link to it would open nothing for whoever receives it. A friend's always offers it: I see it,
     * and inventaire.io may send its keys to its owner alone.
     */
    fun isShareable(isMine: Boolean): Boolean = !isMine || visibility.isNotEmpty()
}

@Entity(
    tableName = "shelf_items",
    primaryKeys = ["shelfId", "itemId"],
    indices = [Index("itemId")],
    foreignKeys = [
        ForeignKey(entity = ShelfEntity::class, parentColumns = ["id"], childColumns = ["shelfId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = InventoryItemEntity::class, parentColumns = ["id"], childColumns = ["itemId"], onDelete = ForeignKey.CASCADE),
    ],
)
data class ShelfItemCrossRef(val shelfId: String, val itemId: String)

@Entity(tableName = "lists")
data class EntityListEntity(
    @PrimaryKey val id: String,
    val rev: String = "",
    val name: String,
    @ColumnInfo(name = "explanation") val explanation: String = "",
    val created: Double = 0.0,
    val updated: Double? = null,
    val visibility: List<Visibility> = emptyList(),
    val type: EntityListType = EntityListType.Work,
    /** Who made the list, from the listing's `creator`; `null` for a list stored before it was read. */
    val creatorId: String? = null,
) {
    /**
     * `EntityList.isCreated(byMe:)`: one of my lists — the only ones the Lists tab, the « … » menus and
     * « Déplacer » offer, and the only ones anything may write to. An unstamped list is mine: it was
     * stored when only mine were synced. A missing [myUserId] matches only those, so a friend's list is
     * never taken for mine.
     */
    fun isCreatedByMe(myUserId: String?): Boolean = creatorId == null || creatorId == myUserId

    /**
     * `EntityList.lastChanged`: its update, else its creation — what lists made by my friends, and those
     * holding a book, are ordered by, the most recent first.
     */
    val lastChanged: Double get() = updated ?: created

    /**
     * `EntityList.isShareable(isMine:)`: whether the list, and each of its elements, offers « Partager ». One of mine
     * without a visibility key is mine alone, so a link to it would open nothing for whoever receives it. A friend's
     * always offers it: I see it, and a list seen through one group arrives without its `group:` key.
     */
    fun isShareable(isMine: Boolean): Boolean = !isMine || visibility.isNotEmpty()

    /**
     * `EntityList.friendCreator(myUserId:friendsById:)`: the friend who made this list — `null` for one of
     * mine, and for a stranger's, which the store holds once their profile has been opened.
     */
    fun friendCreator(myUserId: String?, friendsById: Map<String, UserEntity>): UserEntity? =
        creatorId?.takeIf { it != myUserId }?.let(friendsById::get)

    /**
     * `EntityList.networkOwner(myUserId:friendsById:groups:)`: whom a list of « Dans mon réseau » is shown under —
     * the friend who made it, else the first of my [groups], by name, whose admins or members include its maker.
     * `null` for one of mine and for a stranger's.
     */
    fun networkOwner(myUserId: String?, friendsById: Map<String, UserEntity>, groups: List<ReaderGroup>): NetworkListOwner? =
        friendCreator(myUserId, friendsById)?.let(NetworkListOwner::Friend)
            ?: creatorId?.takeIf { it != myUserId }
                ?.let { NetworkListOwner.sharedGroup(it, groups) }
                ?.let(NetworkListOwner::Group)
}

@Entity(
    tableName = "list_elements",
    indices = [Index("listId")],
    foreignKeys = [
        ForeignKey(entity = EntityListEntity::class, parentColumns = ["id"], childColumns = ["listId"], onDelete = ForeignKey.CASCADE),
    ],
)
data class EntityListItemEntity(
    @PrimaryKey val id: String,
    val listId: String,
    val uri: String,
    val comment: String = "",
    val ordinal: String = "0",
    val created: Double = 0.0,
    val updated: Double? = null,
    val entityType: EntityListType = EntityListType.Work,
)

@Entity(tableName = "wp_extracts")
data class WpExtractEntity(
    @PrimaryKey val uri: String,
    val content: String,
    val url: String,
)

/**
 * An Échange (`UserTransaction`). The book is the copy [itemId] names; [bookTitle] and [bookImage] are the
 * server's own snapshot of it, for when the copy has left the store — given away, or its owner no longer a friend.
 */
@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val rev: String,
    val itemId: String,
    val ownerId: String,
    val requesterId: String,
    @ColumnInfo(name = "transactionType") val type: TransactionType,
    val state: TransactionState,
    val actions: List<TransactionAction>,
    val created: Double,
    /** inventaire.io's `read.owner` and `read.requester`: `true` once that side has read the Échange. */
    val isReadByOwner: Boolean,
    val isReadByRequester: Boolean,
    val bookTitle: String? = null,
    val bookImage: String? = null,
) {
    val isCurrent: Boolean get() = !state.isFinished(type)

    val lastActionAt: Double get() = actions.maxOfOrNull { it.timestamp } ?: created

    /** The side [userId] is on, `null` for neither. */
    fun role(userId: String?): TransactionRole? = when (userId) {
        requesterId -> TransactionRole.Requester
        ownerId -> TransactionRole.Owner
        else -> null
    }

    /** What [userId] can do now, the step forward and the others alike. */
    fun availableTransitions(userId: String?): List<TransactionTransition> =
        role(userId)?.let { TransactionStateMachine.available(type, state, it) }.orEmpty()

    /** Whether nothing in the Échange waits to be read by [userId]: no dot then, on its row or on the tab. */
    fun isRead(userId: String?): Boolean = when (role(userId)) {
        TransactionRole.Requester -> isReadByRequester
        TransactionRole.Owner -> isReadByOwner
        null -> true
    }

    fun withRead(userId: String?, isRead: Boolean): TransactionEntity = when (role(userId)) {
        TransactionRole.Requester -> copy(isReadByRequester = isRead)
        TransactionRole.Owner -> copy(isReadByOwner = isRead)
        null -> this
    }
}

@Entity(
    tableName = "transaction_messages",
    indices = [Index("transactionId")],
    foreignKeys = [
        ForeignKey(entity = TransactionEntity::class, parentColumns = ["id"], childColumns = ["transactionId"], onDelete = ForeignKey.CASCADE),
    ],
)
data class TransactionMessageEntity(
    @PrimaryKey val id: String,
    val transactionId: String,
    val userId: String,
    val text: String,
    val created: Double,
)
