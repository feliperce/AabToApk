package io.github.feliperce.aabtoapk.localextractor

object JksKeystoreReader {
    private const val JKS_MAGIC = 0xFEEDFEED.toInt()
    private val RSA_OID = byteArrayOf(0x06, 0x09, 0x2A, 0x86.toByte(), 0x48, 0x86.toByte(), 0xF7.toByte(), 0x0D, 0x01, 0x01, 0x01)
    private val EC_OID = byteArrayOf(0x06, 0x07, 0x2A, 0x86.toByte(), 0x48, 0xCE.toByte(), 0x3D, 0x02, 0x01)

    fun readKey(
        jksBytes: ByteArray,
        storePassword: String,
        alias: String,
        keyPassword: String
    ): SigningKeyMaterial {
        val r = BigEndianReader(jksBytes)
        val magic = r.readI32()
        if (magic != JKS_MAGIC) {
            throw IllegalArgumentException("Unsupported keystore format (expected JKS keystore)")
        }
        val version = r.readI32()
        if (version != 1 && version != 2) {
            throw IllegalArgumentException("Unsupported JKS version $version")
        }
        val entryCount = r.readI32()
        val targetAlias = alias.lowercase()

        var foundProtectedKey: ByteArray? = null
        var foundCerts: List<ByteArray>? = null

        repeat(entryCount) {
            val tag = r.readI32()
            val entryAlias = r.readUtf()
            r.readI64()
            when (tag) {
                1 -> {
                    val protectedKeyLen = r.readI32()
                    val protectedKey = r.readBytes(protectedKeyLen)
                    val certCount = r.readI32()
                    val certs = ArrayList<ByteArray>(certCount)
                    repeat(certCount) {
                        if (version == 2) {
                            r.readUtf()
                        }
                        val certLen = r.readI32()
                        certs += r.readBytes(certLen)
                    }
                    if (entryAlias.lowercase() == targetAlias) {
                        foundProtectedKey = protectedKey
                        foundCerts = certs
                    }
                }
                2 -> {
                    if (version == 2) {
                        r.readUtf()
                    }
                    val certLen = r.readI32()
                    r.skip(certLen)
                }
                else -> throw IllegalArgumentException("Unknown JKS entry tag $tag")
            }
        }

        val expectedDigest = r.readBytes(20)
        val computedDigest = computeStoreDigest(jksBytes, jksBytes.size - 20, storePassword)
        if (!expectedDigest.contentEquals(computedDigest)) {
            throw IllegalArgumentException("Invalid keystore password or corrupted keystore")
        }

        val protectedKey = foundProtectedKey
            ?: throw IllegalArgumentException("Key alias '$alias' not found in keystore")
        val certs = foundCerts.orEmpty()
        if (certs.isEmpty()) {
            throw IllegalArgumentException("No certificate found for alias '$alias'")
        }

        val encryptedPayload = unwrapProtectedPrivateKeyInfo(protectedKey)
        val pkcs8 = decryptSunKeyProtector(encryptedPayload, keyPassword)
        val spki = extractSubjectPublicKeyInfo(certs.first())
        val algorithm = detectAlgorithm(spki)

        return SigningKeyMaterial(
            algorithm = algorithm,
            privateKeyPkcs8 = pkcs8,
            publicKeySpki = spki,
            certificateChainX509 = certs
        )
    }

    private fun computeStoreDigest(jksBytes: ByteArray, dataLength: Int, password: String): ByteArray {
        val sha = Sha1Digest()
        val pwBytes = encodeUtf16Be(password)
        sha.update(pwBytes)
        sha.update("Mighty Aphrodite".encodeToByteArray())
        sha.update(jksBytes, 0, dataLength)
        return sha.digest()
    }

    private fun unwrapProtectedPrivateKeyInfo(der: ByteArray): ByteArray {
        val p = DerParser(der)
        val seq = p.readElement(0x30)
        val inner = DerParser(seq)
        inner.readElement(0x30)
        return inner.readElement(0x04)
    }

