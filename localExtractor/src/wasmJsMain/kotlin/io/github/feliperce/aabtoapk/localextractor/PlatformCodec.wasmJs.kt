package io.github.feliperce.aabtoapk.localextractor

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.JsString

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsNewArrayBuffer(length: Int): JsAny = js("new ArrayBuffer(length)")

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsUint8ArrayFromBuffer(buffer: JsAny): JsAny = js("new Uint8Array(buffer)")

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsNewDataViewFromBuffer(buffer: JsAny): JsAny = js("new DataView(buffer)")

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsNewDataViewFromUint8(arr: JsAny): JsAny = js("new DataView(arr.buffer, arr.byteOffset, arr.byteLength)")

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsUint8ByteLength(arr: JsAny): Int = js("arr.byteLength")

@OptIn(ExperimentalWasmJsInterop::class)
internal fun jsBufferByteLength(buffer: JsAny): Int = js("buffer.byteLength")

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsGetInt32LE(dv: JsAny, offset: Int): Int = js("dv.getInt32(offset, true)")

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsGetUint8(dv: JsAny, offset: Int): Int = js("dv.getUint8(offset)")

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsSetInt32LE(dv: JsAny, offset: Int, value: Int): Unit = js("dv.setInt32(offset, value, true)")

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsSetUint8(dv: JsAny, offset: Int, value: Int): Unit = js("dv.setUint8(offset, value)")

@OptIn(ExperimentalWasmJsInterop::class)
internal fun ByteArray.toJsArrayBuffer(): JsAny {
    val buffer = jsNewArrayBuffer(size)
    val dv = jsNewDataViewFromBuffer(buffer)
    var i = 0
    val alignedEnd = size and 3.inv()
    while (i < alignedEnd) {
        val word = (this[i].toInt() and 0xFF) or
            ((this[i + 1].toInt() and 0xFF) shl 8) or
            ((this[i + 2].toInt() and 0xFF) shl 16) or
            ((this[i + 3].toInt() and 0xFF) shl 24)
        jsSetInt32LE(dv, i, word)
        i += 4
    }
    while (i < size) {
        jsSetUint8(dv, i, this[i].toInt() and 0xFF)
        i++
    }
    return buffer
}

@OptIn(ExperimentalWasmJsInterop::class)
internal fun ByteArray.toJsUint8Array(): JsAny = jsUint8ArrayFromBuffer(toJsArrayBuffer())

@OptIn(ExperimentalWasmJsInterop::class)
internal fun jsArrayBufferToKotlinByteArray(buffer: JsAny): ByteArray {
    val len = jsBufferByteLength(buffer)
    val dv = jsNewDataViewFromBuffer(buffer)
    return dataViewToByteArray(dv, len)
}

