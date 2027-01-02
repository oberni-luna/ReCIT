package studio.lunabee.nouveaurecit.data.duplicates

import androidx.room.withTransaction
import studio.lunabee.nouveaurecit.data.db.AppDatabase
import studio.lunabee.nouveaurecit.data.db.EditionEntity
import studio.lunabee.nouveaurecit.data.db.EntityDao

/** What [EditionDuplicatesRepository] reads and writes: the store, or memory in the tests. */
interface EditionDuplicatesStore {
    suspend fun edition(uri: String): EditionEntity?

    suspend fun editionsOfWork(workUri: String): List<EditionEntity>

    /** When the open merge tasks of the work's editions were last all read, in milliseconds. */
    suspend fun reportsRefreshedAt(workUri: String): Long?

    suspend fun setReportsRefreshedAt(workUri: String, at: Long)

    /** Rewrites those of [uris] the store still holds, in one go. */
    suspend fun update(uris: Collection<String>, transform: (EditionEntity) -> EditionEntity)

    /** [goneUri] now redirects to [keptUri]: its copies and its works go to the one kept, and it is deleted. */
    suspend fun fold(goneUri: String, keptUri: String)
}

/** The editions in Room. */
class RoomEditionDuplicatesStore(private val db: AppDatabase) : EditionDuplicatesStore {
    private val dao: EntityDao = db.entityDao()

    override suspend fun edition(uri: String): EditionEntity? = dao.edition(uri)

    override suspend fun editionsOfWork(workUri: String): List<EditionEntity> = dao.editionsOfWork(workUri)

    override suspend fun reportsRefreshedAt(workUri: String): Long? = dao.mergeReportsRefreshedAt(workUri)

    override suspend fun setReportsRefreshedAt(workUri: String, at: Long) = dao.setMergeReportsRefreshedAt(workUri, at)

    override suspend fun update(uris: Collection<String>, transform: (EditionEntity) -> EditionEntity) = db.withTransaction {
        uris.chunked(MAX_ARGUMENTS).forEach { batch -> dao.upsertEditions(dao.editions(batch).map(transform)) }
    }

    override suspend fun fold(goneUri: String, keptUri: String) = db.withTransaction {
        db.inventoryDao().moveToEdition(goneUri, keptUri)
        dao.copyEditionWorks(goneUri, keptUri)
        dao.replacePreferredEdition(goneUri, keptUri)
        dao.deleteWorksOfEdition(goneUri)
        dao.deleteEdition(goneUri)
    }

    private companion object {
        /** SQLite before 3.32 takes 999 arguments at most. */
        const val MAX_ARGUMENTS: Int = 500
    }
}
