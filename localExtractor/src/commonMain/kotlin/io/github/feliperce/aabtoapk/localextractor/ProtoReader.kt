package io.github.feliperce.aabtoapk.localextractor

class ProtoReader(
    private val data: ByteArray,
    start: Int = 0,
    private val end: Int = data.size
) {
    var position: Int = start
        private set

    fun hasNext(): Boolean = position < end

    fun readTag(): Int {
        if (position >= end) return 0
        return readVarint32()
    }

    fun readVarint32(): Int = readVarint64().toInt()

    fun readVarint64(): Long {
        var result = 0L
        var shift = 0
        while (shift < 64 && position < end) {
            val b = data[position++].toInt() and 0xFF
            result = result or ((b and 0x7F).toLong() shl shift)
            if ((b and 0x80) == 0) return result
            shift += 7
        }
        throw IllegalStateException("Malformed protobuf varint at $position")
    }

    fun readBool(): Boolean = readVarint64() != 0L

    fun readFixed32(): Int {
        val b0 = data[position++].toInt() and 0xFF
        val b1 = data[position++].toInt() and 0xFF
        val b2 = data[position++].toInt() and 0xFF
        val b3 = data[position++].toInt() and 0xFF
        return b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
    }

    fun readFixed64(): Long {
        val lo = readFixed32().toLong() and 0xFFFFFFFFL
        val hi = readFixed32().toLong() and 0xFFFFFFFFL
        return lo or (hi shl 32)
    }

    fun readLength(): Int {
        val len = readVarint32()
        if (len < 0 || position + len > end) {
            throw IllegalStateException("Invalid protobuf length $len at $position (end=$end)")
        }
        return len
    }

    fun readBytes(): ByteArray {
        val len = readLength()
        val out = data.copyOfRange(position, position + len)
        position += len
        return out
    }

    fun readString(): String {
        val len = readLength()
        val out = data.decodeToString(position, position + len)
        position += len
        return out
    }

    fun <T> readSubMessage(parser: (ProtoReader) -> T): T {
        val len = readLength()
        val subEnd = position + len
        val sub = ProtoReader(data, position, subEnd)
        val result = parser(sub)
        position = subEnd
        return result
    }

    fun skipField(wireType: Int) {
        when (wireType) {
            0 -> readVarint64()
            1 -> position += 8
            2 -> {
                val len = readLength()
                position += len
            }
            3 -> {
                while (hasNext()) {
                    val tag = readTag()
                    val innerWire = tag and 7
                    if (innerWire == 4) break
                    skipField(innerWire)
                }
            }
            5 -> position += 4
            else -> throw IllegalStateException("Unsupported protobuf wire type $wireType at $position")
        }
    }
}
