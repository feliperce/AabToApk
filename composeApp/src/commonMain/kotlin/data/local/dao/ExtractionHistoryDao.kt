package data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import data.local.entity.ExtractionHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExtractionHistoryDao {

    @Insert
    suspend fun insert(entity: ExtractionHistoryEntity): Long

    @Query("SELECT * FROM ExtractionHistory ORDER BY created_at DESC LIMIT 50")
    fun getRecent(): Flow<List<ExtractionHistoryEntity>>

    @Query("DELETE FROM ExtractionHistory WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM ExtractionHistory")
    suspend fun clearAll()
}
