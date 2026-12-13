package io.github.feliperce.aabtoapk.localextractor

object ArscEncoder {
    private const val RES_TABLE_TYPE = 0x0002
    private const val RES_TABLE_PACKAGE_TYPE = 0x0200
    private const val RES_TABLE_TYPE_TYPE = 0x0201
    private const val RES_TABLE_TYPE_SPEC_TYPE = 0x0202

    private const val FLAG_COMPLEX = 0x0001
    private const val FLAG_PUBLIC = 0x0002
    private const val FLAG_WEAK = 0x0004
    private const val SPEC_PUBLIC = 0x40000000

    private const val ATTR_TYPE = 0x01000000
    private const val ATTR_MIN = 0x01000001
    private const val ATTR_MAX = 0x01000002
    private const val ARRAY_BASE = 0x02000000

    private const val PLURAL_OTHER = 0x01000004
    private const val PLURAL_ZERO = 0x01000005
    private const val PLURAL_ONE = 0x01000006
    private const val PLURAL_TWO = 0x01000007
    private const val PLURAL_FEW = 0x01000008
    private const val PLURAL_MANY = 0x01000009

    fun encode(table: AaptResourceTable): ByteArray {
        val globalPool = StringPoolEncoder()
        val styledIndexMap = HashMap<AaptItem.StyledStr, Int>()

        fun registerItem(item: AaptItem) {
            when (item) {
                is AaptItem.Str -> globalPool.addPlain(item.value)
                is AaptItem.RawStr -> globalPool.addPlain(item.value)
                is AaptItem.FileRef -> globalPool.addPlain(item.path)
                is AaptItem.StyledStr -> {
                    if (item.spans.isEmpty()) {
                        globalPool.addPlain(item.value)
                    } else if (!styledIndexMap.containsKey(item)) {
                        styledIndexMap[item] = globalPool.addStyled(item.value, item.spans)
                    }
                }
                else -> Unit
            }
        }

        for (pkg in table.packages) {
            for (type in pkg.types) {
                for (entry in type.entries) {
                    for (cv in entry.configValues) {
                        cv.value.item?.let(::registerItem)
                        when (val comp = cv.value.compound) {
                            is AaptCompoundValue.Style -> comp.entries.forEach { registerItem(it.item) }
                            is AaptCompoundValue.ArrayVal -> comp.elements.forEach(::registerItem)
                            is AaptCompoundValue.Plural -> comp.entries.forEach { registerItem(it.item) }
                            else -> Unit
                        }
                    }
                }
            }
        }

        val globalPoolBytes = globalPool.encode()

        fun resolveItem(item: AaptItem): Pair<Int, Int> = when (item) {
            is AaptItem.Reference -> {
                val dataType = when {
                    item.isDynamic && item.refType == 1 -> AaptResTypes.TYPE_DYNAMIC_ATTRIBUTE
                    item.isDynamic -> AaptResTypes.TYPE_DYNAMIC_REFERENCE
                    item.refType == 1 -> AaptResTypes.TYPE_ATTRIBUTE
                    else -> AaptResTypes.TYPE_REFERENCE
                }
                dataType to item.id
            }
            is AaptItem.Str -> AaptResTypes.TYPE_STRING to globalPool.resolvePlainIndex(globalPool.addPlainLookup(item.value))
            is AaptItem.RawStr -> AaptResTypes.TYPE_STRING to globalPool.resolvePlainIndex(globalPool.addPlainLookup(item.value))
            is AaptItem.FileRef -> AaptResTypes.TYPE_STRING to globalPool.resolvePlainIndex(globalPool.addPlainLookup(item.path))
            is AaptItem.StyledStr -> {
                if (item.spans.isEmpty()) {
                    AaptResTypes.TYPE_STRING to globalPool.resolvePlainIndex(globalPool.addPlainLookup(item.value))
                } else {
                    val idx = styledIndexMap[item] ?: 0
                    AaptResTypes.TYPE_STRING to globalPool.resolveStyledIndex(idx)
                }
            }
            is AaptItem.Id -> AaptResTypes.TYPE_INT_BOOLEAN to 0
            is AaptItem.Primitive -> item.dataType to item.data
        }

        val pkgChunks = table.packages.map { pkg ->
            encodePackage(pkg, ::resolveItem)
        }

        val totalSize = 12 + globalPoolBytes.size + pkgChunks.sumOf { it.size }
        val out = LittleEndianWriter(totalSize)
        out.writeU16(RES_TABLE_TYPE)
        out.writeU16(12)
        out.writeU32(totalSize)
        out.writeU32(pkgChunks.size)
        out.writeBytes(globalPoolBytes)
        for (chunk in pkgChunks) {
            out.writeBytes(chunk)
        }
        return out.toByteArray()
    }

