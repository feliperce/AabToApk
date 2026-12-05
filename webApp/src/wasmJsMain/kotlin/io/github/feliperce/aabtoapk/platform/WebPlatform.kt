@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package io.github.feliperce.aabtoapk.platform

import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.WebFile
import io.github.vinceglb.filekit.readBytes
import kotlinx.browser.window

private const val THEME_STORAGE_KEY = "aabtoapk_theme_mode"

actual class LocalFileHandle(internal val jsFile: JsAny)

private fun jsNewArrayBuffer(length: Int): JsAny = js("new ArrayBuffer(length)")

private fun jsNewDataViewFromBuffer(buffer: JsAny): JsAny = js("new DataView(buffer)")

private fun jsSetInt32LE(dv: JsAny, offset: Int, value: Int): Unit = js("dv.setInt32(offset, value, true)")

private fun jsSetUint8(dv: JsAny, offset: Int, value: Int): Unit = js("dv.setUint8(offset, value)")

private fun jsBlobFromBuffer(buffer: JsAny): JsAny = js("new Blob([buffer])")

private fun jsTriggerBlobDownload(blobUrl: String, fileName: String): Unit = js(
    """{
        var a = document.createElement('a');
        a.href = blobUrl;
        a.download = fileName;
        a.style.display = 'none';
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
    }"""
)

private fun jsRevokeBlobUrl(blobUrl: String): Unit = js("URL.revokeObjectURL(blobUrl)")

private fun jsInvoke(fn: JsAny): Unit = js("fn()")

private fun jsRegisterWindowDrop(
    onDragChange: (Boolean) -> Unit,
    onDropFile: (String, Double, JsAny) -> Unit
): JsAny = js(
    """{
        var depth = 0;
        var hasFiles = function(e) {
            if (!e.dataTransfer || !e.dataTransfer.types) return false;
            for (var i = 0; i < e.dataTransfer.types.length; i++) {
                if (e.dataTransfer.types[i] === 'Files') return true;
            }
            return false;
        };
        var onDragEnter = function(e) {
            if (!hasFiles(e)) return;
            e.preventDefault();
            depth += 1;
            if (depth === 1) onDragChange(true);
        };
        var onDragOver = function(e) {
            if (!hasFiles(e)) return;
            e.preventDefault();
            if (e.dataTransfer) e.dataTransfer.dropEffect = 'copy';
        };
        var onDragLeave = function(e) {
            if (depth > 0) {
                depth -= 1;
                if (depth === 0) onDragChange(false);
            }
        };
        var onDrop = function(e) {
            e.preventDefault();
            depth = 0;
            onDragChange(false);
            var files = e.dataTransfer && e.dataTransfer.files;
            if (!files || files.length === 0) return;
            var file = files[0];
            onDropFile(file.name, file.size, file);
        };
        window.addEventListener('dragenter', onDragEnter);
        window.addEventListener('dragover', onDragOver);
        window.addEventListener('dragleave', onDragLeave);
        window.addEventListener('drop', onDrop);
        return function() {
            window.removeEventListener('dragenter', onDragEnter);
            window.removeEventListener('dragover', onDragOver);
            window.removeEventListener('dragleave', onDragLeave);
            window.removeEventListener('drop', onDrop);
        };
    }"""
)

private fun jsStartExtractionWorker(
    aabFile: JsAny,
    keystoreFile: JsAny?,
    isDebugKeystore: Boolean,
    storePassword: String,
    alias: String,
    keyPassword: String,
    onProgress: (String, Double) -> Unit,
    onDone: (String, Double, Double) -> Unit,
    onError: (String) -> Unit
): JsAny = js(
    """{
        var workerUrl = new URL('./worker/localExtractorWorker.mjs', window.location.href);
        var worker = new Worker(workerUrl, { type: 'module' });
        var terminated = false;
        var started = false;

        var terminateWorker = function() {
            if (!terminated) {
                terminated = true;
                try { worker.terminate(); } catch (_) {}
            }
        };

        worker.onmessage = function(event) {
            if (terminated) return;
            var msg = event.data;
            if (!msg) return;
            if (msg.type === 'ready' && !started) {
                started = true;
                worker.postMessage({
                    type: 'convert',
                    aabFile: aabFile,
                    keystoreFile: keystoreFile,
                    isDebugKeystore: isDebugKeystore,
                    storePassword: storePassword,
                    alias: alias,
                    keyPassword: keyPassword
                });
            } else if (msg.type === 'progress') {
                onProgress(String(msg.stage || 'READING_AAB'), Number(msg.fraction || 0));
            } else if (msg.type === 'done') {
                var blob = new Blob([msg.apkBuffer], { type: 'application/vnd.android.package-archive' });
                var blobUrl = URL.createObjectURL(blob);
                terminateWorker();
                onDone(blobUrl, Number(msg.sizeBytes || 0), Number(msg.durationMs || 1));
            } else if (msg.type === 'error') {
                terminateWorker();
                onError(String(msg.message || 'Extraction failed'));
            }
        };

        worker.onerror = function(err) {
            if (terminated) return;
            terminateWorker();
            onError(String((err && err.message) ? err.message : 'Background worker failed to load'));
        };

        return terminateWorker;
    }"""
)