    private fun decryptSunKeyProtector(protectedKey: ByteArray, keyPassword: String): ByteArray {
        if (protectedKey.size < 41) {
            throw IllegalArgumentException("Invalid protected key payload")
        }
        val salt = protectedKey.copyOfRange(0, 20)
        val encLen = protectedKey.size - 40
        val encrypted = protectedKey.copyOfRange(20, 20 + encLen)
        val expectedCheck = protectedKey.copyOfRange(20 + encLen, protectedKey.size)

        val pwBytes = encodeUtf16Be(keyPassword)
        val plain = ByteArray(encLen)
        var digest = salt
        var offset = 0
        while (offset < encLen) {
            val sha = Sha1Digest()
            sha.update(pwBytes)
            sha.update(digest)
            digest = sha.digest()
            val take = minOf(20, encLen - offset)
            for (i in 0 until take) {
                plain[offset + i] = (encrypted[offset + i].toInt() xor digest[i].toInt()).toByte()
            }
            offset += take
        }

        val checkSha = Sha1Digest()
        checkSha.update(pwBytes)
        checkSha.update(plain)
        val computedCheck = checkSha.digest()
        if (!expectedCheck.contentEquals(computedCheck)) {
            throw IllegalArgumentException("Invalid key password for alias")
        }
        return plain
    }

    private fun extractSubjectPublicKeyInfo(certDer: ByteArray): ByteArray {
        val certParser = DerParser(certDer)
        val certSeq = certParser.readElement(0x30)
        val outer = DerParser(certSeq)
        val tbsCert = outer.readElement(0x30)
        val tbs = DerParser(tbsCert)
        if (tbs.peekTag() == 0xA0) {
            tbs.readAnyRaw()
        }
        tbs.readAnyRaw()
        tbs.readAnyRaw()
        tbs.readAnyRaw()
        tbs.readAnyRaw()
        tbs.readAnyRaw()
        return tbs.readAnyRaw()
    }

    private fun detectAlgorithm(spki: ByteArray): KeyAlgorithm {
        if (containsSubarray(spki, RSA_OID)) return KeyAlgorithm.RSA
        if (containsSubarray(spki, EC_OID)) return KeyAlgorithm.EC_P256
        throw IllegalArgumentException("Unsupported signing key algorithm (only RSA and EC P-256 are supported)")
    }

    private fun containsSubarray(haystack: ByteArray, needle: ByteArray): Boolean {
        if (needle.size > haystack.size) return false
        outer@ for (i in 0..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return true
        }
        return false
    }

    private fun encodeUtf16Be(s: String): ByteArray {
        val out = ByteArray(s.length * 2)
        for (i in s.indices) {
            val c = s[i].code
            out[i * 2] = ((c ushr 8) and 0xFF).toByte()
            out[i * 2 + 1] = (c and 0xFF).toByte()
        }
        return out
    }

    private class BigEndianReader(private val data: ByteArray) {
        private var pos = 0

        fun readI32(): Int {
            val v = ((data[pos].toInt() and 0xFF) shl 24) or
                ((data[pos + 1].toInt() and 0xFF) shl 16) or
                ((data[pos + 2].toInt() and 0xFF) shl 8) or
                (data[pos + 3].toInt() and 0xFF)
            pos += 4
            return v
        }

        fun readI64(): Long {
            val hi = readI32().toLong() and 0xFFFFFFFFL
            val lo = readI32().toLong() and 0xFFFFFFFFL
            return (hi shl 32) or lo
        }

        fun readU16(): Int {
            val v = ((data[pos].toInt() and 0xFF) shl 8) or (data[pos + 1].toInt() and 0xFF)
            pos += 2
            return v
        }

        fun readUtf(): String {
            val len = readU16()
            val s = data.decodeToString(pos, pos + len)
            pos += len
            return s
        }

        fun readBytes(count: Int): ByteArray {
            val out = data.copyOfRange(pos, pos + count)
            pos += count
            return out
        }

        fun skip(count: Int) {
            pos += count
        }
    }

    private class DerParser(private val data: ByteArray) {
        private var pos = 0

        fun peekTag(): Int = data[pos].toInt() and 0xFF

        fun readElement(expectedTag: Int): ByteArray {
            val tag = data[pos++].toInt() and 0xFF
            if (tag != expectedTag) {
                throw IllegalArgumentException("Unexpected DER tag 0x${tag.toString(16)}, expected 0x${expectedTag.toString(16)}")
            }
            val len = readLength()
            val out = data.copyOfRange(pos, pos + len)
            pos += len
            return out
        }

        fun readAnyRaw(): ByteArray {
            val start = pos
            pos++
            val len = readLength()
            val end = pos + len
            pos = end
            return data.copyOfRange(start, end)
        }

        private fun readLength(): Int {
            val first = data[pos++].toInt() and 0xFF
            if ((first and 0x80) == 0) return first
            val count = first and 0x7F
            var len = 0
            repeat(count) {
                len = (len shl 8) or (data[pos++].toInt() and 0xFF)
            }
            return len
        }
    }
}