    private fun StringPoolEncoder.addPlainLookup(value: String): Int {
        return lookupPlain(value)
    }

    private fun encodePackage(
        pkg: AaptPackage,
        resolveItem: (AaptItem) -> Pair<Int, Int>
    ): ByteArray {
        val validTypes = pkg.types.filter { it.typeId > 0 }.sortedBy { it.typeId }
        val maxTypeId = validTypes.maxOfOrNull { it.typeId } ?: 0

        val typeNamesById = HashMap<Int, String>()
        for (t in validTypes) {
            typeNamesById[t.typeId] = t.name
        }
        val typePool = StringPoolEncoder()
        for (id in 1..maxTypeId) {
            typePool.addPlainDedicated(typeNamesById[id] ?: "")
        }
        val typePoolBytes = typePool.encode()

        val keyPool = StringPoolEncoder()
        val keyIndices = HashMap<String, Int>()
        for (type in validTypes) {
            for (entry in type.entries) {
                if (!keyIndices.containsKey(entry.name)) {
                    keyIndices[entry.name] = keyPool.addPlain(entry.name)
                }
            }
        }
        val keyPoolBytes = keyPool.encode()

        val bodyChunks = mutableListOf<ByteArray>()
        for (type in validTypes) {
            if (type.name == "styleable") continue
            val maxEntryId = type.entries.maxOfOrNull { it.entryId } ?: continue
            val entryCount = maxEntryId + 1

            val specFlags = IntArray(entryCount)
            val entriesByConfig = LinkedHashMap<AaptConfiguration, MutableList<Pair<AaptEntry, AaptValue>>>()

            for (entry in type.entries) {
                if (entry.entryId !in 0 until entryCount) continue
                var flags = if (entry.isPublic) SPEC_PUBLIC else 0
                val validCvs = entry.configValues.filter { it.value.compound !is AaptCompoundValue.Styleable }
                if (validCvs.size > 1) {
                    flags = flags or computeConfigDiffMask(validCvs.map { it.config })
                }
                specFlags[entry.entryId] = flags
                for (cv in validCvs) {
                    entriesByConfig.getOrPut(cv.config) { mutableListOf() }.add(entry to cv.value)
                }
            }

            val specSize = 16 + entryCount * 4
            val specWriter = LittleEndianWriter(specSize)
            specWriter.writeU16(RES_TABLE_TYPE_SPEC_TYPE)
            specWriter.writeU16(16)
            specWriter.writeU32(specSize)
            specWriter.writeByte(type.typeId)
            specWriter.writeByte(0)
            specWriter.writeU16(0)
            specWriter.writeU32(entryCount)
            for (f in specFlags) {
                specWriter.writeU32(f)
            }
            bodyChunks += specWriter.toByteArray()

            for ((config, entryValues) in entriesByConfig) {
                bodyChunks += encodeTypeConfigChunk(
                    typeId = type.typeId,
                    entryCount = entryCount,
                    config = config,
                    entryValues = entryValues,
                    keyIndices = keyIndices,
                    resolveItem = resolveItem
                )
            }
        }

        val headerSize = 288
        val keyStringsOffset = headerSize + typePoolBytes.size
        val bodySize = bodyChunks.sumOf { it.size }
        val totalSize = headerSize + typePoolBytes.size + keyPoolBytes.size + bodySize

        val out = LittleEndianWriter(totalSize)
        out.writeU16(RES_TABLE_PACKAGE_TYPE)
        out.writeU16(headerSize)
        out.writeU32(totalSize)
        out.writeU32(pkg.packageId)
        val pkgName = pkg.packageName
        for (i in 0 until 128) {
            out.writeU16(if (i < pkgName.length) pkgName[i].code else 0)
        }
        out.writeU32(headerSize)
        out.writeU32(0)
        out.writeU32(keyStringsOffset)
        out.writeU32(0)
        out.writeU32(0)
        out.writeBytes(typePoolBytes)
        out.writeBytes(keyPoolBytes)
        for (chunk in bodyChunks) {
            out.writeBytes(chunk)
        }
        return out.toByteArray()
    }

