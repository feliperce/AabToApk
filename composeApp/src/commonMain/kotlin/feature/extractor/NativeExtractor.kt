package feature.extractor

import feature.extractor.model.ExtractorFormData
import io.github.feliperce.aabtoapk.utils.extractor.AdbDevice
import io.github.feliperce.aabtoapk.utils.extractor.ErrorMsg
import shared.settings.SettingsData

interface NativeExtractor {
    suspend fun extractAab(
        formData: ExtractorFormData,
        onSuccess: (String) -> Unit,
        onFailure: (ErrorMsg) -> Unit
    )

    suspend fun installApks(
        apksPath: String,
        settingsData: SettingsData,
        deviceId: String? = null,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    )

    suspend fun installApk(
        apkPath: String,
        settingsData: SettingsData,
        deviceId: String? = null,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    )

    suspend fun listAdbDevices(
        settingsData: SettingsData
    ): List<AdbDevice> = emptyList()
}
