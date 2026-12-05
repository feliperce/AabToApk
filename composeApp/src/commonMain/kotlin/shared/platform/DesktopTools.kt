package shared.platform

data class DetectedSdkPaths(
    val adbPath: String = "",
    val buildToolsPath: String = "",
    val outputPath: String = ""
) {
    val hasSdkTools: Boolean
        get() = adbPath.isNotEmpty() || buildToolsPath.isNotEmpty()
}

data class SettingsPathValidation(
    val isAdbValid: Boolean = false,
    val isBuildToolsValid: Boolean = false,
    val isOutputValid: Boolean = false
)

enum class Aapt2Source {
    NONE,
    CUSTOM,
    EMBEDDED,
    SDK
}

data class Aapt2Info(
    val executablePath: String = "",
    val source: Aapt2Source = Aapt2Source.NONE
) {
    val isAvailable: Boolean
        get() = source != Aapt2Source.NONE
}

data class DebugKeystoreInfo(
    val path: String = "",
    val exists: Boolean = false,
    val alias: String = "androiddebugkey",
    val storePassword: String = "android",
    val keyPassword: String = "android"
)

expect fun detectAndroidSdkPaths(): DetectedSdkPaths

expect fun validateSettingsPaths(
    adbPath: String,
    buildToolsPath: String,
    outputPath: String
): SettingsPathValidation

expect fun findDebugKeystore(): DebugKeystoreInfo

expect fun resolveAapt2(customBuildToolsPath: String): Aapt2Info

expect fun openDirectoryInFileManager(path: String): Boolean

expect fun fileExists(path: String): Boolean

expect fun currentTimeMillis(): Long

expect fun formatHistoryTimestamp(epochMillis: Long): String
