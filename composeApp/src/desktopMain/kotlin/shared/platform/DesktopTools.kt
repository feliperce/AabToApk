package shared.platform

import java.awt.Desktop
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private fun isWindows(): Boolean =
    System.getProperty("os.name").orEmpty().lowercase().contains("win")

private fun isMac(): Boolean =
    System.getProperty("os.name").orEmpty().lowercase().contains("mac")

private fun executableSuffix(): String =
    if (isWindows()) ".exe" else ""

private fun candidateSdkRoots(): List<File> {
    val userHome = System.getProperty("user.home").orEmpty()
    val candidates = buildList {
        System.getenv("ANDROID_HOME")?.takeIf { it.isNotBlank() }?.let { add(File(it)) }
        System.getenv("ANDROID_SDK_ROOT")?.takeIf { it.isNotBlank() }?.let { add(File(it)) }
        if (userHome.isNotBlank()) {
            add(File(userHome, "Android/Sdk"))
            add(File(userHome, "Library/Android/sdk"))
        }
        System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() }?.let {
            add(File(it, "Android/Sdk"))
        }
        if (userHome.isNotBlank()) {
            add(File(userHome, "AppData/Local/Android/Sdk"))
        }
    }
    return candidates
        .distinctBy { it.absolutePath }
        .filter { it.isDirectory }
}

private fun compareVersionNames(a: String, b: String): Int {
    val partsA = a.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
    val partsB = b.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
    val maxLen = maxOf(partsA.size, partsB.size)
    for (index in 0 until maxLen) {
        val valueA = partsA.getOrElse(index) { 0 }
        val valueB = partsB.getOrElse(index) { 0 }
        if (valueA != valueB) {
            return valueA.compareTo(valueB)
        }
    }
    return a.compareTo(b)
}

actual fun detectAndroidSdkPaths(): DetectedSdkPaths {
    val suffix = executableSuffix()
    val sdkRoots = candidateSdkRoots()

    val adbDirFromSdk = sdkRoots
        .map { File(it, "platform-tools") }
        .firstOrNull { File(it, "adb$suffix").isFile }

    val adbDirFromPath = if (adbDirFromSdk == null) {
        System.getenv("PATH")
            .orEmpty()
            .split(File.pathSeparator)
            .filter { it.isNotBlank() }
            .map { File(it) }
            .firstOrNull { File(it, "adb$suffix").isFile }
    } else {
        null
    }

    val buildToolsDir = sdkRoots
        .map { File(it, "build-tools") }
        .filter { it.isDirectory }
        .flatMap { it.listFiles()?.filter { dir -> dir.isDirectory && File(dir, "aapt2$suffix").isFile }.orEmpty() }
        .maxWithOrNull { first, second -> compareVersionNames(first.name, second.name) }

    val userHome = System.getProperty("user.home").orEmpty()
    val defaultOutputDir = if (userHome.isNotBlank()) {
        val downloadsDir = File(userHome, "Downloads")
        if (downloadsDir.isDirectory) {
            File(downloadsDir, "AabToApk").absolutePath
        } else {
            File(userHome, "AabToApk").absolutePath
        }
    } else {
        ""
    }

    return DetectedSdkPaths(
        adbPath = (adbDirFromSdk ?: adbDirFromPath)?.absolutePath.orEmpty(),
        buildToolsPath = buildToolsDir?.absolutePath.orEmpty(),
        outputPath = defaultOutputDir
    )
}

actual fun validateSettingsPaths(
    adbPath: String,
    buildToolsPath: String,
    outputPath: String
): SettingsPathValidation {
    val suffix = executableSuffix()
    return SettingsPathValidation(
        isAdbValid = adbPath.isNotBlank() && File(adbPath, "adb$suffix").isFile,
        isBuildToolsValid = buildToolsPath.isNotBlank() && File(buildToolsPath, "aapt2$suffix").isFile,
        isOutputValid = outputPath.isNotBlank()
    )
}

actual fun findDebugKeystore(): DebugKeystoreInfo {
    val userHome = System.getProperty("user.home").orEmpty()
    val keystoreFile = File(userHome, ".android/debug.keystore")
    return DebugKeystoreInfo(
        path = keystoreFile.absolutePath,
        exists = keystoreFile.isFile
    )
}

actual fun openDirectoryInFileManager(path: String): Boolean {
    if (path.isBlank()) return false
    val target = File(path)
    val directory = if (target.isFile) target.parentFile else target
    if (directory == null || !directory.exists()) return false

    return runCatching {
        when {
            isWindows() -> ProcessBuilder("explorer.exe", directory.absolutePath).start()
            isMac() -> ProcessBuilder("open", directory.absolutePath).start()
            else -> ProcessBuilder("xdg-open", directory.absolutePath).start()
        }
        true
    }.getOrElse {
        runCatching {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(directory)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }
}

actual fun fileExists(path: String): Boolean = path.isNotBlank() && File(path).isFile

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun formatHistoryTimestamp(epochMillis: Long): String {
    val formatter = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.systemDefault())
    return formatter.format(Instant.ofEpochMilli(epochMillis))
}