@OptIn(ExperimentalWasmJsInterop::class)
internal fun JsAny.toKotlinByteArray(): ByteArray {
    val len = jsUint8ByteLength(this)
    val dv = jsNewDataViewFromUint8(this)
    return dataViewToByteArray(dv, len)
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun dataViewToByteArray(dv: JsAny, len: Int): ByteArray {
    val out = ByteArray(len)
    var i = 0
    val alignedEnd = len and 3.inv()
    while (i < alignedEnd) {
        val word = jsGetInt32LE(dv, i)
        out[i] = (word and 0xFF).toByte()
        out[i + 1] = ((word ushr 8) and 0xFF).toByte()
        out[i + 2] = ((word ushr 16) and 0xFF).toByte()
        out[i + 3] = ((word ushr 24) and 0xFF).toByte()
        i += 4
    }
    while (i < len) {
        out[i] = jsGetUint8(dv, i).toByte()
        i++
    }
    return out
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsTransformRawDeflate(
    input: JsAny,
    isCompress: Boolean,
    onSuccess: (JsAny) -> Unit,
    onError: (JsString) -> Unit
): Unit = js(
    """
    {
        (async () => {
            try {
                const stream = isCompress
                    ? new CompressionStream("deflate-raw")
                    : new DecompressionStream("deflate-raw");
                const writer = stream.writable.getWriter();
                const writePromise = writer.write(input).then(() => writer.close());
                const buf = await new Response(stream.readable).arrayBuffer();
                await writePromise;
                onSuccess(new Uint8Array(buf));
            } catch (e) {
                onError(String(e));
            }
        })();
    }
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsSignWebCrypto(
    pkcs8: JsAny,
    data: JsAny,
    isRsa: Boolean,
    onSuccess: (JsAny) -> Unit,
    onError: (JsString) -> Unit
): Unit = js(
    """
    {
        (async () => {
            try {
                const subtle = globalThis.crypto && globalThis.crypto.subtle;
                if (!subtle) {
                    throw new Error("Web Crypto API is unavailable (requires HTTPS or localhost)");
                }
                const importAlgo = isRsa
                    ? { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }
                    : { name: "ECDSA", namedCurve: "P-256" };
                const key = await subtle.importKey("pkcs8", pkcs8, importAlgo, false, ["sign"]);
                const signAlgo = isRsa
                    ? { name: "RSASSA-PKCS1-v1_5" }
                    : { name: "ECDSA", hash: "SHA-256" };
                const sig = await subtle.sign(signAlgo, key, data);
                onSuccess(new Uint8Array(sig));
            } catch (e) {
                onError(String(e));
            }
        })();
    }
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
actual suspend fun platformInflateRaw(compressed: ByteArray): ByteArray = suspendCoroutine { cont ->
    jsTransformRawDeflate(
        input = compressed.toJsUint8Array(),
        isCompress = false,
        onSuccess = { out -> cont.resume(out.toKotlinByteArray()) },
        onError = { err -> cont.resumeWithException(IllegalStateException(err.toString())) }
    )
}

@OptIn(ExperimentalWasmJsInterop::class)
actual suspend fun platformDeflateRaw(uncompressed: ByteArray): ByteArray = suspendCoroutine { cont ->
    jsTransformRawDeflate(
        input = uncompressed.toJsUint8Array(),
        isCompress = true,
        onSuccess = { out -> cont.resume(out.toKotlinByteArray()) },
        onError = { err -> cont.resumeWithException(IllegalStateException(err.toString())) }
    )
}

@OptIn(ExperimentalWasmJsInterop::class)
actual suspend fun platformSignRsaSha256(pkcs8PrivateKey: ByteArray, data: ByteArray): ByteArray = suspendCoroutine { cont ->
    jsSignWebCrypto(
        pkcs8 = pkcs8PrivateKey.toJsUint8Array(),
        data = data.toJsUint8Array(),
        isRsa = true,
        onSuccess = { out -> cont.resume(out.toKotlinByteArray()) },
        onError = { err -> cont.resumeWithException(IllegalStateException(err.toString())) }
    )
}

@OptIn(ExperimentalWasmJsInterop::class)
actual suspend fun platformSignEcdsaSha256(pkcs8PrivateKey: ByteArray, data: ByteArray): ByteArray {
    val rawP1363 = suspendCoroutine<ByteArray> { cont ->
        jsSignWebCrypto(
            pkcs8 = pkcs8PrivateKey.toJsUint8Array(),
            data = data.toJsUint8Array(),
            isRsa = false,
            onSuccess = { out -> cont.resume(out.toKotlinByteArray()) },
            onError = { err -> cont.resumeWithException(IllegalStateException(err.toString())) }
        )
    }
    return ecdsaP1363ToDer(rawP1363)
}

private fun ecdsaP1363ToDer(raw: ByteArray): ByteArray {
    val half = raw.size / 2
    val r = encodeDerInteger(raw.copyOfRange(0, half))
    val s = encodeDerInteger(raw.copyOfRange(half, raw.size))
    val seqLen = r.size + s.size
    val out = LittleEndianWriter(seqLen + 4)
    out.writeByte(0x30)
    if (seqLen < 128) {
        out.writeByte(seqLen)
    } else {
        out.writeByte(0x81)
        out.writeByte(seqLen)
    }
    out.writeBytes(r)
    out.writeBytes(s)
    return out.toByteArray()
}

private fun encodeDerInteger(unsignedBytes: ByteArray): ByteArray {
    var start = 0
    while (start < unsignedBytes.size - 1 && unsignedBytes[start] == 0.toByte()) {
        start++
    }
    val needsLeadingZero = (unsignedBytes[start].toInt() and 0x80) != 0
    val len = (unsignedBytes.size - start) + if (needsLeadingZero) 1 else 0
    val out = LittleEndianWriter(len + 2)
    out.writeByte(0x02)
    out.writeByte(len)
    if (needsLeadingZero) out.writeByte(0)
    out.writeBytes(unsignedBytes, start, unsignedBytes.size - start)
    return out.toByteArray()
}
