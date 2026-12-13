package io.github.feliperce.aabtoapk.utils.extractor

import com.android.tools.build.bundletool.commands.InstallApksCommand
import com.android.tools.build.bundletool.device.DdmlibAdbServer
import io.github.feliperce.aabtoapk.utils.platform.PlatformUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Path

class ApksInstall(
    private val adbPath: String
) {
    private val platformUtils = PlatformUtils()

    suspend fun installApks(
        apksPath: String,
        deviceId: String? = null,
        onSuccess: () -> Unit,
        onFailure: (errorMsg: ErrorMsg) -> Unit
    ) = withContext(Dispatchers.IO) {

        val formattedAdbPath = File(adbPath, "adb${platformUtils.getPlatformExtension()}").absolutePath

        async {
            runCatching {
                val builder = InstallApksCommand.builder()
                    .setAdbPath(Path.of(formattedAdbPath))
                    .setAdbServer(DdmlibAdbServer.getInstance())
                    .setApksArchivePath(Path.of(apksPath))

                if (!deviceId.isNullOrBlank()) {
                    builder.setDeviceId(deviceId)
                }

                builder.build().execute()

                onSuccess()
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
