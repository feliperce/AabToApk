package io.github.feliperce.aabtoapk.localextractor

internal object Pkcs12Crypto {

    fun hmacSha1(key: ByteArray, data: ByteArray): ByteArray = hmac(key, data, 64, ::sha1)

    fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray = hmac(key, data, 64, Sha256Digest::hash)

    fun hmacSha512(key: ByteArray, data: ByteArray): ByteArray = hmac(key, data, 128, ::sha512)

    fun sha1(data: ByteArray): ByteArray = Sha1Digest().apply { update(data) }.digest()

    fun sha512(data: ByteArray): ByteArray = Sha512Digest().apply { update(data) }.digest()

    private fun hmac(
        key: ByteArray,
        data: ByteArray,
        blockSize: Int,
        hashFn: (ByteArray) -> ByteArray
    ): ByteArray {
        val k = if (key.size > blockSize) hashFn(key) else key
        val ipad = ByteArray(blockSize)
        val opad = ByteArray(blockSize)
        for (i in 0 until blockSize) {
            val kb = if (i < k.size) k[i].toInt() and 0xFF else 0
            ipad[i] = (kb xor 0x36).toByte()
            opad[i] = (kb xor 0x5C).toByte()
        }
        val inner = ByteArray(blockSize + data.size)
        ipad.copyInto(inner, 0)
        data.copyInto(inner, blockSize)
        val innerHash = hashFn(inner)

        val outer = ByteArray(blockSize + innerHash.size)
        opad.copyInto(outer, 0)
        innerHash.copyInto(outer, blockSize)
        return hashFn(outer)
    }

    fun pbkdf2(
        password: ByteArray,
        salt: ByteArray,
        iterations: Int,
        keyLen: Int,
        prf: (ByteArray, ByteArray) -> ByteArray
    ): ByteArray {
        val out = ByteArray(keyLen)
        var offset = 0
        var blockIndex = 1
        while (offset < keyLen) {
            val saltBlock = ByteArray(salt.size + 4)
            salt.copyInto(saltBlock, 0)
            saltBlock[salt.size] = ((blockIndex ushr 24) and 0xFF).toByte()
            saltBlock[salt.size + 1] = ((blockIndex ushr 16) and 0xFF).toByte()
            saltBlock[salt.size + 2] = ((blockIndex ushr 8) and 0xFF).toByte()
            saltBlock[salt.size + 3] = (blockIndex and 0xFF).toByte()

            var u = prf(password, saltBlock)
            val t = u.copyOf()
            for (i in 1 until iterations) {
                u = prf(password, u)
                for (j in t.indices) {
                    t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
                }
            }
            val take = minOf(t.size, keyLen - offset)
            t.copyInto(out, offset, 0, take)
            offset += take
            blockIndex++
        }
        return out
    }

    fun pkcs12Kdf(
        password: String,
        salt: ByteArray,
        iterations: Int,
        idByte: Int,
        outLen: Int,
        hashLen: Int,
        blockLen: Int,
        hashFn: (ByteArray) -> ByteArray
    ): ByteArray {
        val pwBytes = if (password.isEmpty()) {
            ByteArray(2)
        } else {
            ByteArray((password.length + 1) * 2).apply {
                for (i in password.indices) {
                    val c = password[i].code
                    this[i * 2] = ((c ushr 8) and 0xFF).toByte()
                    this[i * 2 + 1] = (c and 0xFF).toByte()
                }
            }
        }

        val d = ByteArray(blockLen) { idByte.toByte() }
        val sLen = if (salt.isEmpty()) 0 else blockLen * ((salt.size + blockLen - 1) / blockLen)
        val pLen = blockLen * ((pwBytes.size + blockLen - 1) / blockLen)
        val iBuf = ByteArray(sLen + pLen)
        for (i in 0 until sLen) iBuf[i] = salt[i % salt.size]
        for (i in 0 until pLen) iBuf[sLen + i] = pwBytes[i % pwBytes.size]

        val out = ByteArray(outLen)
        var outPos = 0
        val b = ByteArray(blockLen)

        while (outPos < outLen) {
            val combined = ByteArray(d.size + iBuf.size)
            d.copyInto(combined, 0)
            iBuf.copyInto(combined, d.size)
            var a = hashFn(combined)
            for (iter in 1 until iterations) {
                a = hashFn(a)
            }
            val take = minOf(hashLen, outLen - outPos)
            a.copyInto(out, outPos, 0, take)
            outPos += take

            if (outPos < outLen) {
                for (j in 0 until blockLen) {
                    b[j] = a[j % a.size]
                }
                var j = 0
                while (j < iBuf.size) {
                    var carry = 1
                    for (k in blockLen - 1 downTo 0) {
                        val sum = (iBuf[j + k].toInt() and 0xFF) + (b[k].toInt() and 0xFF) + carry
                        iBuf[j + k] = (sum and 0xFF).toByte()
                        carry = sum ushr 8
                    }
                    j += blockLen
                }
            }
        }
        return out
    }

