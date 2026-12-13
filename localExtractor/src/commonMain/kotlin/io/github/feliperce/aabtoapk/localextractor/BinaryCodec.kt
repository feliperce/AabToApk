package io.github.feliperce.aabtoapk.localextractor

class LittleEndianWriter(initialCapacity: Int = 256) {
    private var buffer = ByteArray(initialCapacity.coerceAtLeast(16))
    var size: Int = 0
        private set

    private fun ensureCapacity(additional: Int) {
        val needed = size + additional
        if (needed <= buffer.size) return
        var newCap = buffer.size
        while (newCap < needed) {
            newCap = if (newCap < 1024 * 1024) newCap * 2 else newCap + (newCap / 2)
        }
        buffer = buffer.copyOf(newCap)
    }

    fun writeByte(value: Int) {
        ensureCapacity(1)
        buffer[size++] = (value and 0xFF).toByte()
    }

    fun writeU16(value: Int) {
        ensureCapacity(2)
        buffer[size++] = (value and 0xFF).toByte()
        buffer[size++] = ((value ushr 8) and 0xFF).toByte()
    }

    fun writeU32(value: Int) {
        ensureCapacity(4)
        buffer[size++] = (value and 0xFF).toByte()
        buffer[size++] = ((value ushr 8) and 0xFF).toByte()
        buffer[size++] = ((value ushr 16) and 0xFF).toByte()
        buffer[size++] = ((value ushr 24) and 0xFF).toByte()
    }

    fun writeU64(value: Long) {
        writeU32((value and 0xFFFFFFFFL).toInt())
        writeU32(((value ushr 32) and 0xFFFFFFFFL).toInt())
    }

    fun writeBytes(bytes: ByteArray, offset: Int = 0, length: Int = bytes.size - offset) {
        if (length <= 0) return
        ensureCapacity(length)
        bytes.copyInto(buffer, size, offset, offset + length)
        size += length
    }

    fun writeZeros(count: Int) {
        if (count <= 0) return
        ensureCapacity(count)
        buffer.fill(0, size, size + count)
        size += count
    }

    fun align4() {
        val rem = size and 3
        if (rem != 0) writeZeros(4 - rem)
    }

    fun patchU32(position: Int, value: Int) {
        buffer[position] = (value and 0xFF).toByte()
        buffer[position + 1] = ((value ushr 8) and 0xFF).toByte()
        buffer[position + 2] = ((value ushr 16) and 0xFF).toByte()
        buffer[position + 3] = ((value ushr 24) and 0xFF).toByte()
    }

    fun rawBuffer(): ByteArray = buffer

    fun toByteArray(): ByteArray = buffer.copyOf(size)
}

class LittleEndianReader(
    private val data: ByteArray,
    startOffset: Int = 0,
    val endOffset: Int = data.size
) {
    var position: Int = startOffset

    val remaining: Int get() = endOffset - position

    fun readU8(): Int = data[position++].toInt() and 0xFF

    fun readU16(): Int {
        val b0 = data[position++].toInt() and 0xFF
        val b1 = data[position++].toInt() and 0xFF
        return b0 or (b1 shl 8)
    }

    fun readU32(): Int {
        val b0 = data[position++].toInt() and 0xFF
        val b1 = data[position++].toInt() and 0xFF
        val b2 = data[position++].toInt() and 0xFF
        val b3 = data[position++].toInt() and 0xFF
        return b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
    }

    fun readU32Long(): Long = readU32().toLong() and 0xFFFFFFFFL

    fun readU64(): Long {
        val lo = readU32Long()
        val hi = readU32Long()
        return lo or (hi shl 32)
    }

    fun readBytes(count: Int): ByteArray {
        val out = data.copyOfRange(position, position + count)
        position += count
        return out
    }
}

object Crc32 {
    private val table = IntArray(256) { i ->
        var c = i
        repeat(8) {
            c = if ((c and 1) != 0) (c ushr 1) xor 0xEDB88320.toInt() else c ushr 1
        }
        c
    }

    fun compute(data: ByteArray, offset: Int = 0, length: Int = data.size - offset): Int {
        var crc = -1
        val end = offset + length
        var i = offset
        while (i < end) {
            crc = (crc ushr 8) xor table[(crc xor data[i].toInt()) and 0xFF]
            i++
        }
        return crc xor -1
    }
}

class Sha256Digest {
    private val state = intArrayOf(
        0x6a09e667, 0xbb67ae85.toInt(), 0x3c6ef372, 0xa54ff53a.toInt(),
        0x510e527f, 0x9b05688c.toInt(), 0x1f83d9ab, 0x5be0cd19
    )
    private val block = ByteArray(64)
    private val w = IntArray(64)
    private var blockOffset = 0
    private var totalBytes = 0L

