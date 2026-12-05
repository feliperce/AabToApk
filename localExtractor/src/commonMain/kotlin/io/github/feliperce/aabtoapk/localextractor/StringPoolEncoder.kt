package io.github.feliperce.aabtoapk.localextractor

class StringPoolEncoder {
    private data class StyledEntry(val text: String, val spans: List<AaptSpan>)

    private val styledEntries = mutableListOf<StyledEntry>()
    private val plainStrings = mutableListOf<String>()
    private val plainIndexMap = HashMap<String, Int>()
    private var finalized = false
    private var styledOffset = 0

    fun addStyled(text: String, spans: List<AaptSpan>): Int {
        check(!finalized)
        val idx = styledEntries.size
        styledEntries += StyledEntry(text, spans)
        for (span in spans) {
            addPlain(span.tag)
        }
        return idx
    }

    fun addPlain(text: String): Int {
        check(!finalized)
        return plainIndexMap.getOrPut(text) {
            val idx = plainStrings.size
            plainStrings += text
            idx
        }
    }

    fun addPlainDedicated(text: String): Int {
        check(!finalized)
        val idx = plainStrings.size
        plainStrings += text
        return idx
    }

    fun lookupPlain(text: String): Int = plainIndexMap[text]
        ?: throw IllegalStateException("String not registered in pool: $text")

    fun resolveStyledIndex(rawStyledIndex: Int): Int = rawStyledIndex

    fun resolvePlainIndex(rawPlainIndex: Int): Int = styledOffset + rawPlainIndex

    fun finalizeLayout() {
        if (finalized) return
        styledOffset = styledEntries.size
        finalized = true
    }

    fun encode(): ByteArray {
        finalizeLayout()
        val totalStrings = styledEntries.size + plainStrings.size
        val styleCount = styledEntries.size

        val allStrings = ArrayList<String>(totalStrings)
        for (s in styledEntries) allStrings += s.text
        allStrings.addAll(plainStrings)

        val stringOffsets = IntArray(totalStrings)
        val stringData = LittleEndianWriter(totalStrings * 24)
        for (i in 0 until totalStrings) {
            stringOffsets[i] = stringData.size
            val s = allStrings[i]
            val len = s.length
            if (len < 0x8000) {
                stringData.writeU16(len)
            } else {
                stringData.writeU16(0x8000 or (len ushr 16))
                stringData.writeU16(len and 0xFFFF)
            }
            for (c in s) {
                stringData.writeU16(c.code)
            }
            stringData.writeU16(0)
        }
        stringData.align4()

        val styleOffsets = IntArray(styleCount)
        val styleData = LittleEndianWriter(styleCount * 24)
        if (styleCount > 0) {
            for (i in 0 until styleCount) {
                styleOffsets[i] = styleData.size
                for (span in styledEntries[i].spans) {
                    val tagRawIdx = plainIndexMap[span.tag]
                        ?: error("Missing span tag ${span.tag}")
                    styleData.writeU32(resolvePlainIndex(tagRawIdx))
                    styleData.writeU32(span.firstChar)
                    styleData.writeU32(span.lastChar)
                }
                styleData.writeU32(-1)
            }
            styleData.writeU32(-1)
            styleData.writeU32(-1)
            styleData.align4()
        }

        val headerSize = 28
        val stringsStart = headerSize + (totalStrings * 4) + (styleCount * 4)
        val stylesStart = if (styleCount > 0) stringsStart + stringData.size else 0
        val totalChunkSize = stringsStart + stringData.size + styleData.size

        val out = LittleEndianWriter(totalChunkSize)
        out.writeU16(0x0001)
        out.writeU16(headerSize)
        out.writeU32(totalChunkSize)
        out.writeU32(totalStrings)
        out.writeU32(styleCount)
        out.writeU32(0)
        out.writeU32(stringsStart)
        out.writeU32(stylesStart)
        for (offset in stringOffsets) out.writeU32(offset)
        for (offset in styleOffsets) out.writeU32(offset)
        out.writeBytes(stringData.toByteArray())
        if (styleCount > 0) {
            out.writeBytes(styleData.toByteArray())
        }
        return out.toByteArray()
    }
}
