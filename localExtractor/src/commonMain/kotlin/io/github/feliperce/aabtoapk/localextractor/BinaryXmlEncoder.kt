package io.github.feliperce.aabtoapk.localextractor

object BinaryXmlEncoder {
    private const val RES_XML_TYPE = 0x0003
    private const val RES_XML_RESOURCE_MAP_TYPE = 0x0180
    private const val RES_XML_START_NAMESPACE_TYPE = 0x0100
    private const val RES_XML_END_NAMESPACE_TYPE = 0x0101
    private const val RES_XML_START_ELEMENT_TYPE = 0x0102
    private const val RES_XML_END_ELEMENT_TYPE = 0x0103
    private const val RES_XML_CDATA_TYPE = 0x0104

    private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    private const val ATTR_IS_SPLIT_REQUIRED = "isSplitRequired"
    private const val ATTR_NAME = "name"
    private const val META_SPLITS_REQUIRED = "com.android.vending.splits.required"

    fun encode(rootNode: AaptXmlNode, sanitizeManifestForUniversalApk: Boolean = false): ByteArray {
        val effectiveRoot = if (sanitizeManifestForUniversalApk) {
            sanitizeUniversalManifest(rootNode)
        } else {
            rootNode
        }

        val resourceIds = LinkedHashMap<Pair<String, Int>, Int>()
        collectResourceMappedAttributes(effectiveRoot, resourceIds)

        val pool = StringPoolEncoder()
        val resourceMapIds = IntArray(resourceIds.size)
        val resAttrToPoolIndex = HashMap<Pair<String, Int>, Int>()

        var slot = 0
        for ((key, _) in resourceIds) {
            val poolIdx = pool.addPlainDedicated(key.first)
            resAttrToPoolIndex[key] = poolIdx
            resourceMapIds[slot++] = key.second
        }

        fun addOptionalString(value: String): Int {
            if (value.isEmpty()) return -1
            return pool.addPlain(value)
        }

        fun attrNamePoolIndex(attr: AaptXmlAttribute): Int {
            return if (attr.resourceId != 0) {
                resAttrToPoolIndex[attr.name to attr.resourceId] ?: pool.addPlain(attr.name)
            } else {
                pool.addPlain(attr.name)
            }
        }

        val events = LittleEndianWriter(1024)

        fun writeTypedValue(item: AaptItem?, fallbackRawValue: String) {
            if (item == null) {
                val strIdx = pool.addPlain(fallbackRawValue)
                events.writeU16(8)
                events.writeByte(0)
                events.writeByte(AaptResTypes.TYPE_STRING)
                events.writeU32(strIdx)
                return
            }
            when (item) {
                is AaptItem.Reference -> {
                    val dataType = when {
                        item.isDynamic && item.refType == 1 -> AaptResTypes.TYPE_DYNAMIC_ATTRIBUTE
                        item.isDynamic -> AaptResTypes.TYPE_DYNAMIC_REFERENCE
                        item.refType == 1 -> AaptResTypes.TYPE_ATTRIBUTE
                        else -> AaptResTypes.TYPE_REFERENCE
                    }
                    events.writeU16(8)
                    events.writeByte(0)
                    events.writeByte(dataType)
                    events.writeU32(item.id)
                }
                is AaptItem.Str -> {
                    val strIdx = pool.addPlain(item.value)
                    events.writeU16(8)
                    events.writeByte(0)
                    events.writeByte(AaptResTypes.TYPE_STRING)
                    events.writeU32(strIdx)
                }
                is AaptItem.RawStr -> {
                    val strIdx = pool.addPlain(item.value)
                    events.writeU16(8)
                    events.writeByte(0)
                    events.writeByte(AaptResTypes.TYPE_STRING)
                    events.writeU32(strIdx)
                }
                is AaptItem.StyledStr -> {
                    val strIdx = pool.addPlain(item.value)
                    events.writeU16(8)
                    events.writeByte(0)
                    events.writeByte(AaptResTypes.TYPE_STRING)
                    events.writeU32(strIdx)
                }
                is AaptItem.FileRef -> {
                    val strIdx = pool.addPlain(item.path)
                    events.writeU16(8)
                    events.writeByte(0)
                    events.writeByte(AaptResTypes.TYPE_STRING)
                    events.writeU32(strIdx)
                }
                is AaptItem.Id -> {
                    events.writeU16(8)
                    events.writeByte(0)
                    events.writeByte(AaptResTypes.TYPE_INT_BOOLEAN)
                    events.writeU32(0)
                }
                is AaptItem.Primitive -> {
                    events.writeU16(8)
                    events.writeByte(0)
                    events.writeByte(item.dataType)
                    events.writeU32(item.data)
                }
            }
        }

        fun emitNode(node: AaptXmlNode) {
            val text = node.text
            if (text != null) {
                if (text.isNotEmpty()) {
                    val dataIdx = pool.addPlain(text)
                    events.writeU16(RES_XML_CDATA_TYPE)
                    events.writeU16(16)
                    events.writeU32(28)
                    events.writeU32(0)
                    events.writeU32(-1)
                    events.writeU32(dataIdx)
                    events.writeU16(8)
                    events.writeByte(0)
                    events.writeByte(AaptResTypes.TYPE_NULL)
                    events.writeU32(0)
                }
                return
            }
            val el = node.element ?: return

            for (ns in el.namespaceDeclarations) {
                val prefixIdx = pool.addPlain(ns.prefix)
                val uriIdx = pool.addPlain(ns.uri)
                events.writeU16(RES_XML_START_NAMESPACE_TYPE)
                events.writeU16(16)
                events.writeU32(24)
                events.writeU32(0)
                events.writeU32(-1)
                events.writeU32(prefixIdx)
                events.writeU32(uriIdx)
            }

            val sortedAttrs = el.attributes.sortedWith(
                compareBy<AaptXmlAttribute>(
                    { if (it.resourceId != 0) 0 else 1 },
                    { it.resourceId.toUInt() },
                    { it.namespaceUri },
                    { it.name }
                )
            )

            var idIndex = 0
            var classIndex = 0
            var styleIndex = 0
            sortedAttrs.forEachIndexed { idx, attr ->
                if (attr.namespaceUri.isEmpty()) {
                    when (attr.name) {
                        "id" -> idIndex = idx + 1
                        "class" -> classIndex = idx + 1
                        "style" -> styleIndex = idx + 1
                    }
                }
            }

            val elNsIdx = addOptionalString(el.namespaceUri)
            val elNameIdx = pool.addPlain(el.name)
            val startChunkSize = 36 + sortedAttrs.size * 20

            events.writeU16(RES_XML_START_ELEMENT_TYPE)
            events.writeU16(16)
            events.writeU32(startChunkSize)
            events.writeU32(0)
            events.writeU32(-1)
            events.writeU32(elNsIdx)
            events.writeU32(elNameIdx)
            events.writeU16(20)
            events.writeU16(20)
            events.writeU16(sortedAttrs.size)
            events.writeU16(idIndex)
            events.writeU16(classIndex)
            events.writeU16(styleIndex)

            for (attr in sortedAttrs) {
                val attrNsIdx = addOptionalString(attr.namespaceUri)
                val attrNameIdx = attrNamePoolIndex(attr)
                val rawValueIdx = when (val ci = attr.compiledItem) {
                    null -> pool.addPlain(attr.value)
                    is AaptItem.Str -> pool.addPlain(ci.value)
                    is AaptItem.RawStr -> pool.addPlain(ci.value)
                    is AaptItem.StyledStr -> pool.addPlain(ci.value)
                    is AaptItem.FileRef -> pool.addPlain(ci.path)
                    else -> if (attr.value.isNotEmpty()) pool.addPlain(attr.value) else -1
                }
                events.writeU32(attrNsIdx)
                events.writeU32(attrNameIdx)
                events.writeU32(rawValueIdx)
                writeTypedValue(attr.compiledItem, attr.value)
            }

            for (child in el.children) {
                emitNode(child)
            }

            events.writeU16(RES_XML_END_ELEMENT_TYPE)
            events.writeU16(16)
            events.writeU32(24)
            events.writeU32(0)
            events.writeU32(-1)
            events.writeU32(elNsIdx)
            events.writeU32(elNameIdx)

            for (i in el.namespaceDeclarations.lastIndex downTo 0) {
                val ns = el.namespaceDeclarations[i]
                val prefixIdx = pool.addPlain(ns.prefix)
                val uriIdx = pool.addPlain(ns.uri)
                events.writeU16(RES_XML_END_NAMESPACE_TYPE)
                events.writeU16(16)
                events.writeU32(24)
                events.writeU32(0)
                events.writeU32(-1)
                events.writeU32(prefixIdx)
                events.writeU32(uriIdx)
            }
        }

        emitNode(effectiveRoot)

        val stringPoolBytes = pool.encode()
        val resMapChunkSize = if (resourceMapIds.isNotEmpty()) 8 + resourceMapIds.size * 4 else 0
        val eventsBytes = events.toByteArray()
        val totalSize = 8 + stringPoolBytes.size + resMapChunkSize + eventsBytes.size

        val out = LittleEndianWriter(totalSize)
        out.writeU16(RES_XML_TYPE)
        out.writeU16(8)
        out.writeU32(totalSize)
        out.writeBytes(stringPoolBytes)
        if (resourceMapIds.isNotEmpty()) {
            out.writeU16(RES_XML_RESOURCE_MAP_TYPE)
            out.writeU16(8)
            out.writeU32(resMapChunkSize)
            for (id in resourceMapIds) {
                out.writeU32(id)
            }
        }
        out.writeBytes(eventsBytes)
        return out.toByteArray()
    }

