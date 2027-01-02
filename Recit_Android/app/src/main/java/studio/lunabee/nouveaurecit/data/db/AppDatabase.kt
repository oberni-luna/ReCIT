package studio.lunabee.nouveaurecit.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * The one store — `ReCIT.swift`'s `ModelContainer`. On disk, never synced anywhere else.
 *
 * Version 2 adds a list's `creatorId` and a reader's `bio`, two nullable columns: Room derives the
 * migration from the exported schemas, so the cache of 1.2.0 survives the update. Version 3 adds an
 * item's `notes`, the Note privée, a column defaulting to `""`. Version 4 adds the two
 * tables of the Échanges. Version 5 adds what the duplicates of « Éditions » are found from, on editions and works:
 * nullable columns, and two lists defaulting to `[]`.
 */
@Database(
    entities = [
        UserEntity::class,
        EditionEntity::class,
        WorkEntity::class,
        AuthorEntity::class,
        EditionWorkCrossRef::class,
        WorkAuthorCrossRef::class,
        InventoryItemEntity::class,
        ShelfEntity::class,
        ShelfItemCrossRef::class,
        EntityListEntity::class,
        EntityListItemEntity::class,
        WpExtractEntity::class,
        TransactionEntity::class,
        TransactionMessageEntity::class,
    ],
    version = 5,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
    ],
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun entityDao(): EntityDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun shelfDao(): ShelfDao
    abstract fun listDao(): ListDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "recit.db").build()
    }
}
