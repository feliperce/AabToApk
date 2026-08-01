package feature.extractor

import feature.extractor.model.ExtractorFormData
import shared.settings.SettingsData
import io.github.feliperce.aabtoapk.utils.extractor.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class DesktopNativeExtractor : NativeExtractor {
    override suspend fun extractAab(
        formData: ExtractorFormData,
        onSuccess: (String) -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        withContext(Dispatchers.IO) {
            formData.settingsData?.let { settingsData ->
                val keystoreDto = formData.keystoreDto

                val apksExtractor = ApksExtractor(
                    aabPath = formData.aabPath,
                    outputApksPath = settingsData.outputPath,
                    buildToolsPath = settingsData.buildToolsPath
                ).apply {
                    setSignConfig(
                        keystorePath = keystoreDto.path,
                        keyAlias = keystoreDto.keyAlias,
                        keystorePassword = keystoreDto.password,
                        keyPassword = keystoreDto.keyPassword,
                        onFailure = onFailure
                    )
                }

                apksExtractor.aabToApks(
                    apksFileName = File(formData.aabPath).nameWithoutExtension,
                    extractorOption = formData.selectedExtractOption.data as ApksExtractor.ExtractorOption,
                    onSuccess = onSuccess,
                    onFailure = onFailure
                )
            } ?: onFailure(ErrorMsg(type = ErrorType.INVALID_SETTINGS))
        }
    }

    override suspend fun installApks(
        apksPath: String,
        settingsData: SettingsData,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        val apksInstall = ApksInstall(settingsData.adbPath)
        apksInstall.installApks(apksPath, onSuccess, onFailure)
    }

    override suspend fun installApk(
        apkPath: String,
        settingsData: SettingsData,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        val apkInstall = ApkInstall(settingsData.adbPath)
        apkInstall.installApk(apkPath, onSuccess, onFailure)
    }
}
