package io.github.feliperce.aabtoapk.utils.extractor

import io.github.feliperce.aabtoapk.utils.platform.PlatformUtils
import io.github.feliperce.aabtoapk.utils.platform.execAndCapture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class AdbDeviceState {
    DEVICE,
    UNAUTHORIZED,
    OFFLINE,
    UNKNOWN
}

data class AdbDevice(
    val serial: String,
    val state: AdbDeviceState,
    val model: String = "",
    val product: String = "",
    val device: String = ""
) {
    val isReady: Boolean
        get() = state == AdbDeviceState.DEVICE

    val displayName: String
        get() = model.replace('_', ' ').trim().ifBlank { serial }
}

class AdbDevices(
    private val adbPath: String
) {
    private val platformUtils = PlatformUtils()

    suspend fun listDevices(): Result<List<AdbDevice>> = withContext(Dispatchers.IO) {
        runCatching {
            val adbDir = File(adbPath)
            val adbExecutable = File(adbDir, "adb${platformUtils.getPlatformExtension()}")
            if (!adbExecutable.isFile) {
                throw IllegalStateException("adb executable not found at ${adbExecutable.absolutePath}")
            }
            val result = execAndCapture(
                command = listOf(adbExecutable.absolutePath, "devices", "-l"),
                dir = adbDir
            )
            if (result.exitCode != 0) {
                throw IllegalStateException(
                    result.output.ifBlank { "adb exited with code ${result.exitCode}" }
                )
            }
            parseAdbDevicesOutput(result.output)
        }
    }

    companion object {
        fun parseAdbDevicesOutput(output: String): List<AdbDevice> {
            return output
                .lineSequence()
                .map { it.trim() }
                .filter { line ->
                    line.isNotEmpty() &&
                        !line.startsWith("List of devices") &&
                        !line.startsWith("* daemon")
                }
                .mapNotNull { line ->
                    val tokens = line.split(Regex("\\s+"))
                    if (tokens.size < 2) return@mapNotNull null

                    val serial = tokens[0]
                    val state = when (tokens[1].lowercase()) {
                        "device" -> AdbDeviceState.DEVICE
                        "unauthorized" -> AdbDeviceState.UNAUTHORIZED
                        "offline" -> AdbDeviceState.OFFLINE
                        else -> AdbDeviceState.UNKNOWN
                    }
                    val metadata = tokens.drop(2)
                        .mapNotNull { token ->
                            val separatorIndex = token.indexOf(':')
                            if (separatorIndex <= 0) {
                                null
                            } else {
                                token.substring(0, separatorIndex) to token.substring(separatorIndex + 1)
                            }
                        }
                        .toMap()

                    AdbDevice(
                        serial = serial,
                        state = state,
                        model = metadata["model"].orEmpty(),
                        product = metadata["product"].orEmpty(),
                        device = metadata["device"].orEmpty()
                    )
                }
                .toList()
        }
    }
}