    private fun collectResourceMappedAttributes(
        node: AaptXmlNode,
        out: LinkedHashMap<Pair<String, Int>, Int>
    ) {
        val el = node.element ?: return
        for (attr in el.attributes) {
            if (attr.resourceId != 0) {
                out[attr.name to attr.resourceId] = attr.resourceId
            }
        }
        for (child in el.children) {
            collectResourceMappedAttributes(child, out)
        }
    }

    private fun sanitizeUniversalManifest(root: AaptXmlNode): AaptXmlNode {
        val rootEl = root.element ?: return root
        val cleanedChildren = rootEl.children.map { child ->
            val el = child.element
            if (el != null && el.name == "application") {
                val cleanedAttrs = el.attributes.filterNot {
                    it.namespaceUri == ANDROID_NS && it.name == ATTR_IS_SPLIT_REQUIRED
                }
                val cleanedAppChildren = el.children.filterNot { sub ->
                    val subEl = sub.element
                    subEl != null &&
                        subEl.name == "meta-data" &&
                        subEl.attributes.any { attr ->
                            attr.namespaceUri == ANDROID_NS &&
                                attr.name == ATTR_NAME &&
                                attr.value == META_SPLITS_REQUIRED
                        }
                }
                child.copy(
                    element = el.copy(
                        attributes = cleanedAttrs,
                        children = cleanedAppChildren
                    )
                )
            } else {
                child
            }
        }
        val cleanedRootAttrs = rootEl.attributes.filterNot {
            it.namespaceUri == ANDROID_NS && it.name == ATTR_IS_SPLIT_REQUIRED
        }
        return root.copy(
            element = rootEl.copy(
                attributes = cleanedRootAttrs,
                children = cleanedChildren
            )
        )
    }
}
