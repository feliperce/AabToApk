package data.local.db

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import data.local.dao.ExtractionHistoryDao
import data.local.dao.ExtractorDao
import data.local.entity.ExtractionHistoryEntity
import data.local.entity.KeystoreEntity
import kotlinx.coroutines.Dispatchers

@Database(
    entities = [
        KeystoreEntity::class,
        ExtractionHistoryEntity::class,
    ],
    version = 2,
    exportSchema = true
)
@ConstructedBy(ExtractorDatabaseConstructor::class)
abstract class ExtractorDatabase : RoomDatabase() {
    abstract fun extractorDao(): ExtractorDao
    abstract fun extractionHistoryDao(): ExtractionHistoryDao

    companion object {
        const val DATABASE_NAME = "extractor.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS `ExtractionHistory` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "`aab_name` TEXT NOT NULL, " +
                        "`output_path` TEXT NOT NULL, " +
                        "`format` TEXT NOT NULL, " +
                        "`used_debug_keystore` INTEGER NOT NULL, " +
                        "`created_at` INTEGER NOT NULL)"
                )
            }
        }
    }
}

@Suppress("KotlinNoActualForExpect")
expect object ExtractorDatabaseConstructor : RoomDatabaseConstructor<ExtractorDatabase> {
    override fun initialize(): ExtractorDatabase
}

fun getRoomDatabase(
    builder: RoomDatabase.Builder<ExtractorDatabase>
): ExtractorDatabase {
    return builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .addMigrations(ExtractorDatabase.MIGRATION_1_2)
        .build()
}
