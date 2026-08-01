package feature.extractor

import feature.extractor.model.ExtractorFormData
import shared.settings.SettingsData
import io.github.feliperce.aabtoapk.utils.extractor.ErrorMsg

interface NativeExtractor {
    suspend fun extractAab(
        formData: ExtractorFormData,
        onSuccess: (String) -> Unit,
        onFailure: (ErrorMsg) -> Unit
    )

    suspend fun installApks(
        apksPath: String,
        settingsData: SettingsData,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    )

    suspend fun installApk(
        apkPath: String,
        settingsData: SettingsData,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    )
}
