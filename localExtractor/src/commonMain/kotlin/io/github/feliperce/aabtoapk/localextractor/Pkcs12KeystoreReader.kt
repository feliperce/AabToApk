package io.github.feliperce.aabtoapk.localextractor

object Pkcs12KeystoreReader {
    private const val OID_PKCS7_DATA = "1.2.840.113549.1.7.1"
    private const val OID_PKCS7_ENCRYPTED_DATA = "1.2.840.113549.1.7.6"

    private const val OID_KEY_BAG = "1.2.840.113549.1.12.10.1.1"
    private const val OID_SHROUDED_KEY_BAG = "1.2.840.113549.1.12.10.1.2"
    private const val OID_CERT_BAG = "1.2.840.113549.1.12.10.1.3"
    private const val OID_X509_CERT = "1.2.840.113549.1.9.22.1"

    private const val OID_FRIENDLY_NAME = "1.2.840.113549.1.9.20"
    private const val OID_LOCAL_KEY_ID = "1.2.840.113549.1.9.21"

    private const val OID_PBES2 = "1.2.840.113549.1.5.13"
    private const val OID_PBKDF2 = "1.2.840.113549.1.5.12"
    private const val OID_HMAC_SHA1 = "1.2.840.113549.2.7"
    private const val OID_HMAC_SHA256 = "1.2.840.113549.2.9"
    private const val OID_HMAC_SHA512 = "1.2.840.113549.2.11"

    private const val OID_AES128_CBC = "2.16.840.1.101.3.4.1.2"
    private const val OID_AES192_CBC = "2.16.840.1.101.3.4.1.22"
    private const val OID_AES256_CBC = "2.16.840.1.101.3.4.1.42"
    private const val OID_3DES_CBC = "1.2.840.113549.3.7"

    private const val OID_PBE_SHA1_3DES = "1.2.840.113549.1.12.1.3"
    private const val OID_PBE_SHA1_RC2_40 = "1.2.840.113549.1.12.1.6"

    private const val OID_SHA1 = "1.3.14.3.2.26"
    private const val OID_SHA256 = "2.16.840.1.101.3.4.2.1"
    private const val OID_SHA512 = "2.16.840.1.101.3.4.2.3"

    private const val OID_RSA_ENCRYPTION = "1.2.840.113549.1.1.1"
    private const val OID_EC_PUBLIC_KEY = "1.2.840.10045.2.1"

    private data class KeyEntry(
        val pkcs8: ByteArray,
        val friendlyName: String?,
        val localKeyId: ByteArray?
    )

    private data class CertEntry(
        val certDer: ByteArray,
        val friendlyName: String?,
        val localKeyId: ByteArray?
    )

    fun readKey(
        p12Bytes: ByteArray,
        storePassword: String,
        alias: String,
        keyPassword: String
    ): SigningKeyMaterial {
        val root = Asn1Parser.parseOne(p12Bytes)
        val topSeq = root.children()
        if (topSeq.size < 2) {
            throw IllegalArgumentException("Invalid PKCS#12 keystore structure")
        }

        val authSafe = topSeq[1].children()
        if (authSafe.size < 2 || decodeOid(authSafe[0].content) != OID_PKCS7_DATA) {
            throw IllegalArgumentException("Unsupported PKCS#12 authSafe type")
        }
        val authSafeBytes = readOctetStringContent(authSafe[1].children().first())

        if (topSeq.size >= 3) {
            verifyMacIfPresent(topSeq[2], authSafeBytes, storePassword)
        }

        val keys = mutableListOf<KeyEntry>()
        val certs = mutableListOf<CertEntry>()

        val contentInfos = Asn1Parser.parseOne(authSafeBytes).children()
        for (ci in contentInfos) {
            val fields = ci.children()
            if (fields.size < 2) continue
            val oid = decodeOid(fields[0].content)
            val explicitPayload = fields[1].children().firstOrNull() ?: continue
            val safeBagBytes = when (oid) {
                OID_PKCS7_DATA -> readOctetStringContent(explicitPayload)
                OID_PKCS7_ENCRYPTED_DATA -> decryptEncryptedData(explicitPayload, storePassword)
                else -> continue
            }
            parseSafeContents(safeBagBytes, storePassword, keyPassword, keys, certs)
        }

        if (keys.isEmpty()) {
            throw IllegalArgumentException("No private key found in PKCS#12 keystore")
        }

        val targetAlias = alias.trim().lowercase()
        val chosenKey = keys.firstOrNull { it.friendlyName?.lowercase() == targetAlias }
            ?: if (targetAlias.isEmpty() || keys.size == 1) {
                keys.first()
            } else {
                throw IllegalArgumentException("Key alias '$alias' not found in PKCS#12 keystore")
            }

        val matchedCerts = mutableListOf<ByteArray>()
        if (chosenKey.localKeyId != null) {
            certs.filter { it.localKeyId != null && it.localKeyId.contentEquals(chosenKey.localKeyId) }
                .forEach { matchedCerts += it.certDer }
        }
        if (matchedCerts.isEmpty() && chosenKey.friendlyName != null) {
            certs.filter { it.friendlyName?.equals(chosenKey.friendlyName, ignoreCase = true) == true }
                .forEach { matchedCerts += it.certDer }
        }
        if (matchedCerts.isEmpty() && certs.isNotEmpty()) {
            matchedCerts += certs.first().certDer
        }
        if (matchedCerts.isEmpty()) {
            throw IllegalArgumentException("No certificate found in PKCS#12 keystore for alias '$alias'")
        }

        val leafSpki = extractSubjectPublicKeyInfo(matchedCerts.first())
        val algorithm = detectAlgorithm(leafSpki)

        return SigningKeyMaterial(
            algorithm = algorithm,
            privateKeyPkcs8 = chosenKey.pkcs8,
            publicKeySpki = leafSpki,
            certificateChainX509 = matchedCerts
        )
    }

