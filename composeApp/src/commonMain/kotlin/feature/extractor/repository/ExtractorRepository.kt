package feature.extractor.repository

import data.local.dao.ExtractorDao
import feature.extractor.model.Keystore
import feature.extractor.mapper.toKeystoreList
import feature.extractor.mapper.toKeystoreEntity
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class ExtractorRepository(
    private val extractorDao: ExtractorDao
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

}