    fun update(b: Byte) {
        block[blockOffset++] = b
        totalBytes++
        if (blockOffset == 64) {
            processBlock()
            blockOffset = 0
        }
    }

    fun update(data: ByteArray, offset: Int = 0, length: Int = data.size - offset) {
        var pos = offset
        var rem = length
        totalBytes += rem
        if (blockOffset > 0) {
            val take = minOf(rem, 64 - blockOffset)
            data.copyInto(block, blockOffset, pos, pos + take)
            blockOffset += take
            pos += take
            rem -= take
            if (blockOffset == 64) {
                processBlock()
                blockOffset = 0
            }
        }
        while (rem >= 64) {
            data.copyInto(block, 0, pos, pos + 64)
            processBlock()
            pos += 64
            rem -= 64
        }
        if (rem > 0) {
            data.copyInto(block, 0, pos, pos + rem)
            blockOffset = rem
        }
    }

    fun digest(): ByteArray {
        val bitLen = totalBytes shl 3
        block[blockOffset++] = 0x80.toByte()
        if (blockOffset > 56) {
            block.fill(0, blockOffset, 64)
            processBlock()
            blockOffset = 0
        }
        block.fill(0, blockOffset, 56)
        for (i in 0 until 8) {
            block[56 + i] = ((bitLen ushr (56 - i * 8)) and 0xFFL).toByte()
        }
        processBlock()

        val out = ByteArray(32)
        for (i in 0 until 8) {
            val v = state[i]
            out[i * 4] = ((v ushr 24) and 0xFF).toByte()
            out[i * 4 + 1] = ((v ushr 16) and 0xFF).toByte()
            out[i * 4 + 2] = ((v ushr 8) and 0xFF).toByte()
            out[i * 4 + 3] = (v and 0xFF).toByte()
        }
        return out
    }