    fun aesCbcDecrypt(ciphertext: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        require(ciphertext.size >= 16 && ciphertext.size % 16 == 0) { "Invalid AES ciphertext length" }
        val aes = AesCipher(key)
        val out = ByteArray(ciphertext.size)
        val prev = iv.copyOf(16)
        val block = ByteArray(16)
        var off = 0
        while (off < ciphertext.size) {
            ciphertext.copyInto(block, 0, off, off + 16)
            val dec = aes.decryptBlock(block)
            for (i in 0 until 16) {
                out[off + i] = (dec[i].toInt() xor prev[i].toInt()).toByte()
            }
            block.copyInto(prev, 0)
            off += 16
        }
        return unpadPkcs7(out, 16)
    }

    fun tripleDesCbcDecrypt(ciphertext: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        require(ciphertext.size >= 8 && ciphertext.size % 8 == 0) { "Invalid 3DES ciphertext length" }
        val k1 = DesCipher(key.copyOfRange(0, 8))
        val k2 = DesCipher(key.copyOfRange(8, 16))
        val k3 = DesCipher(key.copyOfRange(16, 24))
        val out = ByteArray(ciphertext.size)
        var prev = bytesToLongBe(iv, 0)
        var off = 0
        while (off < ciphertext.size) {
            val c = bytesToLongBe(ciphertext, off)
            val p = k1.decrypt(k2.encrypt(k3.decrypt(c))) xor prev
            longToBytesBe(p, out, off)
            prev = c
            off += 8
        }
        return unpadPkcs7(out, 8)
    }

    fun rc2CbcDecrypt(ciphertext: ByteArray, key: ByteArray, iv: ByteArray, effectiveBits: Int = 40): ByteArray {
        require(ciphertext.size >= 8 && ciphertext.size % 8 == 0) { "Invalid RC2 ciphertext length" }
        val rc2 = Rc2Cipher(key, effectiveBits)
        val out = ByteArray(ciphertext.size)
        val prev = iv.copyOf(8)
        val block = ByteArray(8)
        var off = 0
        while (off < ciphertext.size) {
            ciphertext.copyInto(block, 0, off, off + 8)
            val dec = rc2.decryptBlock(block)
            for (i in 0 until 8) {
                out[off + i] = (dec[i].toInt() xor prev[i].toInt()).toByte()
            }
            block.copyInto(prev, 0)
            off += 8
        }
        return unpadPkcs7(out, 8)
    }

    private fun unpadPkcs7(data: ByteArray, blockSize: Int): ByteArray {
        val pad = data.last().toInt() and 0xFF
        if (pad < 1 || pad > blockSize || pad > data.size) {
            throw IllegalArgumentException("Invalid keystore password or corrupted encrypted bag")
        }
        for (i in data.size - pad until data.size) {
            if ((data[i].toInt() and 0xFF) != pad) {
                throw IllegalArgumentException("Invalid keystore password or corrupted encrypted bag")
            }
        }
        return data.copyOf(data.size - pad)
    }

    private fun bytesToLongBe(b: ByteArray, off: Int): Long {
        var r = 0L
        for (i in 0 until 8) {
            r = (r shl 8) or (b[off + i].toInt() and 0xFF).toLong()
        }
        return r
    }

    private fun longToBytesBe(v: Long, out: ByteArray, off: Int) {
        for (i in 0 until 8) {
            out[off + i] = ((v ushr (56 - i * 8)) and 0xFFL).toByte()
        }
    }
}

internal class Sha512Digest {
    private val state = longArrayOf(
        0x6a09e667f3bcc908L, 0xbb67ae8584caa73bUL.toLong(), 0x3c6ef372fe94f82bL, 0xa54ff53a5f1d36f1UL.toLong(),
        0x510e527fade682d1L, 0x9b05688c2b3e6c1fUL.toLong(), 0x1f83d9abfb41bd6bL, 0x5be0cd19137e2179L
    )
    private val block = ByteArray(128)
    private val w = LongArray(80)
    private var blockOffset = 0
    private var totalBytes = 0L

    fun update(data: ByteArray) {
        var pos = 0
        var rem = data.size
        totalBytes += rem
        while (rem > 0) {
            val take = minOf(rem, 128 - blockOffset)
            data.copyInto(block, blockOffset, pos, pos + take)
            blockOffset += take
            pos += take
            rem -= take
            if (blockOffset == 128) {
                processBlock()
                blockOffset = 0
            }
        }
    }

