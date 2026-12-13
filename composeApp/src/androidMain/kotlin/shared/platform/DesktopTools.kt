package shared.platform

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

actual fun detectAndroidSdkPaths(): DetectedSdkPaths = DetectedSdkPaths()

actual fun validateSettingsPaths(
    adbPath: String,
    buildToolsPath: String,
    outputPath: String
): SettingsPathValidation = SettingsPathValidation(
    isAdbValid = true,
    isBuildToolsValid = true,
    isOutputValid = true
)

actual fun findDebugKeystore(): DebugKeystoreInfo = DebugKeystoreInfo()

actual fun resolveAapt2(customBuildToolsPath: String): Aapt2Info = Aapt2Info()

actual fun openDirectoryInFileManager(path: String): Boolean = false

actual fun fileExists(path: String): Boolean = path.isNotBlank() && File(path).isFile

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun formatHistoryTimestamp(epochMillis: Long): String {
    return SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(epochMillis))
}
