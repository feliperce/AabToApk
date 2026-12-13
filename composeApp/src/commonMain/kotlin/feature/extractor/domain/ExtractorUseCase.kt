package feature.extractor.domain

import feature.extractor.NativeExtractor
import feature.extractor.model.ExtractionHistoryItem
import feature.extractor.model.ExtractorFormData
import feature.extractor.model.Keystore
import feature.extractor.repository.ExtractorRepository
import feature.settings.repository.SettingsRepository
import io.github.feliperce.aabtoapk.utils.extractor.AdbDevice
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

    suspend fun addExtractionHistory(item: ExtractionHistoryItem) {
        extractorRepository.addExtractionHistory(item)
    }

    fun getExtractionHistory(): Flow<List<ExtractionHistoryItem>> {
        return extractorRepository.getExtractionHistory()
    }

    suspend fun deleteExtractionHistoryItem(id: Long) {
        extractorRepository.deleteExtractionHistoryItem(id)
    }

    suspend fun clearExtractionHistory() {
        extractorRepository.clearExtractionHistory()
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
        deviceId: String? = null,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        nativeExtractor.installApks(apksPath, settingsData, deviceId, onSuccess, onFailure)
    }

    suspend fun installApk(
        apkPath: String,
        settingsData: SettingsData,
        deviceId: String? = null,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        nativeExtractor.installApk(apkPath, settingsData, deviceId, onSuccess, onFailure)
    }

    suspend fun listAdbDevices(settingsData: SettingsData): List<AdbDevice> {
        return nativeExtractor.listAdbDevices(settingsData)
    }
}