    fun digest(): ByteArray {
        val bitLen = totalBytes shl 3
        block[blockOffset++] = 0x80.toByte()
        if (blockOffset > 112) {
            block.fill(0, blockOffset, 128)
            processBlock()
            blockOffset = 0
        }
        block.fill(0, blockOffset, 120)
        for (i in 0 until 8) {
            block[120 + i] = ((bitLen ushr (56 - i * 8)) and 0xFFL).toByte()
        }
        processBlock()

        val out = ByteArray(64)
        for (i in 0 until 8) {
            val v = state[i]
            for (j in 0 until 8) {
                out[i * 8 + j] = ((v ushr (56 - j * 8)) and 0xFFL).toByte()
            }
        }
        return out
    }

    private fun processBlock() {
        for (i in 0 until 16) {
            var v = 0L
            for (j in 0 until 8) {
                v = (v shl 8) or (block[i * 8 + j].toInt() and 0xFF).toLong()
            }
            w[i] = v
        }
        for (i in 16 until 80) {
            val s0 = rotr(w[i - 15], 1) xor rotr(w[i - 15], 8) xor (w[i - 15] ushr 7)
            val s1 = rotr(w[i - 2], 19) xor rotr(w[i - 2], 61) xor (w[i - 2] ushr 6)
            w[i] = w[i - 16] + s0 + w[i - 7] + s1
        }
        var a = state[0]
        var b = state[1]
        var c = state[2]
        var d = state[3]
        var e = state[4]
        var f = state[5]
        var g = state[6]
        var h = state[7]
        for (i in 0 until 80) {
            val s1 = rotr(e, 14) xor rotr(e, 18) xor rotr(e, 41)
            val ch = (e and f) xor (e.inv() and g)
            val t1 = h + s1 + ch + K[i] + w[i]
            val s0 = rotr(a, 28) xor rotr(a, 34) xor rotr(a, 39)
            val maj = (a and b) xor (a and c) xor (b and c)
            val t2 = s0 + maj
            h = g
            g = f
            f = e
            e = d + t1
            d = c
            c = b
            b = a
            a = t1 + t2
        }
        state[0] += a
        state[1] += b
        state[2] += c
        state[3] += d
        state[4] += e
        state[5] += f
        state[6] += g
        state[7] += h
    }

    private fun rotr(x: Long, n: Int): Long = (x ushr n) or (x shl (64 - n))

    companion object {
        private val K = longArrayOf(
            0x428a2f98d728ae22L, 0x7137449123ef65cdL, 0xb5c0fbcfec4d3b2fUL.toLong(), 0xe9b5dba58189dbbcUL.toLong(),
            0x3956c25bf348b538L, 0x59f111f1b605d019L, 0x923f82a4af194f9bUL.toLong(), 0xab1c5ed5da6d8118UL.toLong(),
            0xd807aa98a3030242UL.toLong(), 0x12835b0145706fbeL, 0x243185be4ee4b28cL, 0x550c7dc3d5ffb4e2L,
            0x72be5d74f27b896fL, 0x80deb1fe3b1696b1UL.toLong(), 0x9bdc06a725c71235UL.toLong(), 0xc19bf174cf692694UL.toLong(),
            0xe49b69c19ef14ad2UL.toLong(), 0xefbe4786384f25e3UL.toLong(), 0x0fc19dc68b8cd5b5L, 0x240ca1cc77ac9c65L,
            0x2de92c6f592b0275L, 0x4a7484aa6ea6e483L, 0x5cb0a9dcbd41fbd4L, 0x76f988da831153b5L,
            0x983e5152ee66dfabUL.toLong(), 0xa831c66d2db43210UL.toLong(), 0xb00327c898fb213fUL.toLong(), 0xbf597fc7beef0ee4UL.toLong(),
            0xc6e00bf33da88fc2UL.toLong(), 0xd5a79147930aa725UL.toLong(), 0x06ca6351e003826fL, 0x142929670a0e6e70L,
            0x27b70a8546d22ffcL, 0x2e1b21385c26c926L, 0x4d2c6dfc5ac42aedL, 0x53380d139d95b3dfL,
            0x650a73548baf63deL, 0x766a0abb3c77b2a8L, 0x81c2c92e47edaee6UL.toLong(), 0x92722c851482353bUL.toLong(),
            0xa2bfe8a14cf10364UL.toLong(), 0xa81a664bbc423001UL.toLong(), 0xc24b8b70d0f89791UL.toLong(), 0xc76c51a30654be30UL.toLong(),
            0xd192e819d6ef5218UL.toLong(), 0xd69906245565a910UL.toLong(), 0xf40e35855771202aUL.toLong(), 0x106aa07032bbd1b8L,
            0x19a4c116b8d2d0c8L, 0x1e376c085141ab53L, 0x2748774cdf8eeb99L, 0x34b0bcb5e19b48a8L,
            0x391c0cb3c5c95a63L, 0x4ed8aa4ae3418acbL, 0x5b9cca4f7763e373L, 0x682e6ff3d6b2b8a3L,
            0x748f82ee5defb2fcL, 0x78a5636f43172f60L, 0x84c87814a1f0ab72UL.toLong(), 0x8cc702081a6439ecUL.toLong(),
            0x90befffa23631e28UL.toLong(), 0xa4506cebde82bde9UL.toLong(), 0xbef9a3f7b2c67915UL.toLong(), 0xc67178f2e372532bUL.toLong(),
            0xca273eceea26619cUL.toLong(), 0xd186b8c721c0c207UL.toLong(), 0xeada7dd6cde0eb1eUL.toLong(), 0xf57d4f7fee6ed178UL.toLong(),
            0x06f067aa72176fbaL, 0x0a637dc5a2c898a6L, 0x113f9804bef90daeL, 0x1b710b35131c471bL,
            0x28db77f523047d84L, 0x32caab7b40c72493L, 0x3c9ebe0a15c9bebcL, 0x431d67c49c100d4cL,
            0x4cc5d4becb3e42b6L, 0x597f299cfc657e2aL, 0x5fcb6fab3ad6faecL, 0x6c44198c4a475817L
        )
    }
}