    private fun verifyMacIfPresent(macData: Asn1Node, authSafeBytes: ByteArray, password: String) {
        val fields = macData.children()
        if (fields.size < 2) return
        val digestInfo = fields[0].children()
        if (digestInfo.size < 2) return
        val digestAlgOid = decodeOid(digestInfo[0].children().first().content)
        val expectedMac = digestInfo[1].content
        val salt = fields[1].content
        val iterations = if (fields.size >= 3) decodeInt(fields[2].content) else 1

        val (hashLen, blockLen, hashFn, hmacFn) = when (digestAlgOid) {
            OID_SHA1 -> Quad(20, 64, Pkcs12Crypto::sha1, Pkcs12Crypto::hmacSha1)
            OID_SHA256 -> Quad(32, 64, Sha256Digest::hash, Pkcs12Crypto::hmacSha256)
            OID_SHA512 -> Quad(64, 128, Pkcs12Crypto::sha512, Pkcs12Crypto::hmacSha512)
            else -> return
        }

        val macKey = Pkcs12Crypto.pkcs12Kdf(
            password = password,
            salt = salt,
            iterations = iterations,
            idByte = 3,
            outLen = hashLen,
            hashLen = hashLen,
            blockLen = blockLen,
            hashFn = hashFn
        )
        val computed = hmacFn(macKey, authSafeBytes)
        if (!computed.contentEquals(expectedMac)) {
            throw IllegalArgumentException("Invalid keystore password")
        }
    }

    private fun decryptEncryptedData(node: Asn1Node, password: String): ByteArray {
        val seq = node.children()
        val encContentInfo = seq[1].children()
        val algId = encContentInfo[1]
        val ciphertext = readOctetStringContent(encContentInfo[2])
        return decryptWithAlgId(algId, ciphertext, password)
    }

    private fun parseSafeContents(
        safeContentsBytes: ByteArray,
        storePassword: String,
        keyPassword: String,
        keys: MutableList<KeyEntry>,
        certs: MutableList<CertEntry>
    ) {
        val bags = Asn1Parser.parseOne(safeContentsBytes).children()
        for (bag in bags) {
            val fields = bag.children()
            if (fields.size < 2) continue
            val bagId = decodeOid(fields[0].content)
            val bagValue = fields[1].children().firstOrNull() ?: continue

            var friendlyName: String? = null
            var localKeyId: ByteArray? = null
            if (fields.size >= 3) {
                for (attr in fields[2].children()) {
                    val attrParts = attr.children()
                    if (attrParts.size < 2) continue
                    val attrOid = decodeOid(attrParts[0].content)
                    val valNode = attrParts[1].children().firstOrNull() ?: continue
                    when (attrOid) {
                        OID_FRIENDLY_NAME -> friendlyName = decodeBmpString(valNode.content)
                        OID_LOCAL_KEY_ID -> localKeyId = valNode.content
                    }
                }
            }

            when (bagId) {
                OID_KEY_BAG -> {
                    keys += KeyEntry(bagValue.raw, friendlyName, localKeyId)
                }
                OID_SHROUDED_KEY_BAG -> {
                    val shrouded = bagValue.children()
                    if (shrouded.size >= 2) {
                        val algId = shrouded[0]
                        val encrypted = shrouded[1].content
                        val pkcs8 = decryptShroudedKey(algId, encrypted, keyPassword, storePassword)
                        keys += KeyEntry(pkcs8, friendlyName, localKeyId)
                    }
                }
                OID_CERT_BAG -> {
                    val certBag = bagValue.children()
                    if (certBag.size >= 2 && decodeOid(certBag[0].content) == OID_X509_CERT) {
                        val certDer = readOctetStringContent(certBag[1].children().first())
                        certs += CertEntry(certDer, friendlyName, localKeyId)
                    }
                }
            }
        }
    }

