package feature.extractor

import feature.extractor.model.ExtractorFormData
import io.github.feliperce.aabtoapk.localextractor.DebugSigningKey
import io.github.feliperce.aabtoapk.localextractor.KeystoreReader
import io.github.feliperce.aabtoapk.localextractor.LocalAabToApkConverter
import io.github.feliperce.aabtoapk.utils.extractor.AdbDevice
import io.github.feliperce.aabtoapk.utils.extractor.AdbDevices
import io.github.feliperce.aabtoapk.utils.extractor.ApkInstall
import io.github.feliperce.aabtoapk.utils.extractor.ApksExtractor
import io.github.feliperce.aabtoapk.utils.extractor.ApksInstall
import io.github.feliperce.aabtoapk.utils.extractor.ErrorMsg
import io.github.feliperce.aabtoapk.utils.extractor.ErrorType
import io.github.feliperce.aabtoapk.utils.extractor.ExtractorOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import shared.platform.Aapt2Info
import shared.platform.findDebugKeystore
import shared.platform.resolveAapt2
import shared.platform.resolveAdbDirectory
import shared.platform.resolveOutputDirectory
import shared.settings.SettingsData
import utils.toReadableDetail
import java.io.File

class DesktopNativeExtractor(
    private val apksExtractorFactory: (String, String, String) -> ApksExtractor = { aabPath, outputPath, aapt2Path -> ApksExtractor(aabPath, outputPath, aapt2Path) },
    private val apksInstallFactory: (String) -> ApksInstall = { adbPath -> ApksInstall(adbPath) },
    private val apkInstallFactory: (String) -> ApkInstall = { adbPath -> ApkInstall(adbPath) },
    private val adbDevicesFactory: (String) -> AdbDevices = { adbPath -> AdbDevices(adbPath) },
    private val aapt2Resolver: (String) -> Aapt2Info = ::resolveAapt2
) : NativeExtractor {

    override suspend fun extractAab(
        formData: ExtractorFormData,
        onSuccess: (String) -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        withContext(Dispatchers.IO) {
            val settingsData = formData.settingsData ?: SettingsData("", "", "")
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

            val outputDir = File(resolveOutputDirectory(settingsData.outputPath))
            val keystore = resolveKeystore(formData)
            val aapt2 = aapt2Resolver(settingsData.buildToolsPath)

            when {
                formData.selectedExtractOption.data == ExtractorOption.APKS -> extractWithBundletool(
                    option = ExtractorOption.APKS,
                    aabFile = aabFile,
                    outputDir = outputDir,
                    keystore = keystore,
                    aapt2 = aapt2,
                    onSuccess = onSuccess,
                    onFailure = onFailure
                )
                aapt2.isAvailable && keystore != null -> extractWithBundletool(
                    option = ExtractorOption.UNIVERSAL_APK,
                    aabFile = aabFile,
                    outputDir = outputDir,
                    keystore = keystore,
                    aapt2 = aapt2,
                    onSuccess = onSuccess,
                    onFailure = onFailure
                )
                else -> extractUniversalApk(
                    aabFile = aabFile,
                    outputDir = outputDir,
                    keystore = keystore,
                    onSuccess = onSuccess,
                    onFailure = onFailure
                )
            }
        }
    }

    private suspend fun extractWithBundletool(
        option: ExtractorOption,
        aabFile: File,
        outputDir: File,
        keystore: KeystoreSource?,
        aapt2: Aapt2Info,
        onSuccess: (String) -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        if (keystore == null) {
            onFailure(
                ErrorMsg(
                    type = ErrorType.SIGN_FAILURE,
                    detail = "Debug keystore not found at ${findDebugKeystore().path}"
                )
            )
            return
        }

        if (!aapt2.isAvailable) {
            onFailure(
                ErrorMsg(
                    type = ErrorType.AAB_EXTRACT_FAILURE,
                    detail = "aapt2 was not found. It is required to build with bundletool."
                )
            )
            return
        }

        var hasError = false
        val apksExtractor = apksExtractorFactory(
            aabFile.absolutePath,
            outputDir.absolutePath,
            aapt2.executablePath
        ).apply {
            setSignConfig(
                keystorePath = keystore.path,
                keyAlias = keystore.alias,
                keystorePassword = keystore.storePassword,
                keyPassword = keystore.keyPassword,
                onFailure = {
                    hasError = true
                    onFailure(it)
                }
            )
        }

        if (!hasError) {
            apksExtractor.aabToApks(
                apksFileName = aabFile.nameWithoutExtension,
                extractorOption = option,
                onSuccess = { output, _ -> onSuccess(output) },
                onFailure = onFailure
            )
        }
    }

    private suspend fun extractUniversalApk(
        aabFile: File,
        outputDir: File,
        keystore: KeystoreSource?,
        onSuccess: (String) -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        val signingKey = try {
            if (keystore == null) {
                DebugSigningKey.create()
            } else {
                KeystoreReader.readKey(
                    keystoreBytes = File(keystore.path).readBytes(),
                    storePassword = keystore.storePassword,
                    alias = keystore.alias,
                    keyPassword = keystore.keyPassword
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            onFailure(ErrorMsg(type = ErrorType.SIGN_FAILURE, detail = error.toReadableDetail()))
            return
        }

        try {
            val result = LocalAabToApkConverter.convert(
                aabBytes = aabFile.readBytes(),
                signingKey = signingKey
            )
            outputDir.mkdirs()
            val outputFile = File(outputDir, "${aabFile.nameWithoutExtension}-(universal).apk")
            outputFile.writeBytes(result.apkBytes)
            onSuccess(outputFile.absolutePath)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            onFailure(ErrorMsg(type = ErrorType.AAB_EXTRACT_FAILURE, detail = error.toReadableDetail()))
        }
    }

    private fun resolveKeystore(formData: ExtractorFormData): KeystoreSource? {
        if (formData.useDebugKeystore) {
            val debugKeystore = findDebugKeystore()
            return if (debugKeystore.exists) {
                KeystoreSource(
                    path = debugKeystore.path,
                    alias = debugKeystore.alias,
                    storePassword = debugKeystore.storePassword,
                    keyPassword = debugKeystore.keyPassword
                )
            } else {
                null
            }
        }
        val keystore = formData.keystore
        return KeystoreSource(
            path = keystore.path,
            alias = keystore.keyAlias,
            storePassword = keystore.password,
            keyPassword = keystore.keyPassword
        )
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
        val adbDir = requireAdbDirectory(settingsData, onFailure) ?: return
        apksInstallFactory(adbDir).installApks(apksPath, deviceId, onSuccess, onFailure)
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
        val adbDir = requireAdbDirectory(settingsData, onFailure) ?: return
        apkInstallFactory(adbDir).installApk(apkPath, deviceId, onSuccess, onFailure)
    }

    override suspend fun listAdbDevices(settingsData: SettingsData): List<AdbDevice> {
        val adbDir = withContext(Dispatchers.IO) { resolveAdbDirectory(settingsData.adbPath) }
        if (adbDir.isBlank()) return emptyList()
        return adbDevicesFactory(adbDir)
            .listDevices()
            .getOrDefault(emptyList())
    }

    private suspend fun requireAdbDirectory(
        settingsData: SettingsData,
        onFailure: (ErrorMsg) -> Unit
    ): String? {
        val adbDir = withContext(Dispatchers.IO) { resolveAdbDirectory(settingsData.adbPath) }
        if (adbDir.isBlank()) {
            onFailure(
                ErrorMsg(
                    type = ErrorType.INVALID_SETTINGS,
                    detail = "adb was not found. Set the ADB directory in Settings."
                )
            )
            return null
        }
        return adbDir
    }

    private data class KeystoreSource(
        val path: String,
        val alias: String,
        val storePassword: String,
        val keyPassword: String
    )
}