private class AesCipher(key: ByteArray) {
    private val nk = key.size / 4
    private val nr = nk + 6
    private val roundKeys = IntArray((nr + 1) * 4)

    init {
        require(nk == 4 || nk == 6 || nk == 8) { "Unsupported AES key length: ${key.size}" }
        for (i in 0 until nk) {
            roundKeys[i] = ((key[i * 4].toInt() and 0xFF) shl 24) or
                ((key[i * 4 + 1].toInt() and 0xFF) shl 16) or
                ((key[i * 4 + 2].toInt() and 0xFF) shl 8) or
                (key[i * 4 + 3].toInt() and 0xFF)
        }
        var rcon = 1
        for (i in nk until roundKeys.size) {
            var temp = roundKeys[i - 1]
            if (i % nk == 0) {
                temp = subWord((temp shl 8) or (temp ushr 24)) xor (rcon shl 24)
                rcon = xtime(rcon)
            } else if (nk > 6 && i % nk == 4) {
                temp = subWord(temp)
            }
            roundKeys[i] = roundKeys[i - nk] xor temp
        }
    }

    fun decryptBlock(input: ByteArray): ByteArray {
        val s = IntArray(16) { input[it].toInt() and 0xFF }
        addRoundKey(s, nr)
        for (round in nr - 1 downTo 1) {
            invShiftRows(s)
            invSubBytes(s)
            addRoundKey(s, round)
            invMixColumns(s)
        }
        invShiftRows(s)
        invSubBytes(s)
        addRoundKey(s, 0)
        return ByteArray(16) { s[it].toByte() }
    }

    private fun addRoundKey(s: IntArray, round: Int) {
        val base = round * 4
        for (c in 0 until 4) {
            val w = roundKeys[base + c]
            s[c * 4] = s[c * 4] xor ((w ushr 24) and 0xFF)
            s[c * 4 + 1] = s[c * 4 + 1] xor ((w ushr 16) and 0xFF)
            s[c * 4 + 2] = s[c * 4 + 2] xor ((w ushr 8) and 0xFF)
            s[c * 4 + 3] = s[c * 4 + 3] xor (w and 0xFF)
        }
    }

    private fun invSubBytes(s: IntArray) {
        for (i in 0 until 16) s[i] = INV_SBOX[s[i]]
    }

    private fun invShiftRows(s: IntArray) {
        var t = s[13]
        s[13] = s[9]; s[9] = s[5]; s[5] = s[1]; s[1] = t
        t = s[2]; s[2] = s[10]; s[10] = t
        t = s[6]; s[6] = s[14]; s[14] = t
        t = s[3]; s[3] = s[7]; s[7] = s[11]; s[11] = s[15]; s[15] = t
    }

    private fun invMixColumns(s: IntArray) {
        for (c in 0 until 4) {
            val i = c * 4
            val a0 = s[i]; val a1 = s[i + 1]; val a2 = s[i + 2]; val a3 = s[i + 3]
            s[i] = mul(a0, 14) xor mul(a1, 11) xor mul(a2, 13) xor mul(a3, 9)
            s[i + 1] = mul(a0, 9) xor mul(a1, 14) xor mul(a2, 11) xor mul(a3, 13)
            s[i + 2] = mul(a0, 13) xor mul(a1, 9) xor mul(a2, 14) xor mul(a3, 11)
            s[i + 3] = mul(a0, 11) xor mul(a1, 13) xor mul(a2, 9) xor mul(a3, 14)
        }
    }

    private fun subWord(w: Int): Int =
        (SBOX[(w ushr 24) and 0xFF] shl 24) or
            (SBOX[(w ushr 16) and 0xFF] shl 16) or
            (SBOX[(w ushr 8) and 0xFF] shl 8) or
            SBOX[w and 0xFF]

    private fun xtime(b: Int): Int = if ((b and 0x80) != 0) ((b shl 1) xor 0x1B) and 0xFF else (b shl 1) and 0xFF

