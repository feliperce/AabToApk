package feature.extractor

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import feature.extractor.model.ExtractorFormData
import io.github.feliperce.aabtoapk.localextractor.DebugSigningKey
import io.github.feliperce.aabtoapk.localextractor.KeystoreReader
import io.github.feliperce.aabtoapk.localextractor.LocalAabToApkConverter
import io.github.feliperce.aabtoapk.utils.extractor.ErrorMsg
import io.github.feliperce.aabtoapk.utils.extractor.ErrorType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import shared.settings.SettingsData
import java.io.File

class AndroidNativeExtractor(
    private val context: Context
) : NativeExtractor {

    override suspend fun extractAab(
        formData: ExtractorFormData,
        onSuccess: (String) -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        val aabInput = withContext(Dispatchers.IO) {
            runCatching { readInputFile(formData.aabPath) }
        }.getOrElse { error ->
            withContext(Dispatchers.Main) {
                onFailure(
                    ErrorMsg(
                        type = ErrorType.AAB_EXTRACT_FAILURE,
                        detail = error.toReadableDetail()
                    )
                )
            }
            return
        }

        val signingKey = withContext(Dispatchers.IO) {
            runCatching {
                if (formData.useDebugKeystore) {
                    DebugSigningKey.create()
                } else {
                    val keystore = formData.keystore
                    val keystoreInput = readInputFile(
                        pathOrUri = keystore.path,
                        takePersistablePermission = true
                    )
                    KeystoreReader.readKey(
                        keystoreBytes = keystoreInput.bytes,
                        storePassword = keystore.password,
                        alias = keystore.keyAlias,
                        keyPassword = keystore.keyPassword
                    )
                }
            }
        }.getOrElse { error ->
            withContext(Dispatchers.Main) {
                onFailure(
                    ErrorMsg(
                        type = ErrorType.SIGN_FAILURE,
                        detail = error.toReadableDetail()
                    )
                )
            }
            return
        }

        val conversionResult = withContext(Dispatchers.Default) {
            runCatching {
                LocalAabToApkConverter.convert(
                    aabBytes = aabInput.bytes,
                    signingKey = signingKey
                )
            }
        }.getOrElse { error ->
            withContext(Dispatchers.Main) {
                onFailure(
                    ErrorMsg(
                        type = ErrorType.AAB_EXTRACT_FAILURE,
                        detail = error.toReadableDetail()
                    )
                )
            }
            return
        }

        val outputFile = withContext(Dispatchers.IO) {
            runCatching {
                val outputDir = File(context.filesDir, "extracted").apply { mkdirs() }
                val baseName = sanitizeBaseName(aabInput.displayName)
                val targetFile = File(outputDir, "$baseName-(universal).apk")
                targetFile.writeBytes(conversionResult.apkBytes)
                targetFile
            }
        }.getOrElse { error ->
            withContext(Dispatchers.Main) {
                onFailure(
                    ErrorMsg(
                        type = ErrorType.AAB_EXTRACT_FAILURE,
                        detail = error.toReadableDetail()
                    )
                )
            }
            return
        }

        withContext(Dispatchers.Main) {
            onSuccess(outputFile.absolutePath)
        }
    }

    override suspend fun installApks(
        apksPath: String,
        settingsData: SettingsData,
        deviceId: String?,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        installApk(apksPath, settingsData, deviceId, onSuccess, onFailure)
    }

    override suspend fun installApk(
        apkPath: String,
        settingsData: SettingsData,
        deviceId: String?,
        onSuccess: () -> Unit,
        onFailure: (ErrorMsg) -> Unit
    ) {
        withContext(Dispatchers.Main) {
            try {
                val file = File(apkPath)
                if (!file.isFile) {
                    onFailure(
                        ErrorMsg(
                            type = ErrorType.INSTALL_APK_ERROR,
                            detail = "APK file not found: $apkPath"
                        )
                    )
                    return@withContext
                }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(intent)
                onSuccess()
            } catch (e: Exception) {
                onFailure(
                    ErrorMsg(
                        type = ErrorType.INSTALL_APK_ERROR,
                        detail = e.toReadableDetail()
                    )
                )
            }
        }
    }

    private fun readInputFile(
        pathOrUri: String,
        takePersistablePermission: Boolean = false
    ): InputFileData {
        require(pathOrUri.isNotBlank()) { "File path is empty" }
        val lower = pathOrUri.lowercase()
        if (lower.startsWith("content://") || lower.startsWith("file://")) {
            val uri = Uri.parse(pathOrUri)
            if (takePersistablePermission && lower.startsWith("content://")) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                }
            }
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Unable to open selected file")
            val displayName = resolveDisplayName(uri)
            return InputFileData(bytes = bytes, displayName = displayName)
        }
        val file = File(pathOrUri)
        if (!file.isFile) {
            throw IllegalStateException("File not found: $pathOrUri")
        }
        return InputFileData(bytes = file.readBytes(), displayName = file.name)
    }

    private fun resolveDisplayName(uri: Uri): String {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    val name = cursor.getString(index)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        return uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.substringAfterLast(':')
            ?.takeIf { it.isNotBlank() }
            ?: "extracted.aab"
    }

    private fun sanitizeBaseName(displayName: String): String {
        val fileName = displayName
            .substringAfterLast('/')
            .substringAfterLast('\\')
        val withoutExt = if (fileName.endsWith(".aab", ignoreCase = true)) {
            fileName.dropLast(4)
        } else {
            fileName.substringBeforeLast('.')
        }
        val cleaned = withoutExt.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_')
        return cleaned.ifBlank { "extracted" }
    }

    private fun Throwable.toReadableDetail(): String {
        val root = generateSequence(this) { it.cause }.last()
        val primary = message?.trim().orEmpty()
        val rootMsg = root.message?.trim().orEmpty()
        return when {
            rootMsg.isNotEmpty() && rootMsg != primary && primary.isNotEmpty() -> "$primary\n$rootMsg"
            primary.isNotEmpty() -> primary
            rootMsg.isNotEmpty() -> rootMsg
            else -> this::class.simpleName ?: toString()
        }
    }

    private data class InputFileData(
        val bytes: ByteArray,
        val displayName: String
    )
}
