package feature.extractor.domain

import feature.extractor.model.Keystore
import feature.extractor.model.ExtractorFormData
import feature.extractor.repository.ExtractorRepository
import feature.settings.repository.SettingsRepository
import feature.extractor.NativeExtractor
import io.github.feliperce.aabtoapk.utils.extractor.ErrorMsg
import kotlinx.coroutines.flow.Flow
import shared.settings.SettingsData

class ExtractorUseCase(
    private val extractorRepository: ExtractorRepository,
    private val settingsRepository: SettingsRepository,
    private val nativeExtractor: NativeExtractor
) {
    suspend fun deleteKeystore(keystore: Keystore) {
        extractorRepository.deleteKeystore(keystore)
    }

    suspend fun insertOrUpdateKeystore(keystore: Keystore) {
        extractorRepository.insertOrUpdateKeystore(keystore)
    }

    fun getKeystoreAll(): Flow<List<Keystore>> {
        return extractorRepository.getKeystoreAll()
    }

    fun getSettings(): Flow<SettingsData> {
        return settingsRepository.getSettings()
    }

    suspend fun extractAab(
        formData: ExtractorFormData,
        onSuccess: (String) -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        nativeExtractor.extractAab(formData, onSuccess, onFailure)
    }

    suspend fun installApks(
        apksPath: String,
        settingsData: SettingsData,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        nativeExtractor.installApks(apksPath, settingsData, onSuccess, onFailure)
    }

    suspend fun installApk(
        apkPath: String,
        settingsData: SettingsData,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        nativeExtractor.installApk(apkPath, settingsData, onSuccess, onFailure)
    }
}