    private fun mul(a: Int, b: Int): Int {
        var res = 0
        var aa = a
        var bb = b
        repeat(8) {
            if ((bb and 1) != 0) res = res xor aa
            aa = xtime(aa)
            bb = bb ushr 1
        }
        return res
    }

    companion object {
        private val SBOX = intArrayOf(
            0x63, 0x7c, 0x77, 0x7b, 0xf2, 0x6b, 0x6f, 0xc5, 0x30, 0x01, 0x67, 0x2b, 0xfe, 0xd7, 0xab, 0x76,
            0xca, 0x82, 0xc9, 0x7d, 0xfa, 0x59, 0x47, 0xf0, 0xad, 0xd4, 0xa2, 0xaf, 0x9c, 0xa4, 0x72, 0xc0,
            0xb7, 0xfd, 0x93, 0x26, 0x36, 0x3f, 0xf7, 0xcc, 0x34, 0xa5, 0xe5, 0xf1, 0x71, 0xd8, 0x31, 0x15,
            0x04, 0xc7, 0x23, 0xc3, 0x18, 0x96, 0x05, 0x9a, 0x07, 0x12, 0x80, 0xe2, 0xeb, 0x27, 0xb2, 0x75,
            0x09, 0x83, 0x2c, 0x1a, 0x1b, 0x6e, 0x5a, 0xa0, 0x52, 0x3b, 0xd6, 0xb3, 0x29, 0xe3, 0x2f, 0x84,
            0x53, 0xd1, 0x00, 0xed, 0x20, 0xfc, 0xb1, 0x5b, 0x6a, 0xcb, 0xbe, 0x39, 0x4a, 0x4c, 0x58, 0xcf,
            0xd0, 0xef, 0xaa, 0xfb, 0x43, 0x4d, 0x33, 0x85, 0x45, 0xf9, 0x02, 0x7f, 0x50, 0x3c, 0x9f, 0xa8,
            0x51, 0xa3, 0x40, 0x8f, 0x92, 0x9d, 0x38, 0xf5, 0xbc, 0xb6, 0xda, 0x21, 0x10, 0xff, 0xf3, 0xd2,
            0xcd, 0x0c, 0x13, 0xec, 0x5f, 0x97, 0x44, 0x17, 0xc4, 0xa7, 0x7e, 0x3d, 0x64, 0x5d, 0x19, 0x73,
            0x60, 0x81, 0x4f, 0xdc, 0x22, 0x2a, 0x90, 0x88, 0x46, 0xee, 0xb8, 0x14, 0xde, 0x5e, 0x0b, 0xdb,
            0xe0, 0x32, 0x3a, 0x0a, 0x49, 0x06, 0x24, 0x5c, 0xc2, 0xd3, 0xac, 0x62, 0x91, 0x95, 0xe4, 0x79,
            0xe7, 0xc8, 0x37, 0x6d, 0x8d, 0xd5, 0x4e, 0xa9, 0x6c, 0x56, 0xf4, 0xea, 0x65, 0x7a, 0xae, 0x08,
            0xba, 0x78, 0x25, 0x2e, 0x1c, 0xa6, 0xb4, 0xc6, 0xe8, 0xdd, 0x74, 0x1f, 0x4b, 0xbd, 0x8b, 0x8a,
            0x70, 0x3e, 0xb5, 0x66, 0x48, 0x03, 0xf6, 0x0e, 0x61, 0x35, 0x57, 0xb9, 0x86, 0xc1, 0x1d, 0x9e,
            0xe1, 0xf8, 0x98, 0x11, 0x69, 0xd9, 0x8e, 0x94, 0x9b, 0x1e, 0x87, 0xe9, 0xce, 0x55, 0x28, 0xdf,
            0x8c, 0xa1, 0x89, 0x0d, 0xbf, 0xe6, 0x42, 0x68, 0x41, 0x99, 0x2d, 0x0f, 0xb0, 0x54, 0xbb, 0x16
        )

        private val INV_SBOX = IntArray(256).apply {
            for (i in 0 until 256) this[SBOX[i]] = i
        }
    }
}

private class DesCipher(key: ByteArray) {
    private val subkeys = LongArray(16)

    init {
        var key64 = 0L
        for (i in 0 until 8) {
            key64 = (key64 shl 8) or (key[i].toInt() and 0xFF).toLong()
        }
        val key56 = permute(key64, 64, PC1)
        var c = (key56 ushr 28) and 0xFFFFFFFL
        var d = key56 and 0xFFFFFFFL
        for (round in 0 until 16) {
            val s = SHIFTS[round]
            c = ((c shl s) or (c ushr (28 - s))) and 0xFFFFFFFL
            d = ((d shl s) or (d ushr (28 - s))) and 0xFFFFFFFL
            subkeys[round] = permute((c shl 28) or d, 56, PC2)
        }
    }

    fun encrypt(block: Long): Long = process(block, reverse = false)

