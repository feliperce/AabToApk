package io.github.feliperce.aabtoapk.feature.extractor.util

data class QrMatrix(
    val size: Int,
    val modules: BooleanArray
) {
    fun get(row: Int, col: Int): Boolean = modules[row * size + col]
}

object QrCodeEncoder {

    private data class VersionSpec(
        val version: Int,
        val totalDataCodewords: Int,
        val ecPerBlock: Int,
        val group1Blocks: Int,
        val group1DataPerBlock: Int,
        val group2Blocks: Int = 0,
        val group2DataPerBlock: Int = 0
    )

    private val versionsL = listOf(
        VersionSpec(1, 19, 7, 1, 19),
        VersionSpec(2, 34, 10, 1, 34),
        VersionSpec(3, 55, 15, 1, 55),
        VersionSpec(4, 80, 20, 1, 80),
        VersionSpec(5, 108, 26, 1, 108),
        VersionSpec(6, 136, 18, 2, 68),
        VersionSpec(7, 156, 20, 2, 78),
        VersionSpec(8, 194, 24, 2, 97),
        VersionSpec(9, 232, 30, 2, 116),
        VersionSpec(10, 274, 18, 2, 68, 2, 69)
    )

    private val alignmentCenters = arrayOf(
        intArrayOf(),
        intArrayOf(6, 18),
        intArrayOf(6, 22),
        intArrayOf(6, 26),
        intArrayOf(6, 30),
        intArrayOf(6, 34),
        intArrayOf(6, 22, 38),
        intArrayOf(6, 24, 42),
        intArrayOf(6, 26, 46),
        intArrayOf(6, 28, 50)
    )

    fun encode(text: String): QrMatrix? {
        val dataBytes = text.encodeToByteArray()
        if (dataBytes.isEmpty()) return null

        val spec = versionsL.firstOrNull { candidate ->
            val countBits = if (candidate.version <= 9) 8 else 16
            val totalBitsNeeded = 4 + countBits + dataBytes.size * 8
            totalBitsNeeded <= candidate.totalDataCodewords * 8
        } ?: return null

        val dataCodewords = buildDataCodewords(dataBytes, spec)
        val interleaved = addErrorCorrectionAndInterleave(dataCodewords, spec)
        val size = spec.version * 4 + 17

        val isFunction = BooleanArray(size * size)
        val baseModules = BooleanArray(size * size)
        drawFunctionPatterns(spec.version, size, baseModules, isFunction)
        placeCodewords(size, interleaved, baseModules, isFunction)

        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestModules = BooleanArray(size * size)

        for (mask in 0..7) {
            val candidate = baseModules.copyOf()
            applyMask(size, mask, candidate, isFunction)
            drawFormatBits(size, mask, candidate)
            if (spec.version >= 7) {
                drawVersionBits(spec.version, size, candidate)
            }
            val penalty = computePenalty(size, candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestModules = candidate
            }
        }

        return QrMatrix(size = size, modules = bestModules)
    }