    private fun decryptShroudedKey(
        algId: Asn1Node,
        encrypted: ByteArray,
        keyPassword: String,
        storePassword: String
    ): ByteArray {
        val primary = keyPassword.ifEmpty { storePassword }
        return try {
            decryptWithAlgId(algId, encrypted, primary)
        } catch (firstErr: Throwable) {
            if (storePassword != primary) {
                decryptWithAlgId(algId, encrypted, storePassword)
            } else {
                throw firstErr
            }
        }
    }

    private fun decryptWithAlgId(algId: Asn1Node, ciphertext: ByteArray, password: String): ByteArray {
        val parts = algId.children()
        val oid = decodeOid(parts[0].content)
        val params = parts.getOrNull(1)
            ?: throw IllegalArgumentException("Missing encryption parameters for $oid")

        return when (oid) {
            OID_PBES2 -> decryptPbes2(params, ciphertext, password)
            OID_PBE_SHA1_3DES -> {
                val p = params.children()
                val salt = p[0].content
                val iter = decodeInt(p[1].content)
                val key = Pkcs12Crypto.pkcs12Kdf(password, salt, iter, 1, 24, 20, 64, Pkcs12Crypto::sha1)
                val iv = Pkcs12Crypto.pkcs12Kdf(password, salt, iter, 2, 8, 20, 64, Pkcs12Crypto::sha1)
                Pkcs12Crypto.tripleDesCbcDecrypt(ciphertext, key, iv)
            }
            OID_PBE_SHA1_RC2_40 -> {
                val p = params.children()
                val salt = p[0].content
                val iter = decodeInt(p[1].content)
                val key = Pkcs12Crypto.pkcs12Kdf(password, salt, iter, 1, 5, 20, 64, Pkcs12Crypto::sha1)
                val iv = Pkcs12Crypto.pkcs12Kdf(password, salt, iter, 2, 8, 20, 64, Pkcs12Crypto::sha1)
                Pkcs12Crypto.rc2CbcDecrypt(ciphertext, key, iv, effectiveBits = 40)
            }
            else -> throw IllegalArgumentException("Unsupported PKCS#12 cipher OID: $oid")
        }
    }

    private fun decryptPbes2(params: Asn1Node, ciphertext: ByteArray, password: String): ByteArray {
        val seq = params.children()
        val kdfSeq = seq[0].children()
        val encSeq = seq[1].children()

        val kdfOid = decodeOid(kdfSeq[0].content)
        if (kdfOid != OID_PBKDF2) {
            throw IllegalArgumentException("Unsupported PBES2 KDF OID: $kdfOid")
        }

        val encOid = decodeOid(encSeq[0].content)
        val iv = encSeq[1].content
        val defaultKeyLen = when (encOid) {
            OID_AES128_CBC -> 16
            OID_AES192_CBC -> 24
            OID_AES256_CBC -> 32
            OID_3DES_CBC -> 24
            else -> throw IllegalArgumentException("Unsupported PBES2 encryption OID: $encOid")
        }

        val pbkdf2Params = kdfSeq[1].children()
        val salt = pbkdf2Params[0].content
        val iterations = decodeInt(pbkdf2Params[1].content)
        var keyLen = defaultKeyLen
        var prfOid = OID_HMAC_SHA1

        for (i in 2 until pbkdf2Params.size) {
            val child = pbkdf2Params[i]
            when (child.tag) {
                0x02 -> keyLen = decodeInt(child.content)
                0x30 -> prfOid = decodeOid(child.children().first().content)
            }
        }

        val prf: (ByteArray, ByteArray) -> ByteArray = when (prfOid) {
            OID_HMAC_SHA1 -> Pkcs12Crypto::hmacSha1
            OID_HMAC_SHA256 -> Pkcs12Crypto::hmacSha256
            OID_HMAC_SHA512 -> Pkcs12Crypto::hmacSha512
            else -> throw IllegalArgumentException("Unsupported PBKDF2 PRF OID: $prfOid")
        }

        val key = Pkcs12Crypto.pbkdf2(
            password = password.encodeToByteArray(),
            salt = salt,
            iterations = iterations,
            keyLen = keyLen,
            prf = prf
        )

        return when (encOid) {
            OID_AES128_CBC, OID_AES192_CBC, OID_AES256_CBC -> Pkcs12Crypto.aesCbcDecrypt(ciphertext, key, iv)
            OID_3DES_CBC -> Pkcs12Crypto.tripleDesCbcDecrypt(ciphertext, key, iv)
            else -> throw IllegalArgumentException("Unsupported PBES2 encryption OID: $encOid")
        }
    }

