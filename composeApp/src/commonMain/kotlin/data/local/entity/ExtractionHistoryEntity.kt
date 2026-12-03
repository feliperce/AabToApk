package data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "ExtractionHistory")
data class ExtractionHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long? = null,
    @ColumnInfo(name = "aab_name") val aabName: String,
    @ColumnInfo(name = "output_path") val outputPath: String,
    @ColumnInfo(name = "format") val format: String,
    @ColumnInfo(name = "used_debug_keystore") val usedDebugKeystore: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long
)