    fun decrypt(block: Long): Long = process(block, reverse = true)

    private fun process(block: Long, reverse: Boolean): Long {
        val ip = permute(block, 64, IP)
        var l = (ip ushr 32) and 0xFFFFFFFFL
        var r = ip and 0xFFFFFFFFL
        for (i in 0 until 16) {
            val k = subkeys[if (reverse) 15 - i else i]
            val nextR = l xor feistel(r, k)
            l = r
            r = nextR
        }
        return permute((r shl 32) or l, 64, FP)
    }

    private fun feistel(r: Long, k: Long): Long {
        val expanded = permute(r, 32, E) xor k
        var out = 0L
        for (i in 0 until 8) {
            val six = ((expanded ushr (42 - i * 6)) and 0x3FL).toInt()
            val row = ((six and 0x20) ushr 4) or (six and 0x01)
            val col = (six ushr 1) and 0x0F
            val sVal = SBOX[i][row * 16 + col].toLong()
            out = (out shl 4) or sVal
        }
        return permute(out, 32, P)
    }

    private fun permute(input: Long, inBits: Int, table: IntArray): Long {
        var out = 0L
        for (bit in table) {
            out = (out shl 1) or ((input ushr (inBits - bit)) and 1L)
        }
        return out
    }

    companion object {
        private val IP = intArrayOf(
            58, 50, 42, 34, 26, 18, 10, 2, 60, 52, 44, 36, 28, 20, 12, 4,
            62, 54, 46, 38, 30, 22, 14, 6, 64, 56, 48, 40, 32, 24, 16, 8,
            57, 49, 41, 33, 25, 17, 9, 1, 59, 51, 43, 35, 27, 19, 11, 3,
            61, 53, 45, 37, 29, 21, 13, 5, 63, 55, 47, 39, 31, 23, 15, 7
        )
        private val FP = intArrayOf(
            40, 8, 48, 16, 56, 24, 64, 32, 39, 7, 47, 15, 55, 23, 63, 31,
            38, 6, 46, 14, 54, 22, 62, 30, 37, 5, 45, 13, 53, 21, 61, 29,
            36, 4, 44, 12, 52, 20, 60, 28, 35, 3, 43, 11, 51, 19, 59, 27,
            34, 2, 42, 10, 50, 18, 58, 26, 33, 1, 41, 9, 49, 17, 57, 25
        )
        private val E = intArrayOf(
            32, 1, 2, 3, 4, 5, 4, 5, 6, 7, 8, 9, 8, 9, 10, 11,
            12, 13, 12, 13, 14, 15, 16, 17, 16, 17, 18, 19, 20, 21, 20, 21,
            22, 23, 24, 25, 24, 25, 26, 27, 28, 29, 28, 29, 30, 31, 32, 1
        )
        private val P = intArrayOf(
            16, 7, 20, 21, 29, 12, 28, 17, 1, 15, 23, 26, 5, 18, 31, 10,
            2, 8, 24, 14, 32, 27, 3, 9, 19, 13, 30, 6, 22, 11, 4, 25
        )
        private val PC1 = intArrayOf(
            57, 49, 41, 33, 25, 17, 9, 1, 58, 50, 42, 34, 26, 18, 10, 2,
            59, 51, 43, 35, 27, 19, 11, 3, 60, 52, 44, 36, 63, 55, 47, 39,
            31, 23, 15, 7, 62, 54, 46, 38, 30, 22, 14, 6, 61, 53, 45, 37,
            29, 21, 13, 5, 28, 20, 12, 4
        )
        private val PC2 = intArrayOf(
            14, 17, 11, 24, 1, 5, 3, 28, 15, 6, 21, 10, 23, 19, 12, 4,
            26, 8, 16, 7, 27, 20, 13, 2, 41, 52, 31, 37, 47, 55, 30, 40,
            51, 45, 33, 48, 44, 49, 39, 56, 34, 53, 46, 42, 50, 36, 29, 32
        )
        private val SHIFTS = intArrayOf(1, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 1)
        private val SBOX = arrayOf(
            intArrayOf(
                14, 4, 13, 1, 2, 15, 11, 8, 3, 10, 6, 12, 5, 9, 0, 7,
                0, 15, 7, 4, 14, 2, 13, 1, 10, 6, 12, 11, 9, 5, 3, 8,
                4, 1, 14, 8, 13, 6, 2, 11, 15, 12, 9, 7, 3, 10, 5, 0,
                15, 12, 8, 2, 4, 9, 1, 7, 5, 11, 3, 14, 10, 0, 6, 13
            ),
            intArrayOf(
                15, 1, 8, 14, 6, 11, 3, 4, 9, 7, 2, 13, 12, 0, 5, 10,
                3, 13, 4, 7, 15, 2, 8, 14, 12, 0, 1, 10, 6, 9, 11, 5,
                0, 14, 7, 11, 10, 4, 13, 1, 5, 8, 12, 6, 9, 3, 2, 15,
                13, 8, 10, 1, 3, 15, 4, 2, 11, 6, 7, 12, 0, 5, 14, 9
            ),
            intArrayOf(
                10, 0, 9, 14, 6, 3, 15, 5, 1, 13, 12, 7, 11, 4, 2, 8,
                13, 7, 0, 9, 3, 4, 6, 10, 2, 8, 5, 14, 12, 11, 15, 1,
                13, 6, 4, 9, 8, 15, 3, 0, 11, 1, 2, 12, 5, 10, 14, 7,
                1, 10, 13, 0, 6, 9, 8, 7, 4, 15, 14, 3, 11, 5, 2, 12
            ),
            intArrayOf(
                7, 13, 14, 3, 0, 6, 9, 10, 1, 2, 8, 5, 11, 12, 4, 15,
                13, 8, 11, 5, 6, 15, 0, 3, 4, 7, 2, 12, 1, 10, 14, 9,
                10, 6, 9, 0, 12, 11, 7, 13, 15, 1, 3, 14, 5, 2, 8, 4,
                3, 15, 0, 6, 10, 1, 13, 8, 9, 4, 5, 11, 12, 7, 2, 14
            ),
            intArrayOf(
                2, 12, 4, 1, 7, 10, 11, 6, 8, 5, 3, 15, 13, 0, 14, 9,
                14, 11, 2, 12, 4, 7, 13, 1, 5, 0, 15, 10, 3, 9, 8, 6,
                4, 2, 1, 11, 10, 13, 7, 8, 15, 9, 12, 5, 6, 3, 0, 14,
                11, 8, 12, 7, 1, 14, 2, 13, 6, 15, 0, 9, 10, 4, 5, 3
            ),
            intArrayOf(
                12, 1, 10, 15, 9, 2, 6, 8, 0, 13, 3, 4, 14, 7, 5, 11,
                10, 15, 4, 2, 7, 12, 9, 5, 6, 1, 13, 14, 0, 11, 3, 8,
                9, 14, 15, 5, 2, 8, 12, 3, 7, 0, 4, 10, 1, 13, 11, 6,
                4, 3, 2, 12, 9, 5, 15, 10, 11, 14, 1, 7, 6, 0, 8, 13
            ),
            intArrayOf(
                4, 11, 2, 14, 15, 0, 8, 13, 3, 12, 9, 7, 5, 10, 6, 1,
                13, 0, 11, 7, 4, 9, 1, 10, 14, 3, 5, 12, 2, 15, 8, 6,
                1, 4, 11, 13, 12, 3, 7, 14, 10, 15, 6, 8, 0, 5, 9, 2,
                6, 11, 13, 8, 1, 4, 10, 7, 9, 5, 0, 15, 14, 2, 3, 12
            ),
            intArrayOf(
                13, 2, 8, 4, 6, 15, 11, 1, 10, 9, 3, 14, 5, 0, 12, 7,
                1, 15, 13, 8, 10, 3, 7, 4, 12, 5, 6, 11, 0, 14, 9, 2,
                7, 11, 4, 1, 9, 12, 14, 2, 0, 6, 10, 13, 15, 3, 5, 8,
                2, 1, 14, 7, 4, 10, 8, 13, 15, 12, 9, 0, 3, 5, 6, 11
            )
        )
    }
}

