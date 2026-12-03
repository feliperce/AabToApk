package io.github.feliperce.aabtoapk.utils.extractor

import com.android.tools.build.bundletool.androidtools.Aapt2Command
import com.android.tools.build.bundletool.commands.BuildApksCommand
import com.android.tools.build.bundletool.model.Password
import com.android.tools.build.bundletool.model.SigningConfiguration
import io.github.feliperce.aabtoapk.utils.platform.PlatformUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Paths
import java.util.*
import java.util.zip.ZipFile

class ApksExtractor(
    private val aabPath: String,
    private val outputApksPath: String,
    private val buildToolsPath: String
) {

    private var signingConfig: SigningConfiguration? = null
    private val platformUtils = PlatformUtils()

    suspend fun setSignConfig(
        keystorePath: String,
        keyAlias: String,
        keystorePassword: String,
        keyPassword: String,
        onFailure: (error: ErrorMsg) -> Unit
    ) = withContext(Dispatchers.IO) {
        async {
            runCatching {
                signingConfig = SigningConfiguration.extractFromKeystore(
                    Paths.get(keystorePath),
                    keyAlias,
                    Optional.of(Password.createFromStringValue("pass:$keystorePassword")),
                    Optional.of(Password.createFromStringValue("pass:$keyPassword"))
                )
            }.onFailure { failure ->
                onFailure(
                    ErrorMsg(
                        type = ErrorType.SIGN_FAILURE,
                        detail = failure.toErrorDetail()
                    )
                )
            }
        }.await()
    }

    suspend fun aabToApks(
        apksFileName: String = "",
        extractorOption: ExtractorOption,
        onSuccess: (output: String, fileName: String) -> Unit,
        onFailure: (errorMsg: ErrorMsg) -> Unit
    ) = withContext(Dispatchers.IO) {
        async {
            if (signingConfig != null) {
                runCatching {
                    val baseFileName = apksFileName.ifEmpty {
                        "extracted"
                    }.substringBeforeLast(".")

                    val newApksFileName = "$baseFileName.apks"

                    val outputDir = File(outputApksPath)
                    if (!outputDir.exists()) {
                        outputDir.mkdirs()
                    }

                    val formattedOutputPath = File(outputDir, newApksFileName).absolutePath
                    val aapt2Path = File(
                        buildToolsPath,
                        "aapt2${platformUtils.getPlatformExtension()}"
                    ).absolutePath

                    BuildApksCommand.builder()
                        .setBundlePath(Paths.get(aabPath))
                        .setSigningConfiguration(
                            signingConfig
                        )
                        .setAapt2Command(Aapt2Command.createFromExecutablePath(Paths.get(aapt2Path)))
                        .setOverwriteOutput(true)
                        .setOutputFile(Paths.get(formattedOutputPath))
                        .setApkBuildMode(extractorOption.toApkBuildMode())
                        .build()
                        .execute()

                    val absolutPath = if (extractorOption == ExtractorOption.UNIVERSAL_APK) {
                        unzipUniversalApks(
                            formattedOutputPath,
                            baseFileName
                        )
                    } else {
                        formattedOutputPath
                    }

                    if (absolutPath.isEmpty()) {
                        onFailure(
                            ErrorMsg(
                                type = ErrorType.AAB_EXTRACT_FAILURE,
                                detail = "universal.apk entry not found in generated archive"
                            )
                        )
                    } else {
                        onSuccess(absolutPath, newApksFileName)
                    }
                }.onFailure { failure ->
                    failure.printStackTrace()
                    onFailure(
                        ErrorMsg(
                            type = ErrorType.AAB_EXTRACT_FAILURE,
                            detail = failure.toErrorDetail()
                        )
                    )
                }
            } else {
                onFailure(
                    ErrorMsg(
                        type = ErrorType.SIGN_FAILURE,
                        detail = "Signing configuration is missing"
                    )
                )
            }
        }.await()
    }

    private suspend fun unzipUniversalApks(
        apksPath: String,
        apksFileName: String
    ): String {
        return withContext(Dispatchers.IO) {
            val outputFilePath = File(outputApksPath, "$apksFileName-(universal).apk").absolutePath
            var success = false
            ZipFile(apksPath).use { zipFile ->
                val universalApkEntry = zipFile.entries().asSequence()
                    .find { it.name == "universal.apk" }

                universalApkEntry?.let { entry ->
                    zipFile.getInputStream(entry).use { input ->
                        val outputFile = File(outputFilePath)
                        outputFile.outputStream().buffered().use { output ->
                            input.copyTo(output, bufferSize = 4096)
                        }
                    }
                    success = true
                }
            }
            if (success) {
                File(apksPath).delete()
                return@withContext outputFilePath
            }
            return@withContext ""
        }
    }

    enum class ExtractorOption(val id: String, val extension: String) {
        APKS("apks",".apks"),
        UNIVERSAL_APK("apk",".apk");
    }

    private fun ExtractorOption.toApkBuildMode() =
        when (this) {
            ExtractorOption.UNIVERSAL_APK -> {
                BuildApksCommand.ApkBuildMode.UNIVERSAL
            }
            else -> BuildApksCommand.ApkBuildMode.DEFAULT
        }
}
