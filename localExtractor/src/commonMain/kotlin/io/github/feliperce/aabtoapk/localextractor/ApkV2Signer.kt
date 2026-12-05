package io.github.feliperce.aabtoapk.localextractor

object ApkV2Signer {
    private const val CHUNK_SIZE = 1024 * 1024
    private const val APK_SIG_SCHEME_V2_BLOCK_ID = 0x7109871A
    private const val SIG_RSA_PKCS1_V1_5_SHA256 = 0x0103
    private const val SIG_ECDSA_SHA256 = 0x0201
    private val APK_SIG_BLOCK_MAGIC = "APK Sig Block 42".encodeToByteArray()

    suspend fun signApk(
        apkBytes: ByteArray,
        keyMaterial: SigningKeyMaterial,
        apkLength: Int = apkBytes.size
    ): ByteArray {
        val eocdOffset = ZipReader.findEocd(apkBytes, apkLength)
        val eocdReader = LittleEndianReader(apkBytes, eocdOffset + 16)
        val cdOffset = eocdReader.readU32Long().toInt()
        val cdSize = eocdOffset - cdOffset
        val eocdBytes = apkBytes.copyOfRange(eocdOffset, apkLength)

        val contentDigest = computeContentDigest(apkBytes, cdOffset, cdSize, eocdBytes)
        val sigAlgoId = when (keyMaterial.algorithm) {
            KeyAlgorithm.RSA -> SIG_RSA_PKCS1_V1_5_SHA256
            KeyAlgorithm.EC_P256 -> SIG_ECDSA_SHA256
        }

        val signedData = buildSignedData(sigAlgoId, contentDigest, keyMaterial.certificateChainX509)
        val signature = when (keyMaterial.algorithm) {
            KeyAlgorithm.RSA -> platformSignRsaSha256(keyMaterial.privateKeyPkcs8, signedData)
            KeyAlgorithm.EC_P256 -> platformSignEcdsaSha256(keyMaterial.privateKeyPkcs8, signedData)
        }

        val v2Value = buildSchemeV2Block(signedData, sigAlgoId, signature, keyMaterial.publicKeySpki)
        val signingBlock = wrapApkSigningBlock(v2Value)

        val newCdOffset = cdOffset + signingBlock.size
        val patchedEocd = eocdBytes.copyOf()
        patchedEocd[16] = (newCdOffset and 0xFF).toByte()
        patchedEocd[17] = ((newCdOffset ushr 8) and 0xFF).toByte()
        patchedEocd[18] = ((newCdOffset ushr 16) and 0xFF).toByte()
        patchedEocd[19] = ((newCdOffset ushr 24) and 0xFF).toByte()

        val result = ByteArray(apkLength + signingBlock.size)
        apkBytes.copyInto(result, 0, 0, cdOffset)
        signingBlock.copyInto(result, cdOffset)
        apkBytes.copyInto(result, cdOffset + signingBlock.size, cdOffset, eocdOffset)
        patchedEocd.copyInto(result, eocdOffset + signingBlock.size)
        return result
    }

    private fun computeContentDigest(
        apkBytes: ByteArray,
        cdOffset: Int,
        cdSize: Int,
        eocdBytes: ByteArray
    ): ByteArray {
        val chunkDigests = mutableListOf<ByteArray>()

        fun digestSection(data: ByteArray, start: Int, length: Int) {
            var pos = start
            val end = start + length
            while (pos < end) {
                val len = minOf(CHUNK_SIZE, end - pos)
                val sha = Sha256Digest()
                sha.update(0xA5.toByte())
                sha.update(intToLeBytes(len))
                sha.update(data, pos, len)
                chunkDigests += sha.digest()
                pos += len
            }
        }

        digestSection(apkBytes, 0, cdOffset)
        digestSection(apkBytes, cdOffset, cdSize)
        digestSection(eocdBytes, 0, eocdBytes.size)

        val topSha = Sha256Digest()
        topSha.update(0x5A.toByte())
        topSha.update(intToLeBytes(chunkDigests.size))
        for (d in chunkDigests) {
            topSha.update(d)
        }
        return topSha.digest()
    }

    private fun buildSignedData(
        sigAlgoId: Int,
        digest: ByteArray,
        certificates: List<ByteArray>
    ): ByteArray {
        val digestEntry = LittleEndianWriter(4 + 4 + digest.size)
        digestEntry.writeU32(sigAlgoId)
        writeLengthPrefixed(digestEntry, digest)
        val digestsList = LittleEndianWriter()
        writeLengthPrefixed(digestsList, digestEntry.toByteArray())

        val certsList = LittleEndianWriter()
        for (cert in certificates) {
            writeLengthPrefixed(certsList, cert)
        }

        val signedData = LittleEndianWriter()
        writeLengthPrefixed(signedData, digestsList.toByteArray())
        writeLengthPrefixed(signedData, certsList.toByteArray())
        signedData.writeU32(0)
        return signedData.toByteArray()
    }

    private fun buildSchemeV2Block(
        signedData: ByteArray,
        sigAlgoId: Int,
        signature: ByteArray,
        publicKeySpki: ByteArray
    ): ByteArray {
        val sigEntry = LittleEndianWriter(4 + 4 + signature.size)
        sigEntry.writeU32(sigAlgoId)
        writeLengthPrefixed(sigEntry, signature)
        val sigsList = LittleEndianWriter()
        writeLengthPrefixed(sigsList, sigEntry.toByteArray())

        val signer = LittleEndianWriter()
        writeLengthPrefixed(signer, signedData)
        writeLengthPrefixed(signer, sigsList.toByteArray())
        writeLengthPrefixed(signer, publicKeySpki)

        val signersList = LittleEndianWriter()
        writeLengthPrefixed(signersList, signer.toByteArray())

        val blockValue = LittleEndianWriter()
        writeLengthPrefixed(blockValue, signersList.toByteArray())
        return blockValue.toByteArray()
    }

    private fun wrapApkSigningBlock(v2Value: ByteArray): ByteArray {
        val pairLen = 4L + v2Value.size.toLong()
        val sizeOfBlock = (8L + pairLen) + 8L + 16L
        val out = LittleEndianWriter((sizeOfBlock + 8L).toInt())
        out.writeU64(sizeOfBlock)
        out.writeU64(pairLen)
        out.writeU32(APK_SIG_SCHEME_V2_BLOCK_ID)
        out.writeBytes(v2Value)
        out.writeU64(sizeOfBlock)
        out.writeBytes(APK_SIG_BLOCK_MAGIC)
        return out.toByteArray()
    }

    private fun writeLengthPrefixed(w: LittleEndianWriter, bytes: ByteArray) {
        w.writeU32(bytes.size)
        w.writeBytes(bytes)
    }

    private fun intToLeBytes(v: Int): ByteArray = byteArrayOf(
        (v and 0xFF).toByte(),
        ((v ushr 8) and 0xFF).toByte(),
        ((v ushr 16) and 0xFF).toByte(),
        ((v ushr 24) and 0xFF).toByte()
    )
}
