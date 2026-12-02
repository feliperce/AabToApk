package data.local.db

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import data.local.dao.ExtractorDao
import data.local.entity.KeystoreEntity
import kotlinx.coroutines.Dispatchers

@Database(
    entities = [
        KeystoreEntity::class,
    ],
    version = 1,
    exportSchema = true
)
@ConstructedBy(ExtractorDatabaseConstructor::class)
abstract class ExtractorDatabase : RoomDatabase() {
    abstract fun extractorDao(): ExtractorDao

    companion object {
        const val DATABASE_NAME = "extractor.db"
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
        .build()
}
