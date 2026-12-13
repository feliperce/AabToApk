package io.github.feliperce.aabtoapk.localextractor

expect suspend fun platformInflateRaw(compressed: ByteArray): ByteArray

expect suspend fun platformDeflateRaw(uncompressed: ByteArray): ByteArray

expect suspend fun platformSignRsaSha256(pkcs8PrivateKey: ByteArray, data: ByteArray): ByteArray

expect suspend fun platformSignEcdsaSha256(pkcs8PrivateKey: ByteArray, data: ByteArray): ByteArray
