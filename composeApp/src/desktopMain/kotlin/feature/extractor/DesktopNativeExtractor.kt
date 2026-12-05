package feature.extractor

import feature.extractor.model.ExtractorFormData
import io.github.feliperce.aabtoapk.utils.extractor.AdbDevice
import io.github.feliperce.aabtoapk.utils.extractor.AdbDevices
import io.github.feliperce.aabtoapk.utils.extractor.ApkInstall
import io.github.feliperce.aabtoapk.utils.extractor.ApksExtractor
import io.github.feliperce.aabtoapk.utils.extractor.ApksInstall
import io.github.feliperce.aabtoapk.utils.extractor.ErrorMsg
import io.github.feliperce.aabtoapk.utils.extractor.ErrorType
import io.github.feliperce.aabtoapk.utils.extractor.ExtractorOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import shared.platform.findDebugKeystore
import shared.settings.SettingsData
import java.io.File

class DesktopNativeExtractor(
    private val apksExtractorFactory: (String, String, String) -> ApksExtractor = { aabPath, outputPath, buildToolsPath -> ApksExtractor(aabPath, outputPath, buildToolsPath) },
    private val apksInstallFactory: (String) -> ApksInstall = { adbPath -> ApksInstall(adbPath) },
    private val apkInstallFactory: (String) -> ApkInstall = { adbPath -> ApkInstall(adbPath) },
    private val adbDevicesFactory: (String) -> AdbDevices = { adbPath -> AdbDevices(adbPath) }
) : NativeExtractor {
    override suspend fun extractAab(
        formData: ExtractorFormData,
        onSuccess: (String) -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        withContext(Dispatchers.IO) {
            formData.settingsData?.let { settingsData ->
                val aabFile = File(formData.aabPath)
                if (!aabFile.isFile) {
                    onFailure(
                        ErrorMsg(
                            type = ErrorType.AAB_EXTRACT_FAILURE,
                            detail = "AAB file not found: ${formData.aabPath}"
                        )
                    )
                    return@withContext
                }

                val keystorePath: String
                val keyAlias: String
                val keystorePassword: String
                val keyPassword: String

                if (formData.useDebugKeystore) {
                    val debugKeystore = findDebugKeystore()
                    if (!debugKeystore.exists) {
                        onFailure(
                            ErrorMsg(
                                type = ErrorType.SIGN_FAILURE,
                                detail = "Debug keystore not found at ${debugKeystore.path}"
                            )
                        )
                        return@withContext
                    }
                    keystorePath = debugKeystore.path
                    keyAlias = debugKeystore.alias
                    keystorePassword = debugKeystore.storePassword
                    keyPassword = debugKeystore.keyPassword
                } else {
                    val keystore = formData.keystore
                    keystorePath = keystore.path
                    keyAlias = keystore.keyAlias
                    keystorePassword = keystore.password
                    keyPassword = keystore.keyPassword
                }

                var hasError = false
                val apksExtractor = apksExtractorFactory(
                    formData.aabPath,
                    settingsData.outputPath,
                    settingsData.buildToolsPath
                ).apply {
                    setSignConfig(
                        keystorePath = keystorePath,
                        keyAlias = keyAlias,
                        keystorePassword = keystorePassword,
                        keyPassword = keyPassword,
                        onFailure = {
                            hasError = true
                            onFailure(it)
                        }
                    )
                }

                if (!hasError) {
                    apksExtractor.aabToApks(
                        apksFileName = aabFile.nameWithoutExtension,
                        extractorOption = formData.selectedExtractOption.data as ExtractorOption,
                        onSuccess = { output, _ -> onSuccess(output) },
                        onFailure = onFailure
                    )
                }
            } ?: onFailure(
                ErrorMsg(
                    type = ErrorType.INVALID_SETTINGS,
                    detail = "Settings are not configured"
                )
            )
        }
    }

    override suspend fun installApks(
        apksPath: String,
        settingsData: SettingsData,
        deviceId: String?,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        if (!File(apksPath).isFile) {
            onFailure(
                ErrorMsg(
                    type = ErrorType.INSTALL_APK_ERROR,
                    detail = "File not found: $apksPath"
                )
            )
            return
        }
        val apksInstall = apksInstallFactory(settingsData.adbPath)
        apksInstall.installApks(apksPath, deviceId, onSuccess, onFailure)
    }

    override suspend fun installApk(
        apkPath: String,
        settingsData: SettingsData,
        deviceId: String?,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        if (!File(apkPath).isFile) {
            onFailure(
                ErrorMsg(
                    type = ErrorType.INSTALL_APK_ERROR,
                    detail = "File not found: $apkPath"
                )
            )
            return
        }
        val apkInstall = apkInstallFactory(settingsData.adbPath)
        apkInstall.installApk(apkPath, deviceId, onSuccess, onFailure)
    }

    override suspend fun listAdbDevices(settingsData: SettingsData): List<AdbDevice> {
        if (settingsData.adbPath.isBlank()) return emptyList()
        return adbDevicesFactory(settingsData.adbPath)
            .listDevices()
            .getOrDefault(emptyList())
    }
}