    private fun buildDataCodewords(dataBytes: ByteArray, spec: VersionSpec): IntArray {
        val bits = ArrayList<Int>(spec.totalDataCodewords * 8)

        fun appendBits(value: Int, length: Int) {
            for (i in length - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        appendBits(0b0100, 4)
        appendBits(dataBytes.size, if (spec.version <= 9) 8 else 16)
        for (byte in dataBytes) {
            appendBits(byte.toInt() and 0xFF, 8)
        }

        val capacityBits = spec.totalDataCodewords * 8
        val terminatorLen = minOf(4, capacityBits - bits.size)
        appendBits(0, terminatorLen)

        while (bits.size % 8 != 0) {
            bits.add(0)
        }

        val codewords = IntArray(spec.totalDataCodewords)
        val byteCount = bits.size / 8
        for (i in 0 until byteCount) {
            var b = 0
            for (bit in 0 until 8) {
                b = (b shl 1) or bits[i * 8 + bit]
            }
            codewords[i] = b
        }

        var padIndex = 0
        for (i in byteCount until spec.totalDataCodewords) {
            codewords[i] = if (padIndex % 2 == 0) 0xEC else 0x11
            padIndex++
        }

        return codewords
    }

    private fun addErrorCorrectionAndInterleave(data: IntArray, spec: VersionSpec): IntArray {
        val generator = reedSolomonGenerator(spec.ecPerBlock)
        val dataBlocks = ArrayList<IntArray>()
        val ecBlocks = ArrayList<IntArray>()

        var offset = 0
        repeat(spec.group1Blocks) {
            val block = data.copyOfRange(offset, offset + spec.group1DataPerBlock)
            offset += spec.group1DataPerBlock
            dataBlocks.add(block)
            ecBlocks.add(reedSolomonRemainder(block, generator))
        }
        repeat(spec.group2Blocks) {
            val block = data.copyOfRange(offset, offset + spec.group2DataPerBlock)
            offset += spec.group2DataPerBlock
            dataBlocks.add(block)
            ecBlocks.add(reedSolomonRemainder(block, generator))
        }

        val totalBlocks = dataBlocks.size
        val result = IntArray(spec.totalDataCodewords + totalBlocks * spec.ecPerBlock)
        var outIdx = 0

        val maxDataLen = maxOf(spec.group1DataPerBlock, spec.group2DataPerBlock)
        for (i in 0 until maxDataLen) {
            for (block in dataBlocks) {
                if (i < block.size) {
                    result[outIdx++] = block[i]
                }
            }
        }
        for (i in 0 until spec.ecPerBlock) {
            for (ec in ecBlocks) {
                result[outIdx++] = ec[i]
            }
        }

        return result
    }

    private fun gfMultiply(a: Int, b: Int): Int {
        var x = a
        var y = b
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11D)
            if (((y ushr i) and 1) != 0) {
                z = z xor x
            }
        }
        return z and 0xFF
    }

