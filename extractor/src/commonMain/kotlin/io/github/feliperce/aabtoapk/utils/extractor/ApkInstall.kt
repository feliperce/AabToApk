package io.github.feliperce.aabtoapk.utils.extractor

import io.github.feliperce.aabtoapk.utils.platform.PlatformUtils
import io.github.feliperce.aabtoapk.utils.platform.execAndCapture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.io.File

class ApkInstall(
    private val adbPath: String
) {
    private val platformUtils = PlatformUtils()

    suspend fun installApk(
        apkPath: String,
        deviceId: String? = null,
        onSuccess: () -> Unit,
        onFailure: (errorMsg: ErrorMsg) -> Unit
    ) = withContext(Dispatchers.IO) {
        async {
            runCatching {
                val adbDir = File(adbPath)
                val adbExecutable = File(adbDir, "adb${platformUtils.getPlatformExtension()}").absolutePath
                val command = buildList {
                    add(adbExecutable)
                    if (!deviceId.isNullOrBlank()) {
                        add("-s")
                        add(deviceId)
                    }
                    add("install")
                    add("-r")
                    add(apkPath)
                }
                val result = execAndCapture(
                    command = command,
                    dir = adbDir
                )
                if (result.exitCode == 0) {
                    onSuccess()
                } else {
                    onFailure(
                        ErrorMsg(
                            type = ErrorType.INSTALL_APK_ERROR,
                            detail = result.output.ifBlank { "adb exited with code ${result.exitCode}" }
                        )
                    )
                }
            }.onFailure { error ->
                onFailure(
                    ErrorMsg(
                        type = ErrorType.INSTALL_APK_ERROR,
                        detail = error.toErrorDetail()
                    )
                )
            }
        }.await()
    }
}
