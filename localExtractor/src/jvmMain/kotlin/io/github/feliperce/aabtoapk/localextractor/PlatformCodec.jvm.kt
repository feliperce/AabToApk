package io.github.feliperce.aabtoapk.localextractor

import java.io.ByteArrayOutputStream
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.util.zip.Deflater
import java.util.zip.Inflater

actual suspend fun platformInflateRaw(compressed: ByteArray): ByteArray {
    val inflater = Inflater(true)
    try {
        inflater.setInput(compressed)
        val out = ByteArrayOutputStream(compressed.size * 2)
        val buf = ByteArray(16384)
        while (!inflater.finished()) {
            val count = inflater.inflate(buf)
            if (count == 0) {
                if (inflater.needsInput() || inflater.needsDictionary()) break
            } else {
                out.write(buf, 0, count)
            }
        }
        return out.toByteArray()
    } finally {
        inflater.end()
    }
}

actual suspend fun platformDeflateRaw(uncompressed: ByteArray): ByteArray {
    val deflater = Deflater(6, true)
    try {
        deflater.setInput(uncompressed)
        deflater.finish()
        val out = ByteArrayOutputStream(uncompressed.size / 2 + 64)
        val buf = ByteArray(16384)
        while (!deflater.finished()) {
            val count = deflater.deflate(buf)
            if (count == 0) break
            out.write(buf, 0, count)
        }
        return out.toByteArray()
    } finally {
        deflater.end()
    }
}

actual suspend fun platformSignRsaSha256(pkcs8PrivateKey: ByteArray, data: ByteArray): ByteArray {
    val key = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(pkcs8PrivateKey))
    val sig = Signature.getInstance("SHA256withRSA")
    sig.initSign(key)
    sig.update(data)
    return sig.sign()
}

actual suspend fun platformSignEcdsaSha256(pkcs8PrivateKey: ByteArray, data: ByteArray): ByteArray {
    val key = KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(pkcs8PrivateKey))
    val sig = Signature.getInstance("SHA256withECDSA")
    sig.initSign(key)
    sig.update(data)
    return sig.sign()
}