    private fun encodeTypeConfigChunk(
        typeId: Int,
        entryCount: Int,
        config: AaptConfiguration,
        entryValues: List<Pair<AaptEntry, AaptValue>>,
        keyIndices: Map<String, Int>,
        resolveItem: (AaptItem) -> Pair<Int, Int>
    ): ByteArray {
        val offsets = IntArray(entryCount) { -1 }
        val entriesData = LittleEndianWriter(entryValues.size * 20)

        for ((entry, value) in entryValues) {
            if (entry.entryId !in 0 until entryCount) continue
            offsets[entry.entryId] = entriesData.size
            val keyIdx = keyIndices[entry.name] ?: 0
            var baseFlags = 0
            if (entry.isPublic) baseFlags = baseFlags or FLAG_PUBLIC
            if (value.weak) baseFlags = baseFlags or FLAG_WEAK

            val compound = value.compound
            if (compound != null) {
                val parentId: Int
                val mapItems = mutableListOf<Triple<Int, Int, Int>>()
                when (compound) {
                    is AaptCompoundValue.Attribute -> {
                        parentId = 0
                        mapItems += Triple(ATTR_TYPE, AaptResTypes.TYPE_INT_DEC, compound.formatFlags)
                        if (compound.hasMinInt) {
                            mapItems += Triple(ATTR_MIN, AaptResTypes.TYPE_INT_DEC, compound.minInt)
                        }
                        if (compound.hasMaxInt) {
                            mapItems += Triple(ATTR_MAX, AaptResTypes.TYPE_INT_DEC, compound.maxInt)
                        }
                        for (sym in compound.symbols) {
                            val symType = if (sym.type != 0) sym.type else AaptResTypes.TYPE_INT_DEC
                            mapItems += Triple(sym.nameId, symType, sym.value)
                        }
                    }
                    is AaptCompoundValue.Style -> {
                        parentId = compound.parentId
                        for (st in compound.entries) {
                            val (dt, dv) = resolveItem(st.item)
                            mapItems += Triple(st.keyId, dt, dv)
                        }
                    }
                    is AaptCompoundValue.ArrayVal -> {
                        parentId = 0
                        compound.elements.forEachIndexed { idx, elem ->
                            val (dt, dv) = resolveItem(elem)
                            mapItems += Triple(ARRAY_BASE + idx, dt, dv)
                        }
                    }
                    is AaptCompoundValue.Plural -> {
                        parentId = 0
                        for (pl in compound.entries) {
                            val keyId = when (pl.arity) {
                                0 -> PLURAL_ZERO
                                1 -> PLURAL_ONE
                                2 -> PLURAL_TWO
                                3 -> PLURAL_FEW
                                4 -> PLURAL_MANY
                                else -> PLURAL_OTHER
                            }
                            val (dt, dv) = resolveItem(pl.item)
                            mapItems += Triple(keyId, dt, dv)
                        }
                    }
                    AaptCompoundValue.Styleable -> {
                        parentId = 0
                    }
                }
                entriesData.writeU16(16)
                entriesData.writeU16(baseFlags or FLAG_COMPLEX)
                entriesData.writeU32(keyIdx)
                entriesData.writeU32(parentId)
                entriesData.writeU32(mapItems.size)
                for ((nameId, dataType, dataValue) in mapItems) {
                    entriesData.writeU32(nameId)
                    entriesData.writeU16(8)
                    entriesData.writeByte(0)
                    entriesData.writeByte(dataType)
                    entriesData.writeU32(dataValue)
                }
            } else {
                val item = value.item ?: AaptItem.Primitive(AaptResTypes.TYPE_NULL, AaptResTypes.DATA_NULL_UNDEFINED)
                val (dataType, dataValue) = resolveItem(item)
                entriesData.writeU16(8)
                entriesData.writeU16(baseFlags)
                entriesData.writeU32(keyIdx)
                entriesData.writeU16(8)
                entriesData.writeByte(0)
                entriesData.writeByte(dataType)
                entriesData.writeU32(dataValue)
            }
        }
        entriesData.align4()

        val configBytes = encodeResTableConfig(config)
        val headerSize = 20 + configBytes.size
        val entriesStart = headerSize + entryCount * 4
        val dataBytes = entriesData.toByteArray()
        val totalSize = entriesStart + dataBytes.size

        val out = LittleEndianWriter(totalSize)
        out.writeU16(RES_TABLE_TYPE_TYPE)
        out.writeU16(headerSize)
        out.writeU32(totalSize)
        out.writeByte(typeId)
        out.writeByte(0)
        out.writeU16(0)
        out.writeU32(entryCount)
        out.writeU32(entriesStart)
        out.writeBytes(configBytes)
        for (offset in offsets) {
            out.writeU32(offset)
        }
        out.writeBytes(dataBytes)
        return out.toByteArray()
    }

