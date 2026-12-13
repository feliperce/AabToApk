@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package io.github.feliperce.aabtoapk.localextractor

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.js.JsAny

private fun jsIsWorkerEnvironment(): Boolean = js(
    "typeof WorkerGlobalScope !== 'undefined' && self instanceof WorkerGlobalScope"
)

private fun jsNowMs(): Double = js("Date.now()")

private fun jsPostReady(): Unit = js("self.postMessage({ type: 'ready' })")

private fun jsPostProgress(stage: String, fraction: Double): Unit = js(
    "self.postMessage({ type: 'progress', stage: stage, fraction: fraction })"
)

private fun jsPostDone(
    apkBuffer: JsAny,
    sizeBytes: Double,
    durationMs: Double,
    convertedXmlCount: Int
): Unit = js(
    "self.postMessage({ type: 'done', apkBuffer: apkBuffer, sizeBytes: sizeBytes, durationMs: durationMs, convertedXmlCount: convertedXmlCount }, [apkBuffer])"
)

private fun jsPostError(message: String): Unit = js(
    "self.postMessage({ type: 'error', message: message })"
)

private fun jsRegisterWorkerHandler(
    onRequest: (
        aabBuffer: JsAny,
        isDebugKeystore: Boolean,
        keystoreBuffer: JsAny?,
        storePassword: String,
        alias: String,
        keyPassword: String
    ) -> Unit
): Unit = js(
    """
    {
        self.onmessage = async (event) => {
            try {
                const data = event.data;
                if (!data || data.type !== 'convert') return;
                self.postMessage({ type: 'progress', stage: 'READING_AAB', fraction: 0.02 });
                const aabBuffer = data.aabFile ? await data.aabFile.arrayBuffer() : data.aabBuffer;
                const keystoreBuffer = data.keystoreFile
                    ? await data.keystoreFile.arrayBuffer()
                    : (data.keystoreBuffer || null);
                onRequest(
                    aabBuffer,
                    Boolean(data.isDebugKeystore),
                    keystoreBuffer,
                    String(data.storePassword || ''),
                    String(data.alias || ''),
                    String(data.keyPassword || '')
                );
            } catch (e) {
                self.postMessage({ type: 'error', message: String(e && e.message ? e.message : e) });
            }
        };
    }
    """
)

fun main() {
    if (!jsIsWorkerEnvironment()) return

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    jsRegisterWorkerHandler { aabBuffer, isDebugKeystore, keystoreBuffer, storePassword, alias, keyPassword ->
        scope.launch {
            val startedAt = jsNowMs()
            try {
                val aabBytes = jsArrayBufferToKotlinByteArray(aabBuffer)
                val signingKey = if (isDebugKeystore) {
                    DebugSigningKey.create()
                } else {
                    val ksBuf = keystoreBuffer
                        ?: throw IllegalArgumentException("Keystore file is missing")
                    KeystoreReader.readKey(
                        keystoreBytes = jsArrayBufferToKotlinByteArray(ksBuf),
                        storePassword = storePassword,
                        alias = alias,
                        keyPassword = keyPassword
                    )
                }

                val result = LocalAabToApkConverter.convert(
                    aabBytes = aabBytes,
                    signingKey = signingKey,
                    onProgress = { progress ->
                        jsPostProgress(progress.stage.name, progress.fraction.toDouble())
                    }
                )

                val apkBuffer = result.apkBytes.toJsArrayBuffer()
                val elapsed = (jsNowMs() - startedAt).coerceAtLeast(1.0)
                jsPostDone(
                    apkBuffer = apkBuffer,
                    sizeBytes = result.apkBytes.size.toDouble(),
                    durationMs = elapsed,
                    convertedXmlCount = result.convertedXmlCount
                )
            } catch (t: Throwable) {
                jsPostError(t.message ?: t::class.simpleName ?: "Extraction failed")
            }
        }
    }

    jsPostReady()
}