    private fun reedSolomonGenerator(degree: Int): IntArray {
        var result = IntArray(degree)
        result[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                result[j] = gfMultiply(result[j], root)
                if (j + 1 < degree) {
                    result[j] = result[j] xor result[j + 1]
                }
            }
            root = gfMultiply(root, 0x02)
        }
        return result
    }

    private fun reedSolomonRemainder(data: IntArray, generator: IntArray): IntArray {
        val result = IntArray(generator.size)
        for (byte in data) {
            val factor = byte xor result[0]
            for (i in 0 until result.size - 1) {
                result[i] = result[i + 1]
            }
            result[result.size - 1] = 0
            for (i in generator.indices) {
                result[i] = result[i] xor gfMultiply(generator[i], factor)
            }
        }
        return result
    }

    private fun drawFunctionPatterns(
        version: Int,
        size: Int,
        modules: BooleanArray,
        isFunction: BooleanArray
    ) {
        fun setFn(row: Int, col: Int, dark: Boolean) {
            if (row in 0 until size && col in 0 until size) {
                val idx = row * size + col
                modules[idx] = dark
                isFunction[idx] = true
            }
        }

        for (i in 0 until size) {
            setFn(6, i, i % 2 == 0)
            setFn(i, 6, i % 2 == 0)
        }

        fun drawFinder(centerRow: Int, centerCol: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    setFn(centerRow + dy, centerCol + dx, dist != 2 && dist != 4)
                }
            }
        }

        drawFinder(3, 3)
        drawFinder(3, size - 4)
        drawFinder(size - 4, 3)

        val centers = alignmentCenters[version - 1]
        for (r in centers) {
            for (c in centers) {
                val overlapsFinder = (r == 6 && c == 6) ||
                    (r == 6 && c == centers.last()) ||
                    (r == centers.last() && c == 6)
                if (!overlapsFinder) {
                    for (dy in -2..2) {
                        for (dx in -2..2) {
                            val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                            setFn(r + dy, c + dx, dist != 1)
                        }
                    }
                }
            }
        }

        for (i in 0..8) {
            if (i != 6) {
                setFn(8, i, false)
                setFn(i, 8, false)
            }
        }
        for (i in 0..7) {
            setFn(8, size - 1 - i, false)
        }
        for (i in 0..6) {
            setFn(size - 1 - i, 8, false)
        }
        setFn(size - 8, 8, true)

        if (version >= 7) {
            for (i in 0 until 6) {
                for (j in 0 until 3) {
                    setFn(size - 11 + j, i, false)
                    setFn(i, size - 11 + j, false)
                }
            }
        }
    }

    private fun placeCodewords(
        size: Int,
        codewords: IntArray,
        modules: BooleanArray,
        isFunction: BooleanArray
    ) {
        var bitIndex = 0
        val totalBits = codewords.size * 8
        var upward = true
        var rightCol = size - 1

        while (rightCol >= 1) {
            if (rightCol == 6) {
                rightCol--
            }
            for (step in 0 until size) {
                val row = if (upward) size - 1 - step else step
                for (dx in 0..1) {
                    val col = rightCol - dx
                    val idx = row * size + col
                    if (!isFunction[idx]) {
                        val dark = if (bitIndex < totalBits) {
                            ((codewords[bitIndex ushr 3] ushr (7 - (bitIndex and 7))) and 1) != 0
                        } else {
                            false
                        }
                        modules[idx] = dark
                        bitIndex++
                    }
                }
            }
            upward = !upward
            rightCol -= 2
        }
    }

    private fun applyMask(
        size: Int,
        mask: Int,
        modules: BooleanArray,
        isFunction: BooleanArray
    ) {
        for (r in 0 until size) {
            for (c in 0 until size) {
                val idx = r * size + c
                if (!isFunction[idx]) {
                    val invert = when (mask) {
                        0 -> (r + c) % 2 == 0
                        1 -> r % 2 == 0
                        2 -> c % 3 == 0
                        3 -> (r + c) % 3 == 0
                        4 -> ((r / 2) + (c / 3)) % 2 == 0
                        5 -> ((r * c) % 2) + ((r * c) % 3) == 0
                        6 -> (((r * c) % 2) + ((r * c) % 3)) % 2 == 0
                        else -> (((r + c) % 2) + ((r * c) % 3)) % 2 == 0
                    }
                    if (invert) {
                        modules[idx] = !modules[idx]
                    }
                }
            }
        }
    }

    private fun drawFormatBits(size: Int, mask: Int, modules: BooleanArray) {
        val data = (0b01 shl 3) or mask
        var rem = data
        repeat(10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        fun bit(pos: Int): Boolean = ((bits ushr pos) and 1) != 0

        for (i in 0..5) {
            modules[8 * size + i] = bit(14 - i)
        }
        modules[8 * size + 7] = bit(8)
        modules[8 * size + 8] = bit(7)
        modules[7 * size + 8] = bit(6)
        for (i in 0..5) {
            modules[(5 - i) * size + 8] = bit(5 - i)
        }

        for (i in 0..6) {
            modules[(size - 1 - i) * size + 8] = bit(14 - i)
        }
        for (i in 0..7) {
            modules[8 * size + (size - 8 + i)] = bit(7 - i)
        }
    }

    private fun drawVersionBits(version: Int, size: Int, modules: BooleanArray) {
        var rem = version
        repeat(12) {
            rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
        }
        val bits = (version shl 12) or rem

        for (i in 0 until 18) {
            val dark = ((bits ushr i) and 1) != 0
            val a = size - 11 + (i % 3)
            val b = i / 3
            modules[a * size + b] = dark
            modules[b * size + a] = dark
        }
    }

    private fun computePenalty(size: Int, modules: BooleanArray): Int {
        var penalty = 0

        for (r in 0 until size) {
            var runColor = modules[r * size]
            var runLen = 1
            for (c in 1 until size) {
                val color = modules[r * size + c]
                if (color == runColor) {
                    runLen++
                    if (runLen == 5) {
                        penalty += 3
                    } else if (runLen > 5) {
                        penalty += 1
                    }
                } else {
                    runColor = color
                    runLen = 1
                }
            }
        }

        for (c in 0 until size) {
            var runColor = modules[c]
            var runLen = 1
            for (r in 1 until size) {
                val color = modules[r * size + c]
                if (color == runColor) {
                    runLen++
                    if (runLen == 5) {
                        penalty += 3
                    } else if (runLen > 5) {
                        penalty += 1
                    }
                } else {
                    runColor = color
                    runLen = 1
                }
            }
        }

        for (r in 0 until size - 1) {
            for (c in 0 until size - 1) {
                val color = modules[r * size + c]
                if (color == modules[r * size + c + 1] &&
                    color == modules[(r + 1) * size + c] &&
                    color == modules[(r + 1) * size + c + 1]
                ) {
                    penalty += 3
                }
            }
        }

        var darkCount = 0
        for (m in modules) {
            if (m) darkCount++
        }
        val total = size * size
        val k = kotlin.math.abs(darkCount * 20 - total * 10) / total
        penalty += k * 10

        return penalty
    }
}