private class Rc2Cipher(key: ByteArray, effectiveBits: Int) {
    private val k = IntArray(64)

    init {
        val l = IntArray(128)
        for (i in key.indices) l[i] = key[i].toInt() and 0xFF
        for (i in key.size until 128) {
            l[i] = PI_TABLE[(l[i - 1] + l[i - key.size]) and 0xFF]
        }
        val t8 = (effectiveBits + 7) / 8
        val tm = 255 shr (8 * t8 - effectiveBits)
        l[128 - t8] = PI_TABLE[l[128 - t8] and tm]
        for (i in 127 - t8 downTo 0) {
            l[i] = PI_TABLE[l[i + 1] xor l[i + t8]]
        }
        for (i in 0 until 64) {
            k[i] = l[2 * i] or (l[2 * i + 1] shl 8)
        }
    }

    fun decryptBlock(input: ByteArray): ByteArray {
        val r = IntArray(4) { i ->
            (input[2 * i].toInt() and 0xFF) or ((input[2 * i + 1].toInt() and 0xFF) shl 8)
        }
        var j = 63

        fun rMix() {
            r[3] = ror16(r[3], 5)
            r[3] = (r[3] - k[j--] - (r[2] and r[1]) - (r[2].inv() and r[0])) and 0xFFFF
            r[2] = ror16(r[2], 3)
            r[2] = (r[2] - k[j--] - (r[1] and r[0]) - (r[1].inv() and r[3])) and 0xFFFF
            r[1] = ror16(r[1], 2)
            r[1] = (r[1] - k[j--] - (r[0] and r[3]) - (r[0].inv() and r[2])) and 0xFFFF
            r[0] = ror16(r[0], 1)
            r[0] = (r[0] - k[j--] - (r[3] and r[2]) - (r[3].inv() and r[1])) and 0xFFFF
        }

        fun rMash() {
            r[3] = (r[3] - k[r[2] and 63]) and 0xFFFF
            r[2] = (r[2] - k[r[1] and 63]) and 0xFFFF
            r[1] = (r[1] - k[r[0] and 63]) and 0xFFFF
            r[0] = (r[0] - k[r[3] and 63]) and 0xFFFF
        }

        repeat(5) { rMix() }
        rMash()
        repeat(6) { rMix() }
        rMash()
        repeat(5) { rMix() }

        val out = ByteArray(8)
        for (i in 0 until 4) {
            out[2 * i] = (r[i] and 0xFF).toByte()
            out[2 * i + 1] = ((r[i] ushr 8) and 0xFF).toByte()
        }
        return out
    }

