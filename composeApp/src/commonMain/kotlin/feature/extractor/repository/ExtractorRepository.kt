package feature.extractor.repository

import data.local.dao.ExtractionHistoryDao
import data.local.dao.ExtractorDao
import feature.extractor.mapper.toDomain
import feature.extractor.mapper.toEntity
import feature.extractor.mapper.toKeystoreEntity
import feature.extractor.mapper.toKeystoreList
import feature.extractor.model.ExtractionHistoryItem
import feature.extractor.model.Keystore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class ExtractorRepository(
    private val extractorDao: ExtractorDao,
    private val extractionHistoryDao: ExtractionHistoryDao
) {

    suspend fun insertOrUpdateKeystore(
        keystore: Keystore
    ) {
        extractorDao.insertOrUpdate(keystore.toKeystoreEntity())
    }

    fun getKeystoreAll() = flow<List<Keystore>> {
        emitAll(
            extractorDao.getAll().map {
                it.toKeystoreList()
            }
        )
    }

    suspend fun deleteKeystore(keystore: Keystore) {
        extractorDao.delete(keystore.toKeystoreEntity())
    }

    suspend fun addExtractionHistory(item: ExtractionHistoryItem) {
        extractionHistoryDao.insert(item.toEntity())
    }

    fun getExtractionHistory(): Flow<List<ExtractionHistoryItem>> {
        return extractionHistoryDao.getRecent().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun deleteExtractionHistoryItem(id: Long) {
        extractionHistoryDao.deleteById(id)
    }

    suspend fun clearExtractionHistory() {
        extractionHistoryDao.clearAll()
    }
}