    private fun processBlock() {
        for (i in 0 until 16) {
            val j = i * 4
            w[i] = ((block[j].toInt() and 0xFF) shl 24) or
                ((block[j + 1].toInt() and 0xFF) shl 16) or
                ((block[j + 2].toInt() and 0xFF) shl 8) or
                (block[j + 3].toInt() and 0xFF)
        }
        for (i in 16 until 64) {
            val s0 = rotr(w[i - 15], 7) xor rotr(w[i - 15], 18) xor (w[i - 15] ushr 3)
            val s1 = rotr(w[i - 2], 17) xor rotr(w[i - 2], 19) xor (w[i - 2] ushr 10)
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

        for (i in 0 until 64) {
            val s1 = rotr(e, 6) xor rotr(e, 11) xor rotr(e, 25)
            val ch = (e and f) xor (e.inv() and g)
            val temp1 = h + s1 + ch + K[i] + w[i]
            val s0 = rotr(a, 2) xor rotr(a, 13) xor rotr(a, 22)
            val maj = (a and b) xor (a and c) xor (b and c)
            val temp2 = s0 + maj
            h = g
            g = f
            f = e
            e = d + temp1
            d = c
            c = b
            b = a
            a = temp1 + temp2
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

    private fun rotr(x: Int, n: Int): Int = (x ushr n) or (x shl (32 - n))

    companion object {
        private val K = intArrayOf(
            0x428a2f98, 0x71374491, 0xb5c0fbcf.toInt(), 0xe9b5dba5.toInt(),
            0x3956c25b, 0x59f111f1, 0x923f82a4.toInt(), 0xab1c5ed5.toInt(),
            0xd807aa98.toInt(), 0x12835b01, 0x243185be, 0x550c7dc3,
            0x72be5d74, 0x80deb1fe.toInt(), 0x9bdc06a7.toInt(), 0xc19bf174.toInt(),
            0xe49b69c1.toInt(), 0xefbe4786.toInt(), 0x0fc19dc6, 0x240ca1cc,
            0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
            0x983e5152.toInt(), 0xa831c66d.toInt(), 0xb00327c8.toInt(), 0xbf597fc7.toInt(),
            0xc6e00bf3.toInt(), 0xd5a79147.toInt(), 0x06ca6351, 0x14292967,
            0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13,
            0x650a7354, 0x766a0abb, 0x81c2c92e.toInt(), 0x92722c85.toInt(),
            0xa2bfe8a1.toInt(), 0xa81a664b.toInt(), 0xc24b8b70.toInt(), 0xc76c51a3.toInt(),
            0xd192e819.toInt(), 0xd6990624.toInt(), 0xf40e3585.toInt(), 0x106aa070,
            0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5,
            0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
            0x748f82ee, 0x78a5636f, 0x84c87814.toInt(), 0x8cc70208.toInt(),
            0x90befffa.toInt(), 0xa4506ceb.toInt(), 0xbef9a3f7.toInt(), 0xc67178f2.toInt()
        )

        fun hash(data: ByteArray): ByteArray = Sha256Digest().apply { update(data) }.digest()
    }
}

class Sha1Digest {
    private val state = intArrayOf(
        0x67452301, 0xEFCDAB89.toInt(), 0x98BADCFE.toInt(), 0x10325476, 0xC3D2E1F0.toInt()
    )
    private val block = ByteArray(64)
    private val w = IntArray(80)
    private var blockOffset = 0
    private var totalBytes = 0L

    fun update(data: ByteArray, offset: Int = 0, length: Int = data.size - offset) {
        var pos = offset
        var rem = length
        totalBytes += rem
        while (rem > 0) {
            val take = minOf(rem, 64 - blockOffset)
            data.copyInto(block, blockOffset, pos, pos + take)
            blockOffset += take
            pos += take
            rem -= take
            if (blockOffset == 64) {
                processBlock()
                blockOffset = 0
            }
        }
    }

    fun digest(): ByteArray {
        val bitLen = totalBytes shl 3
        block[blockOffset++] = 0x80.toByte()
        if (blockOffset > 56) {
            block.fill(0, blockOffset, 64)
            processBlock()
            blockOffset = 0
        }
        block.fill(0, blockOffset, 56)
        for (i in 0 until 8) {
            block[56 + i] = ((bitLen ushr (56 - i * 8)) and 0xFFL).toByte()
        }
        processBlock()

        val out = ByteArray(20)
        for (i in 0 until 5) {
            val v = state[i]
            out[i * 4] = ((v ushr 24) and 0xFF).toByte()
            out[i * 4 + 1] = ((v ushr 16) and 0xFF).toByte()
            out[i * 4 + 2] = ((v ushr 8) and 0xFF).toByte()
            out[i * 4 + 3] = (v and 0xFF).toByte()
        }
        return out
    }

    private fun processBlock() {
        for (i in 0 until 16) {
            val j = i * 4
            w[i] = ((block[j].toInt() and 0xFF) shl 24) or
                ((block[j + 1].toInt() and 0xFF) shl 16) or
                ((block[j + 2].toInt() and 0xFF) shl 8) or
                (block[j + 3].toInt() and 0xFF)
        }
        for (i in 16 until 80) {
            w[i] = rotl(w[i - 3] xor w[i - 8] xor w[i - 14] xor w[i - 16], 1)
        }
        var a = state[0]
        var b = state[1]
        var c = state[2]
        var d = state[3]
        var e = state[4]
        for (i in 0 until 80) {
            val f: Int
            val k: Int
            when {
                i < 20 -> {
                    f = (b and c) or (b.inv() and d)
                    k = 0x5A827999
                }
                i < 40 -> {
                    f = b xor c xor d
                    k = 0x6ED9EBA1
                }
                i < 60 -> {
                    f = (b and c) or (b and d) or (c and d)
                    k = 0x8F1BBCDC.toInt()
                }
                else -> {
                    f = b xor c xor d
                    k = 0xCA62C1D6.toInt()
                }
            }
            val temp = rotl(a, 5) + f + e + k + w[i]
            e = d
            d = c
            c = rotl(b, 30)
            b = a
            a = temp
        }
        state[0] += a
        state[1] += b
        state[2] += c
        state[3] += d
        state[4] += e
    }

    private fun rotl(x: Int, n: Int): Int = (x shl n) or (x ushr (32 - n))
}

object Base64Decoder {
    private val decodeTable = IntArray(128) { -1 }.apply {
        for (i in 'A'..'Z') this[i.code] = i - 'A'
        for (i in 'a'..'z') this[i.code] = i - 'a' + 26
        for (i in '0'..'9') this[i.code] = i - '0' + 52
        this['+'.code] = 62
        this['/'.code] = 63
    }

    fun decode(input: String): ByteArray {
        val out = LittleEndianWriter(input.length * 3 / 4)
        var acc = 0
        var bits = 0
        for (ch in input) {
            if (ch == '=' || ch.isWhitespace()) continue
            val code = ch.code
            val value = if (code < 128) decodeTable[code] else -1
            if (value < 0) continue
            acc = (acc shl 6) or value
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.writeByte((acc ushr bits) and 0xFF)
            }
        }
        return out.toByteArray()
    }
}
