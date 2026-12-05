package io.github.feliperce.aabtoapk.platform

import io.github.vinceglb.filekit.PlatformFile

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode {
            return entries.firstOrNull { it.key == key } ?: SYSTEM
        }
    }
}

expect class LocalFileHandle

data class WorkerExtractionResult(
    val blobUrl: String,
    val sizeBytes: Long,
    val durationMs: Long
)

expect fun loadThemeMode(): ThemeMode

expect fun saveThemeMode(mode: ThemeMode)

expect fun registerWebFileDropListener(
    onDraggingChanged: (Boolean) -> Unit,
    onFileDropped: (fileName: String, fileSize: Long, handle: LocalFileHandle) -> Unit
): () -> Unit

expect suspend fun PlatformFile.toLocalFileHandle(): LocalFileHandle

expect fun startLocalExtractionWorker(
    aabHandle: LocalFileHandle,
    keystoreHandle: LocalFileHandle?,
    isDebugKeystore: Boolean,
    storePassword: String,
    alias: String,
    keyPassword: String,
    onProgress: (stageName: String, fraction: Float) -> Unit,
    onSuccess: (WorkerExtractionResult) -> Unit,
    onError: (String) -> Unit
): () -> Unit

expect fun triggerBlobDownload(blobUrl: String, fileName: String)

expect fun revokeBlobUrl(blobUrl: String)