    private fun encodeResTableConfig(c: AaptConfiguration): ByteArray {
        val out = ByteArray(64)
        val w = LittleEndianWriter(64)

        val parsedLocale = parseBcp47Locale(c.locale)

        val screenLong = when (c.screenLayoutLong) {
            1 -> 2
            2 -> 1
            else -> 0
        }
        val screenRound = when (c.screenRound) {
            1 -> 2
            2 -> 1
            else -> 0
        }
        val wideColor = when (c.wideColorGamut) {
            1 -> 2
            2 -> 1
            else -> 0
        }
        val hdr = when (c.hdr) {
            1 -> 2
            2 -> 1
            else -> 0
        }
        val uiNight = when (c.uiModeNight) {
            1 -> 2
            2 -> 1
            else -> 0
        }

        val inputFlags = (c.keysHidden and 0x3) or ((c.navHidden and 0x3) shl 2)
        val screenLayout = (c.screenLayoutSize and 0xF) or ((screenLong and 0x3) shl 4) or ((c.layoutDirection and 0x3) shl 6)
        val uiMode = (c.uiModeType and 0xF) or ((uiNight and 0x3) shl 4)
        val screenLayout2 = screenRound and 0x3
        val colorMode = (wideColor and 0x3) or ((hdr and 0x3) shl 2)

        w.writeU32(64)
        w.writeU16(c.mcc)
        w.writeU16(c.mnc)
        w.writeBytes(parsedLocale.language)
        w.writeBytes(parsedLocale.region)
        w.writeByte(c.orientation)
        w.writeByte(c.touchscreen)
        w.writeU16(c.density)
        w.writeByte(c.keyboard)
        w.writeByte(c.navigation)
        w.writeByte(inputFlags)
        w.writeByte(c.grammaticalGender and 0x3)
        w.writeU16(c.screenWidth)
        w.writeU16(c.screenHeight)
        w.writeU16(c.sdkVersion)
        w.writeU16(c.sdkVersionMinor)
        w.writeByte(screenLayout)
        w.writeByte(uiMode)
        w.writeU16(c.smallestScreenWidthDp)
        w.writeU16(c.screenWidthDp)
        w.writeU16(c.screenHeightDp)
        w.writeBytes(parsedLocale.script)
        w.writeBytes(parsedLocale.variant)
        w.writeByte(screenLayout2)
        w.writeByte(colorMode)
        w.writeU16(0)
        w.writeZeros(8)
        w.writeU32(0)

        val bytes = w.toByteArray()
        bytes.copyInto(out, 0, 0, minOf(bytes.size, 64))
        return out
    }