    private fun extractSubjectPublicKeyInfo(certDer: ByteArray): ByteArray {
        val certSeq = Asn1Parser.parseOne(certDer).children()
        val tbs = certSeq[0].children()
        var idx = 0
        if (tbs[0].tag == 0xA0) idx++
        return tbs[idx + 5].raw
    }

    private fun detectAlgorithm(spkiDer: ByteArray): KeyAlgorithm {
        val spki = Asn1Parser.parseOne(spkiDer).children()
        val algOid = decodeOid(spki[0].children().first().content)
        return when (algOid) {
            OID_RSA_ENCRYPTION -> KeyAlgorithm.RSA
            OID_EC_PUBLIC_KEY -> KeyAlgorithm.EC_P256
            else -> throw IllegalArgumentException("Unsupported signing key algorithm: $algOid")
        }
    }

    private fun readOctetStringContent(node: Asn1Node): ByteArray {
        if (!node.constructed) return node.content
        val w = LittleEndianWriter(node.content.size)
        for (child in node.children()) {
            w.writeBytes(readOctetStringContent(child))
        }
        return w.toByteArray()
    }

    private fun decodeBmpString(bytes: ByteArray): String {
        val chars = CharArray(bytes.size / 2)
        for (i in chars.indices) {
            val hi = bytes[i * 2].toInt() and 0xFF
            val lo = bytes[i * 2 + 1].toInt() and 0xFF
            chars[i] = ((hi shl 8) or lo).toChar()
        }
        return chars.concatToString().trimEnd('\u0000')
    }

    private fun decodeInt(bytes: ByteArray): Int {
        var result = 0
        for (b in bytes) {
            result = (result shl 8) or (b.toInt() and 0xFF)
        }
        return result
    }

    private fun decodeOid(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val first = bytes[0].toInt() and 0xFF
        val sb = StringBuilder()
        sb.append(first / 40).append('.').append(first % 40)
        var value = 0L
        for (i in 1 until bytes.size) {
            val b = bytes[i].toInt() and 0xFF
            value = (value shl 7) or (b and 0x7F).toLong()
            if ((b and 0x80) == 0) {
                sb.append('.').append(value)
                value = 0L
            }
        }
        return sb.toString()
    }

    private data class Quad(
        val hashLen: Int,
        val blockLen: Int,
        val hashFn: (ByteArray) -> ByteArray,
        val hmacFn: (ByteArray, ByteArray) -> ByteArray
    )
}

internal class Asn1Node(
    val tag: Int,
    val constructed: Boolean,
    val content: ByteArray,
    val raw: ByteArray
) {
    fun children(): List<Asn1Node> = Asn1Parser.parseAll(content)
}

internal object Asn1Parser {
    fun parseOne(data: ByteArray, offset: Int = 0): Asn1Node = parseAt(data, offset).first

    fun parseAll(data: ByteArray): List<Asn1Node> {
        val list = mutableListOf<Asn1Node>()
        var pos = 0
        while (pos < data.size) {
            if (data[pos] == 0.toByte() && pos + 1 < data.size && data[pos + 1] == 0.toByte()) {
                break
            }
            val (node, nextPos) = parseAt(data, pos)
            list += node
            pos = nextPos
        }
        return list
    }

    private fun parseAt(data: ByteArray, start: Int): Pair<Asn1Node, Int> {
        var pos = start
        val tag = data[pos++].toInt() and 0xFF
        val constructed = (tag and 0x20) != 0
        val lenByte = data[pos++].toInt() and 0xFF

        if (lenByte == 0x80) {
            val contentStart = pos
            while (pos + 1 < data.size) {
                if (data[pos] == 0.toByte() && data[pos + 1] == 0.toByte()) {
                    val content = data.copyOfRange(contentStart, pos)
                    val end = pos + 2
                    return Asn1Node(tag, constructed, content, data.copyOfRange(start, end)) to end
                }
                val (_, next) = parseAt(data, pos)
                pos = next
            }
            throw IllegalArgumentException("Unterminated indefinite-length ASN.1 element")
        }

        val length = if ((lenByte and 0x80) == 0) {
            lenByte
        } else {
            val count = lenByte and 0x7F
            var len = 0
            repeat(count) {
                len = (len shl 8) or (data[pos++].toInt() and 0xFF)
            }
            len
        }

        val contentEnd = pos + length
        val content = data.copyOfRange(pos, contentEnd)
        val raw = data.copyOfRange(start, contentEnd)
        return Asn1Node(tag, constructed, content, raw) to contentEnd
    }
}