    private fun ror16(v: Int, n: Int): Int = ((v ushr n) or (v shl (16 - n))) and 0xFFFF

    companion object {
        private val PI_TABLE = intArrayOf(
            0xd9, 0x78, 0xf9, 0xc4, 0x19, 0xdd, 0xb5, 0xed, 0x28, 0xe9, 0xfd, 0x79, 0x4a, 0xa0, 0xd8, 0x9d,
            0xc6, 0x7e, 0x37, 0x83, 0x2b, 0x76, 0x53, 0x8e, 0x62, 0x4c, 0x64, 0x88, 0x44, 0x8b, 0xfb, 0xa2,
            0x17, 0x9a, 0x59, 0xf5, 0x87, 0xb3, 0x4f, 0x13, 0x61, 0x45, 0x6d, 0x8d, 0x09, 0x81, 0x7d, 0x32,
            0xbd, 0x8f, 0x40, 0xeb, 0x86, 0xb7, 0x7b, 0x0b, 0xf0, 0x95, 0x21, 0x22, 0x5c, 0x6b, 0x4e, 0x82,
            0x54, 0xd6, 0x65, 0x93, 0xce, 0x60, 0xb2, 0x1c, 0x73, 0x56, 0xc0, 0x14, 0xa7, 0x8c, 0xf1, 0xdc,
            0x12, 0x75, 0xca, 0x1f, 0x3b, 0xbe, 0xe4, 0xd1, 0x42, 0x3d, 0xd4, 0x30, 0xa3, 0x3c, 0xb6, 0x26,
            0x6f, 0xbf, 0x0e, 0xda, 0x46, 0x69, 0x07, 0x57, 0x27, 0xf2, 0x1d, 0x9b, 0xbc, 0x94, 0x43, 0x03,
            0xf8, 0x11, 0xc7, 0xf6, 0x90, 0xef, 0x3e, 0xe7, 0x06, 0xc3, 0xd5, 0x2f, 0xc8, 0x66, 0x1e, 0xd7,
            0x08, 0xe8, 0xea, 0xde, 0x80, 0x52, 0xee, 0xf7, 0x84, 0xaa, 0x72, 0xac, 0x35, 0x4d, 0x6a, 0x2a,
            0x96, 0x1a, 0xd2, 0x71, 0x5a, 0x15, 0x49, 0x74, 0x4b, 0x9f, 0xd0, 0x5e, 0x04, 0x18, 0xa4, 0xec,
            0xc2, 0xe0, 0x41, 0x6e, 0x0f, 0x51, 0xcb, 0xcc, 0x24, 0x91, 0xaf, 0x50, 0xa1, 0xf4, 0x70, 0x39,
            0x99, 0x7c, 0x3a, 0x85, 0x23, 0xb8, 0xb4, 0x7a, 0xfc, 0x02, 0x36, 0x5b, 0x25, 0x55, 0x97, 0x31,
            0x2d, 0x5d, 0xfa, 0x98, 0xe3, 0x8a, 0x92, 0xae, 0x05, 0xdf, 0x29, 0x10, 0x67, 0x6c, 0xba, 0xc9,
            0xd3, 0x00, 0xe6, 0xcf, 0xe1, 0x9e, 0xa8, 0x2c, 0x63, 0x16, 0x01, 0x3f, 0x58, 0xe2, 0x89, 0xa9,
            0x0d, 0x38, 0x34, 0x1b, 0xab, 0x33, 0xff, 0xb0, 0xbb, 0x48, 0x0c, 0x5f, 0xb9, 0xb1, 0xcd, 0x2e,
            0xc5, 0xf3, 0xdb, 0x47, 0xe5, 0xa5, 0x9c, 0x77, 0x0a, 0xa6, 0x20, 0x68, 0xfe, 0x7f, 0xc1, 0xad
        )
    }
}
