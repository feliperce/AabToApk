package io.github.feliperce.aabtoapk.localextractor

data class ZipRawEntry(
    val name: String,
    val compressionMethod: Int,
    val crc32: Int,
    val compressedSize: Int,
    val uncompressedSize: Int,
    val dataOffset: Int
)

data class SizedByteBuffer(
    val buffer: ByteArray,
    val size: Int
)

object ZipReader {
    private const val EOCD_SIG = 0x06054B50
    private const val CD_SIG = 0x02014B50
    private const val LFH_SIG = 0x04034B50

    fun readEntries(zipBytes: ByteArray): List<ZipRawEntry> {
        val eocdOffset = findEocd(zipBytes, zipBytes.size)
        val r = LittleEndianReader(zipBytes, eocdOffset)
        check(r.readU32() == EOCD_SIG) { "Invalid ZIP EOCD" }
        r.readU16()
        r.readU16()
        r.readU16()
        val totalEntries = r.readU16()
        val cdSize = r.readU32Long().toInt()
        val cdOffset = r.readU32Long().toInt()

        val entries = ArrayList<ZipRawEntry>(totalEntries)
        val cd = LittleEndianReader(zipBytes, cdOffset, cdOffset + cdSize)
        while (cd.remaining >= 46) {
            val sig = cd.readU32()
            if (sig != CD_SIG) break
            cd.readU16()
            cd.readU16()
            cd.readU16()
            val method = cd.readU16()
            cd.readU16()
            cd.readU16()
            val crc = cd.readU32()
            val compSize = cd.readU32Long().toInt()
            val uncompSize = cd.readU32Long().toInt()
            val nameLen = cd.readU16()
            val extraLen = cd.readU16()
            val commentLen = cd.readU16()
            cd.readU16()
            cd.readU16()
            cd.readU32()
            val localHeaderOffset = cd.readU32Long().toInt()
            val name = cd.readBytes(nameLen).decodeToString()
            cd.position += extraLen + commentLen

            if (name.endsWith("/")) continue

            val lh = LittleEndianReader(zipBytes, localHeaderOffset)
            check(lh.readU32() == LFH_SIG) { "Invalid ZIP local file header for $name" }
            lh.position += 22
            val lhNameLen = lh.readU16()
            val lhExtraLen = lh.readU16()
            val dataStart = localHeaderOffset + 30 + lhNameLen + lhExtraLen

            entries += ZipRawEntry(
                name = name,
                compressionMethod = method,
                crc32 = crc,
                compressedSize = compSize,
                uncompressedSize = uncompSize,
                dataOffset = dataStart
            )
        }
        return entries
    }

    fun findEocd(zipBytes: ByteArray, length: Int = zipBytes.size): Int {
        val minOffset = (length - 65557).coerceAtLeast(0)
        var pos = length - 22
        while (pos >= minOffset) {
            if (zipBytes[pos] == 0x50.toByte() &&
                zipBytes[pos + 1] == 0x4B.toByte() &&
                zipBytes[pos + 2] == 0x05.toByte() &&
                zipBytes[pos + 3] == 0x06.toByte()
            ) {
                val commentLen = (zipBytes[pos + 20].toInt() and 0xFF) or
                    ((zipBytes[pos + 21].toInt() and 0xFF) shl 8)
                if (pos + 22 + commentLen == length) {
                    return pos
                }
            }
            pos--
        }
        throw IllegalArgumentException("Not a valid ZIP/AAB archive (EOCD not found)")
    }
}

class AlignedZipWriter(initialCapacity: Int = 1024 * 1024) {
    private data class CdRecord(
        val nameBytes: ByteArray,
        val method: Int,
        val crc32: Int,
        val compressedSize: Int,
        val uncompressedSize: Int,
        val localHeaderOffset: Int
    )

    private val out = LittleEndianWriter(initialCapacity)
    private val records = mutableListOf<CdRecord>()

    fun writeEntry(
        name: String,
        method: Int,
        crc32: Int,
        compressedBytes: ByteArray,
        uncompressedSize: Int,
        alignment: Int = 1,
        sourceOffset: Int = 0,
        sourceLength: Int = compressedBytes.size - sourceOffset
    ) {
        val nameBytes = name.encodeToByteArray()
        val localHeaderOffset = out.size
        val baseDataOffset = localHeaderOffset + 30 + nameBytes.size
        val extraPadding = if (method == 0 && alignment > 1) {
            val rem = baseDataOffset % alignment
            if (rem == 0) 0 else alignment - rem
        } else {
            0
        }

        out.writeU32(0x04034B50)
        out.writeU16(20)
        out.writeU16(0)
        out.writeU16(method)
        out.writeU16(0)
        out.writeU16(0x0021)
        out.writeU32(crc32)
        out.writeU32(sourceLength)
        out.writeU32(uncompressedSize)
        out.writeU16(nameBytes.size)
        out.writeU16(extraPadding)
        out.writeBytes(nameBytes)
        if (extraPadding > 0) {
            out.writeZeros(extraPadding)
        }
        out.writeBytes(compressedBytes, sourceOffset, sourceLength)

        records += CdRecord(
            nameBytes = nameBytes,
            method = method,
            crc32 = crc32,
            compressedSize = sourceLength,
            uncompressedSize = uncompressedSize,
            localHeaderOffset = localHeaderOffset
        )
    }

    fun finishBuffer(): SizedByteBuffer {
        val cdOffset = out.size
        for (rec in records) {
            out.writeU32(0x02014B50)
            out.writeU16(20)
            out.writeU16(20)
            out.writeU16(0)
            out.writeU16(rec.method)
            out.writeU16(0)
            out.writeU16(0x0021)
            out.writeU32(rec.crc32)
            out.writeU32(rec.compressedSize)
            out.writeU32(rec.uncompressedSize)
            out.writeU16(rec.nameBytes.size)
            out.writeU16(0)
            out.writeU16(0)
            out.writeU16(0)
            out.writeU16(0)
            out.writeU32(0)
            out.writeU32(rec.localHeaderOffset)
            out.writeBytes(rec.nameBytes)
        }
        val cdSize = out.size - cdOffset

        out.writeU32(0x06054B50)
        out.writeU16(0)
        out.writeU16(0)
        out.writeU16(records.size)
        out.writeU16(records.size)
        out.writeU32(cdSize)
        out.writeU32(cdOffset)
        out.writeU16(0)

        return SizedByteBuffer(out.rawBuffer(), out.size)
    }
}
