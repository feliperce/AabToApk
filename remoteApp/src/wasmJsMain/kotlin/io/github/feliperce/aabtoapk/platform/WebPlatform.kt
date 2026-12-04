@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package io.github.feliperce.aabtoapk.platform

import kotlinx.browser.window

private const val THEME_STORAGE_KEY = "aabtoapk_theme_mode"
private const val HISTORY_STORAGE_KEY = "aabtoapk_web_history"

private fun jsDateNow(): Double = js("Date.now()")

private fun jsFormatDateTime(epochMs: Double): String = js(
    "new Intl.DateTimeFormat(undefined, { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(epochMs))"
)

private fun jsCopyToClipboard(text: String): Unit = js(
    """{
        if (navigator.clipboard && navigator.clipboard.writeText) {
            navigator.clipboard.writeText(text).catch(function() {
                var area = document.createElement('textarea');
                area.value = text;
                area.style.position = 'fixed';
                area.style.opacity = '0';
                document.body.appendChild(area);
                area.select();
                document.execCommand('copy');
                document.body.removeChild(area);
            });
        } else {
            var area = document.createElement('textarea');
            area.value = text;
            area.style.position = 'fixed';
            area.style.opacity = '0';
            document.body.appendChild(area);
            area.select();
            document.execCommand('copy');
            document.body.removeChild(area);
        }
    }"""
)

private fun jsInt8ArrayLength(arr: JsAny): Int = js("arr.length")

private fun jsInt8ArrayGet(arr: JsAny, index: Int): Int = js("arr[index]")

private fun jsInvoke(fn: JsAny): Unit = js("fn()")

private fun jsRegisterWindowDrop(
    onDragChange: (Boolean) -> Unit,
    onDropFile: (String, JsAny) -> Unit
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
            file.arrayBuffer().then(function(buf) {
                onDropFile(file.name, new Int8Array(buf));
            });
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

actual fun loadHistoryJson(): String? {
    return runCatching {
        window.localStorage.getItem(HISTORY_STORAGE_KEY)
    }.getOrNull()
}

actual fun saveHistoryJson(json: String) {
    try {
        window.localStorage.setItem(HISTORY_STORAGE_KEY, json)
    } catch (_: Throwable) {
    }
}

actual fun clearHistoryStorage() {
    try {
        window.localStorage.removeItem(HISTORY_STORAGE_KEY)
    } catch (_: Throwable) {
    }
}

actual fun copyTextToClipboard(text: String) {
    try {
        jsCopyToClipboard(text)
    } catch (_: Throwable) {
    }
}

actual fun currentEpochMillis(): Long = jsDateNow().toLong()

actual fun formatEpochTime(epochMillis: Long): String {
    return runCatching {
        jsFormatDateTime(epochMillis.toDouble())
    }.getOrDefault("")
}

actual fun registerWebFileDropListener(
    onDraggingChanged: (Boolean) -> Unit,
    onFileDropped: (fileName: String, bytes: ByteArray) -> Unit
): () -> Unit {
    val cleanup = jsRegisterWindowDrop(
        onDragChange = onDraggingChanged,
        onDropFile = { fileName, jsBytes ->
            val len = jsInt8ArrayLength(jsBytes)
            val byteArray = ByteArray(len) { idx -> jsInt8ArrayGet(jsBytes, idx).toByte() }
            onFileDropped(fileName, byteArray)
        }
    )
    return {
        try {
            jsInvoke(cleanup)
        } catch (_: Throwable) {
        }
    }
}