private fun byteArrayToJsBlob(bytes: ByteArray): JsAny {
    val buffer = jsNewArrayBuffer(bytes.size)
    val dv = jsNewDataViewFromBuffer(buffer)
    var i = 0
    val alignedEnd = bytes.size and 3.inv()
    while (i < alignedEnd) {
        val word = (bytes[i].toInt() and 0xFF) or
            ((bytes[i + 1].toInt() and 0xFF) shl 8) or
            ((bytes[i + 2].toInt() and 0xFF) shl 16) or
            ((bytes[i + 3].toInt() and 0xFF) shl 24)
        jsSetInt32LE(dv, i, word)
        i += 4
    }
    while (i < bytes.size) {
        jsSetUint8(dv, i, bytes[i].toInt() and 0xFF)
        i++
    }
    return jsBlobFromBuffer(buffer)
}

actual fun loadThemeMode(): ThemeMode {
    return runCatching {
        ThemeMode.fromKey(window.localStorage.getItem(THEME_STORAGE_KEY))
    }.getOrDefault(ThemeMode.SYSTEM)
}

actual fun saveThemeMode(mode: ThemeMode) {
    try {
        window.localStorage.setItem(THEME_STORAGE_KEY, mode.key)
    } catch (_: Throwable) {
    }
}

actual fun registerWebFileDropListener(
    onDraggingChanged: (Boolean) -> Unit,
    onFileDropped: (fileName: String, fileSize: Long, handle: LocalFileHandle) -> Unit
): () -> Unit {
    val cleanup = jsRegisterWindowDrop(
        onDragChange = onDraggingChanged,
        onDropFile = { fileName, fileSize, jsFile ->
            onFileDropped(fileName, fileSize.toLong(), LocalFileHandle(jsFile))
        }
    )
    return {
        try {
            jsInvoke(cleanup)
        } catch (_: Throwable) {
        }
    }
}

actual suspend fun PlatformFile.toLocalFileHandle(): LocalFileHandle {
    return when (val wf = this.webFile) {
        is WebFile.FileWrapper -> LocalFileHandle(wf.file)
        else -> LocalFileHandle(byteArrayToJsBlob(this.readBytes()))
    }
}

actual fun startLocalExtractionWorker(
    aabHandle: LocalFileHandle,
    keystoreHandle: LocalFileHandle?,
    isDebugKeystore: Boolean,
    storePassword: String,
    alias: String,
    keyPassword: String,
    onProgress: (stageName: String, fraction: Float) -> Unit,
    onSuccess: (WorkerExtractionResult) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    val cancelFn = jsStartExtractionWorker(
        aabFile = aabHandle.jsFile,
        keystoreFile = keystoreHandle?.jsFile,
        isDebugKeystore = isDebugKeystore,
        storePassword = storePassword,
        alias = alias,
        keyPassword = keyPassword,
        onProgress = { stage, fraction ->
            onProgress(stage, fraction.toFloat().coerceIn(0f, 1f))
        },
        onDone = { blobUrl, sizeBytes, durationMs ->
            onSuccess(
                WorkerExtractionResult(
                    blobUrl = blobUrl,
                    sizeBytes = sizeBytes.toLong(),
                    durationMs = durationMs.toLong()
                )
            )
        },
        onError = onError
    )
    return {
        try {
            jsInvoke(cancelFn)
        } catch (_: Throwable) {
        }
    }
}

actual fun triggerBlobDownload(blobUrl: String, fileName: String) {
    try {
        jsTriggerBlobDownload(blobUrl, fileName)
    } catch (_: Throwable) {
    }
}

actual fun revokeBlobUrl(blobUrl: String) {
    try {
        jsRevokeBlobUrl(blobUrl)
    } catch (_: Throwable) {
    }
}
