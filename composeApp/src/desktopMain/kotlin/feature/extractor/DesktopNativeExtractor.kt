package feature.extractor

import feature.extractor.model.ExtractorFormData
import shared.settings.SettingsData
import io.github.feliperce.aabtoapk.utils.extractor.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class DesktopNativeExtractor(
    private val apksExtractorFactory: (String, String, String) -> ApksExtractor = { aabPath, outputPath, buildToolsPath -> ApksExtractor(aabPath, outputPath, buildToolsPath) },
    private val apksInstallFactory: (String) -> ApksInstall = { adbPath -> ApksInstall(adbPath) },
    private val apkInstallFactory: (String) -> ApkInstall = { adbPath -> ApkInstall(adbPath) }
) : NativeExtractor {
    override suspend fun extractAab(
        formData: ExtractorFormData,
        onSuccess: (String) -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        withContext(Dispatchers.IO) {
            formData.settingsData?.let { settingsData ->
                val keystore = formData.keystore

                var hasError = false
                val apksExtractor = apksExtractorFactory(
                    formData.aabPath,
                    settingsData.outputPath,
                    settingsData.buildToolsPath
                ).apply {
                    setSignConfig(
                        keystorePath = keystore.path,
                        keyAlias = keystore.keyAlias,
                        keystorePassword = keystore.password,
                        keyPassword = keystore.keyPassword,
                        onFailure = {
                            hasError = true
                            onFailure(it)
                        }
                    )
                }

                if (!hasError) {
                    apksExtractor.aabToApks(
                        apksFileName = File(formData.aabPath).nameWithoutExtension,
                        extractorOption = formData.selectedExtractOption.data as ApksExtractor.ExtractorOption,
                        onSuccess = { output, _ -> onSuccess(output) },
                        onFailure = onFailure
                    )
                }
            } ?: onFailure(ErrorMsg(type = ErrorType.INVALID_SETTINGS))
        }
    }

    override suspend fun installApks(
        apksPath: String,
        settingsData: SettingsData,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        val apksInstall = apksInstallFactory(settingsData.adbPath)
        apksInstall.installApks(apksPath, onSuccess, onFailure)
    }

    override suspend fun installApk(
        apkPath: String,
        settingsData: SettingsData,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        val apkInstall = apkInstallFactory(settingsData.adbPath)
        apkInstall.installApk(apkPath, onSuccess, onFailure)
    }
}