    private data class PackedLocale(
        val language: ByteArray,
        val region: ByteArray,
        val script: ByteArray,
        val variant: ByteArray
    )

    private fun parseBcp47Locale(locale: String): PackedLocale {
        val lang = ByteArray(2)
        val region = ByteArray(2)
        val script = ByteArray(4)
        val variant = ByteArray(8)
        if (locale.isEmpty()) return PackedLocale(lang, region, script, variant)

        val parts = locale.split('-', '_')
        if (parts.isEmpty()) return PackedLocale(lang, region, script, variant)

        val rawLang = normalizeLegacyLang(parts[0].lowercase())
        packLangOrRegion(rawLang, 'a', lang)

        var idx = 1
        if (idx < parts.size && parts[idx].length == 4 && parts[idx].all { it.isLetter() }) {
            val sc = parts[idx]
            for (i in 0 until 4) script[i] = sc[i].code.toByte()
            idx++
        }
        if (idx < parts.size && ((parts[idx].length == 2 && parts[idx].all { it.isLetter() }) || (parts[idx].length == 3 && parts[idx].all { it.isDigit() }))) {
            val reg = parts[idx].uppercase()
            val base = if (reg.length == 3 && reg[0].isDigit()) '0' else 'A'
            packLangOrRegion(reg, base, region)
            idx++
        }
        if (idx < parts.size) {
            val v = parts[idx]
            for (i in 0 until minOf(v.length, 8)) variant[i] = v[i].code.toByte()
        }
        return PackedLocale(lang, region, script, variant)
    }

    private fun normalizeLegacyLang(lang: String): String = when (lang) {
        "he" -> "iw"
        "id" -> "in"
        "yi" -> "ji"
        else -> lang
    }

    private fun packLangOrRegion(value: String, base: Char, out: ByteArray) {
        if (value.length == 2) {
            out[0] = value[0].code.toByte()
            out[1] = value[1].code.toByte()
        } else if (value.length == 3) {
            val first = (value[0].code - base.code) and 0x7F
            val second = (value[1].code - base.code) and 0x7F
            val third = (value[2].code - base.code) and 0x7F
            out[0] = (0x80 or (third shl 2) or (second ushr 3)).toByte()
            out[1] = (((second and 0x07) shl 5) or first).toByte()
        }
    }

    private fun computeConfigDiffMask(configs: List<AaptConfiguration>): Int {
        var diff = 0
        val first = configs.first()
        for (i in 1 until configs.size) {
            val c = configs[i]
            if (c.mcc != first.mcc) diff = diff or 0x0001
            if (c.mnc != first.mnc) diff = diff or 0x0002
            if (c.locale != first.locale) diff = diff or 0x0004
            if (c.touchscreen != first.touchscreen) diff = diff or 0x0008
            if (c.keyboard != first.keyboard) diff = diff or 0x0010
            if (c.keysHidden != first.keysHidden || c.navHidden != first.navHidden) diff = diff or 0x0020
            if (c.navigation != first.navigation) diff = diff or 0x0040
            if (c.orientation != first.orientation) diff = diff or 0x0080
            if (c.screenLayoutSize != first.screenLayoutSize || c.screenLayoutLong != first.screenLayoutLong) diff = diff or 0x0100
            if (c.uiModeType != first.uiModeType || c.uiModeNight != first.uiModeNight) diff = diff or 0x0200
            if (c.screenWidthDp != first.screenWidthDp || c.screenHeightDp != first.screenHeightDp) diff = diff or 0x0400
            if (c.smallestScreenWidthDp != first.smallestScreenWidthDp) diff = diff or 0x0800
            if (c.density != first.density) diff = diff or 0x1000
            if (c.layoutDirection != first.layoutDirection) diff = diff or 0x2000
            if (c.sdkVersion != first.sdkVersion) diff = diff or 0x4000
            if (c.wideColorGamut != first.wideColorGamut || c.hdr != first.hdr) diff = diff or 0x4000
        }
        return diff
    }
}
