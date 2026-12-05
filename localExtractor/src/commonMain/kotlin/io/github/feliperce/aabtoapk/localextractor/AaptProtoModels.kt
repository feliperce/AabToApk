package io.github.feliperce.aabtoapk.localextractor

data class AaptResourceTable(
    val packages: List<AaptPackage>
)

data class AaptPackage(
    val packageId: Int,
    val packageName: String,
    val types: List<AaptType>
)

data class AaptType(
    val typeId: Int,
    val name: String,
    val entries: List<AaptEntry>
)

data class AaptEntry(
    val entryId: Int,
    val name: String,
    val isPublic: Boolean,
    val configValues: List<AaptConfigValue>
)

data class AaptConfigValue(
    val config: AaptConfiguration,
    val value: AaptValue
)

data class AaptConfiguration(
    val mcc: Int = 0,
    val mnc: Int = 0,
    val locale: String = "",
    val layoutDirection: Int = 0,
    val screenWidth: Int = 0,
    val screenHeight: Int = 0,
    val screenWidthDp: Int = 0,
    val screenHeightDp: Int = 0,
    val smallestScreenWidthDp: Int = 0,
    val screenLayoutSize: Int = 0,
    val screenLayoutLong: Int = 0,
    val screenRound: Int = 0,
    val wideColorGamut: Int = 0,
    val hdr: Int = 0,
    val orientation: Int = 0,
    val uiModeType: Int = 0,
    val uiModeNight: Int = 0,
    val density: Int = 0,
    val touchscreen: Int = 0,
    val keysHidden: Int = 0,
    val keyboard: Int = 0,
    val navHidden: Int = 0,
    val navigation: Int = 0,
    val sdkVersion: Int = 0,
    val sdkVersionMinor: Int = 0,
    val grammaticalGender: Int = 0
)

data class AaptValue(
    val weak: Boolean = false,
    val item: AaptItem? = null,
    val compound: AaptCompoundValue? = null
)

sealed class AaptItem {
    data class Reference(
        val refType: Int,
        val id: Int,
        val isDynamic: Boolean
    ) : AaptItem()

    data class Str(val value: String) : AaptItem()
    data class RawStr(val value: String) : AaptItem()
    data class StyledStr(val value: String, val spans: List<AaptSpan>) : AaptItem()
    data class FileRef(val path: String, val fileType: Int) : AaptItem()
    data object Id : AaptItem()
    data class Primitive(val dataType: Int, val data: Int) : AaptItem()
}

data class AaptSpan(
    val tag: String,
    val firstChar: Int,
    val lastChar: Int
)

sealed class AaptCompoundValue {
    data class Attribute(
        val formatFlags: Int,
        val minInt: Int,
        val maxInt: Int,
        val hasMinInt: Boolean,
        val hasMaxInt: Boolean,
        val symbols: List<AttributeSymbol>
    ) : AaptCompoundValue()

    data class Style(
        val parentId: Int,
        val entries: List<StyleEntry>
    ) : AaptCompoundValue()

    data object Styleable : AaptCompoundValue()

    data class ArrayVal(val elements: List<AaptItem>) : AaptCompoundValue()

    data class Plural(val entries: List<PluralEntry>) : AaptCompoundValue()
}

data class AttributeSymbol(
    val nameId: Int,
    val value: Int,
    val type: Int
)

data class StyleEntry(
    val keyId: Int,
    val item: AaptItem
)

data class PluralEntry(
    val arity: Int,
    val item: AaptItem
)

data class AaptXmlNode(
    val element: AaptXmlElement? = null,
    val text: String? = null
)

data class AaptXmlNamespace(
    val prefix: String,
    val uri: String
)

data class AaptXmlAttribute(
    val namespaceUri: String,
    val name: String,
    val value: String,
    val resourceId: Int,
    val compiledItem: AaptItem?
)

data class AaptXmlElement(
    val namespaceDeclarations: List<AaptXmlNamespace>,
    val namespaceUri: String,
    val name: String,
    val attributes: List<AaptXmlAttribute>,
    val children: List<AaptXmlNode>
)

object AaptResTypes {
    const val TYPE_NULL = 0x00
    const val TYPE_REFERENCE = 0x01
    const val TYPE_ATTRIBUTE = 0x02
    const val TYPE_STRING = 0x03
    const val TYPE_FLOAT = 0x04
    const val TYPE_DIMENSION = 0x05
    const val TYPE_FRACTION = 0x06
    const val TYPE_DYNAMIC_REFERENCE = 0x07
    const val TYPE_DYNAMIC_ATTRIBUTE = 0x08
    const val TYPE_INT_DEC = 0x10
    const val TYPE_INT_HEX = 0x11
    const val TYPE_INT_BOOLEAN = 0x12
    const val TYPE_INT_COLOR_ARGB8 = 0x1C
    const val TYPE_INT_COLOR_RGB8 = 0x1D
    const val TYPE_INT_COLOR_ARGB4 = 0x1E
    const val TYPE_INT_COLOR_RGB4 = 0x1F

    const val DATA_NULL_UNDEFINED = 0
    const val DATA_NULL_EMPTY = 1

    const val FILE_TYPE_PROTO_XML = 3
}

object AaptProtoParser {

    fun parseResourceTable(bytes: ByteArray): AaptResourceTable {
        val reader = ProtoReader(bytes)
        val packages = mutableListOf<AaptPackage>()
        while (reader.hasNext()) {
            val tag = reader.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                2 -> packages += reader.readSubMessage(::parsePackage)
                else -> reader.skipField(wire)
            }
        }
        return AaptResourceTable(packages)
    }

    fun collectProtoXmlPaths(table: AaptResourceTable): Set<String> {
        val paths = HashSet<String>()
        for (pkg in table.packages) {
            for (type in pkg.types) {
                for (entry in type.entries) {
                    for (cv in entry.configValues) {
                        val item = cv.value.item
                        if (item is AaptItem.FileRef && item.fileType == AaptResTypes.FILE_TYPE_PROTO_XML) {
                            paths += item.path
                        }
                    }
                }
            }
        }
        return paths
    }

    private fun parsePackage(r: ProtoReader): AaptPackage {
        var packageId = 0
        var packageName = ""
        val types = mutableListOf<AaptType>()
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> packageId = r.readSubMessage(::parseSingleId)
                2 -> packageName = r.readString()
                3 -> types += r.readSubMessage(::parseType)
                else -> r.skipField(wire)
            }
        }
        return AaptPackage(packageId, packageName, types)
    }

    private fun parseType(r: ProtoReader): AaptType {
        var typeId = 0
        var name = ""
        val entries = mutableListOf<AaptEntry>()
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> typeId = r.readSubMessage(::parseSingleId)
                2 -> name = r.readString()
                3 -> entries += r.readSubMessage(::parseEntry)
                else -> r.skipField(wire)
            }
        }
        return AaptType(typeId, name, entries)
    }

    private fun parseEntry(r: ProtoReader): AaptEntry {
        var entryId = 0
        var name = ""
        var isPublic = false
        val configValues = mutableListOf<AaptConfigValue>()
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> entryId = r.readSubMessage(::parseSingleId)
                2 -> name = r.readString()
                3 -> isPublic = r.readSubMessage(::parseVisibilityIsPublic)
                6 -> configValues += r.readSubMessage(::parseConfigValue)
                else -> r.skipField(wire)
            }
        }
        return AaptEntry(entryId, name, isPublic, configValues)
    }

    private fun parseSingleId(r: ProtoReader): Int {
        var id = 0
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> id = r.readVarint32()
                else -> r.skipField(wire)
            }
        }
        return id
    }

    private fun parseVisibilityIsPublic(r: ProtoReader): Boolean {
        var level = 0
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> level = r.readVarint32()
                else -> r.skipField(wire)
            }
        }
        return level == 2
    }

    private fun parseConfigValue(r: ProtoReader): AaptConfigValue {
        var config = AaptConfiguration()
        var value = AaptValue()
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> config = r.readSubMessage(::parseConfiguration)
                2 -> value = r.readSubMessage(::parseValue)
                else -> r.skipField(wire)
            }
        }
        return AaptConfigValue(config, value)
    }

    private fun parseConfiguration(r: ProtoReader): AaptConfiguration {
        var mcc = 0
        var mnc = 0
        var locale = ""
        var layoutDirection = 0
        var screenWidth = 0
        var screenHeight = 0
        var screenWidthDp = 0
        var screenHeightDp = 0
        var smallestScreenWidthDp = 0
        var screenLayoutSize = 0
        var screenLayoutLong = 0
        var screenRound = 0
        var wideColorGamut = 0
        var hdr = 0
        var orientation = 0
        var uiModeType = 0
        var uiModeNight = 0
        var density = 0
        var touchscreen = 0
        var keysHidden = 0
        var keyboard = 0
        var navHidden = 0
        var navigation = 0
        var sdkVersion = 0
        var sdkVersionMinor = 0
        var grammaticalGender = 0
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> mcc = r.readVarint32()
                2 -> mnc = r.readVarint32()
                3 -> locale = r.readString()
                4 -> layoutDirection = r.readVarint32()
                5 -> screenWidth = r.readVarint32()
                6 -> screenHeight = r.readVarint32()
                7 -> screenWidthDp = r.readVarint32()
                8 -> screenHeightDp = r.readVarint32()
                9 -> smallestScreenWidthDp = r.readVarint32()
                10 -> screenLayoutSize = r.readVarint32()
                11 -> screenLayoutLong = r.readVarint32()
                12 -> screenRound = r.readVarint32()
                13 -> wideColorGamut = r.readVarint32()
                14 -> hdr = r.readVarint32()
                15 -> orientation = r.readVarint32()
                16 -> uiModeType = r.readVarint32()
                17 -> uiModeNight = r.readVarint32()
                18 -> density = r.readVarint32()
                19 -> touchscreen = r.readVarint32()
                20 -> keysHidden = r.readVarint32()
                21 -> keyboard = r.readVarint32()
                22 -> navHidden = r.readVarint32()
                23 -> navigation = r.readVarint32()
                24 -> sdkVersion = r.readVarint32()
                26 -> grammaticalGender = r.readVarint32()
                27 -> sdkVersionMinor = r.readVarint32()
                else -> r.skipField(wire)
            }
        }
        return AaptConfiguration(
            mcc = mcc,
            mnc = mnc,
            locale = locale,
            layoutDirection = layoutDirection,
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            screenWidthDp = screenWidthDp,
            screenHeightDp = screenHeightDp,
            smallestScreenWidthDp = smallestScreenWidthDp,
            screenLayoutSize = screenLayoutSize,
            screenLayoutLong = screenLayoutLong,
            screenRound = screenRound,
            wideColorGamut = wideColorGamut,
            hdr = hdr,
            orientation = orientation,
            uiModeType = uiModeType,
            uiModeNight = uiModeNight,
            density = density,
            touchscreen = touchscreen,
            keysHidden = keysHidden,
            keyboard = keyboard,
            navHidden = navHidden,
            navigation = navigation,
            sdkVersion = sdkVersion,
            sdkVersionMinor = sdkVersionMinor,
            grammaticalGender = grammaticalGender
        )
    }

    private fun parseValue(r: ProtoReader): AaptValue {
        var weak = false
        var item: AaptItem? = null
        var compound: AaptCompoundValue? = null
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                3 -> weak = r.readBool()
                4 -> item = r.readSubMessage(::parseItem)
                5 -> compound = r.readSubMessage(::parseCompoundValue)
                else -> r.skipField(wire)
            }
        }
        return AaptValue(weak, item, compound)
    }

    private fun parseItem(r: ProtoReader): AaptItem {
        var result: AaptItem = AaptItem.Primitive(AaptResTypes.TYPE_NULL, AaptResTypes.DATA_NULL_UNDEFINED)
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> result = r.readSubMessage(::parseReference)
                2 -> result = AaptItem.Str(r.readSubMessage(::parseSingleString))
                3 -> result = AaptItem.RawStr(r.readSubMessage(::parseSingleString))
                4 -> result = r.readSubMessage(::parseStyledString)
                5 -> result = r.readSubMessage(::parseFileReference)
                6 -> {
                    r.skipField(wire)
                    result = AaptItem.Id
                }
                7 -> result = r.readSubMessage(::parsePrimitive)
                else -> r.skipField(wire)
            }
        }
        return result
    }

    private fun parseReference(r: ProtoReader): AaptItem.Reference {
        var refType = 0
        var id = 0
        var isDynamic = false
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> refType = r.readVarint32()
                2 -> id = r.readVarint32()
                5 -> isDynamic = r.readSubMessage(::parseBoolValue)
                else -> r.skipField(wire)
            }
        }
        return AaptItem.Reference(refType, id, isDynamic)
    }

    private fun parseBoolValue(r: ProtoReader): Boolean {
        var v = false
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> v = r.readBool()
                else -> r.skipField(wire)
            }
        }
        return v
    }

    private fun parseSingleString(r: ProtoReader): String {
        var value = ""
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> value = r.readString()
                else -> r.skipField(wire)
            }
        }
        return value
    }

    private fun parseStyledString(r: ProtoReader): AaptItem.StyledStr {
        var value = ""
        val spans = mutableListOf<AaptSpan>()
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> value = r.readString()
                2 -> spans += r.readSubMessage(::parseSpan)
                else -> r.skipField(wire)
            }
        }
        return AaptItem.StyledStr(value, spans)
    }

    private fun parseSpan(r: ProtoReader): AaptSpan {
        var tagStr = ""
        var firstChar = 0
        var lastChar = 0
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> tagStr = r.readString()
                2 -> firstChar = r.readVarint32()
                3 -> lastChar = r.readVarint32()
                else -> r.skipField(wire)
            }
        }
        return AaptSpan(tagStr, firstChar, lastChar)
    }

    private fun parseFileReference(r: ProtoReader): AaptItem.FileRef {
        var path = ""
        var fileType = 0
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> path = r.readString()
                2 -> fileType = r.readVarint32()
                else -> r.skipField(wire)
            }
        }
        return AaptItem.FileRef(path, fileType)
    }

    private fun parsePrimitive(r: ProtoReader): AaptItem.Primitive {
        var dataType = AaptResTypes.TYPE_NULL
        var data = AaptResTypes.DATA_NULL_UNDEFINED
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> {
                    r.skipField(wire)
                    dataType = AaptResTypes.TYPE_NULL
                    data = AaptResTypes.DATA_NULL_UNDEFINED
                }
                2 -> {
                    r.skipField(wire)
                    dataType = AaptResTypes.TYPE_NULL
                    data = AaptResTypes.DATA_NULL_EMPTY
                }
                3 -> {
                    dataType = AaptResTypes.TYPE_FLOAT
                    data = r.readFixed32()
                }
                4 -> {
                    dataType = AaptResTypes.TYPE_DIMENSION
                    data = r.readFixed32()
                }
                5 -> {
                    dataType = AaptResTypes.TYPE_FRACTION
                    data = r.readFixed32()
                }
                6 -> {
                    dataType = AaptResTypes.TYPE_INT_DEC
                    data = r.readVarint32()
                }
                7 -> {
                    dataType = AaptResTypes.TYPE_INT_HEX
                    data = r.readVarint32()
                }
                8 -> {
                    dataType = AaptResTypes.TYPE_INT_BOOLEAN
                    data = if (r.readBool()) -1 else 0
                }
                9 -> {
                    dataType = AaptResTypes.TYPE_INT_COLOR_ARGB8
                    data = r.readVarint32()
                }
                10 -> {
                    dataType = AaptResTypes.TYPE_INT_COLOR_RGB8
                    data = r.readVarint32()
                }
                11 -> {
                    dataType = AaptResTypes.TYPE_INT_COLOR_ARGB4
                    data = r.readVarint32()
                }
                12 -> {
                    dataType = AaptResTypes.TYPE_INT_COLOR_RGB4
                    data = r.readVarint32()
                }
                13 -> {
                    dataType = AaptResTypes.TYPE_DIMENSION
                    data = r.readVarint32()
                }
                14 -> {
                    dataType = AaptResTypes.TYPE_FRACTION
                    data = r.readVarint32()
                }
                else -> r.skipField(wire)
            }
        }
        return AaptItem.Primitive(dataType, data)
    }

    private fun parseCompoundValue(r: ProtoReader): AaptCompoundValue? {
        var result: AaptCompoundValue? = null
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> result = r.readSubMessage(::parseAttribute)
                2 -> result = r.readSubMessage(::parseStyle)
                3 -> {
                    r.skipField(wire)
                    result = AaptCompoundValue.Styleable
                }
                4 -> result = r.readSubMessage(::parseArray)
                5 -> result = r.readSubMessage(::parsePlural)
                else -> r.skipField(wire)
            }
        }
        return result
    }

    private fun parseAttribute(r: ProtoReader): AaptCompoundValue.Attribute {
        var formatFlags = 0
        var minInt = 0
        var maxInt = 0
        var hasMin = false
        var hasMax = false
        val symbols = mutableListOf<AttributeSymbol>()
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> formatFlags = r.readVarint32()
                2 -> {
                    minInt = r.readVarint32()
                    hasMin = true
                }
                3 -> {
                    maxInt = r.readVarint32()
                    hasMax = true
                }
                4 -> symbols += r.readSubMessage(::parseAttributeSymbol)
                else -> r.skipField(wire)
            }
        }
        return AaptCompoundValue.Attribute(formatFlags, minInt, maxInt, hasMin, hasMax, symbols)
    }

    private fun parseAttributeSymbol(r: ProtoReader): AttributeSymbol {
        var nameId = 0
        var value = 0
        var type = 0
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                3 -> nameId = r.readSubMessage(::parseReference).id
                4 -> value = r.readVarint32()
                5 -> type = r.readVarint32()
                else -> r.skipField(wire)
            }
        }
        return AttributeSymbol(nameId, value, type)
    }

    private fun parseStyle(r: ProtoReader): AaptCompoundValue.Style {
        var parentId = 0
        val entries = mutableListOf<StyleEntry>()
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> parentId = r.readSubMessage(::parseReference).id
                3 -> entries += r.readSubMessage(::parseStyleEntry)
                else -> r.skipField(wire)
            }
        }
        return AaptCompoundValue.Style(parentId, entries)
    }

    private fun parseStyleEntry(r: ProtoReader): StyleEntry {
        var keyId = 0
        var item: AaptItem = AaptItem.Primitive(AaptResTypes.TYPE_NULL, AaptResTypes.DATA_NULL_UNDEFINED)
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                3 -> keyId = r.readSubMessage(::parseReference).id
                4 -> item = r.readSubMessage(::parseItem)
                else -> r.skipField(wire)
            }
        }
        return StyleEntry(keyId, item)
    }

    private fun parseArray(r: ProtoReader): AaptCompoundValue.ArrayVal {
        val elements = mutableListOf<AaptItem>()
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> elements += r.readSubMessage(::parseArrayElement)
                else -> r.skipField(wire)
            }
        }
        return AaptCompoundValue.ArrayVal(elements)
    }

    private fun parseArrayElement(r: ProtoReader): AaptItem {
        var item: AaptItem = AaptItem.Primitive(AaptResTypes.TYPE_NULL, AaptResTypes.DATA_NULL_UNDEFINED)
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                3 -> item = r.readSubMessage(::parseItem)
                else -> r.skipField(wire)
            }
        }
        return item
    }

    private fun parsePlural(r: ProtoReader): AaptCompoundValue.Plural {
        val entries = mutableListOf<PluralEntry>()
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> entries += r.readSubMessage(::parsePluralEntry)
                else -> r.skipField(wire)
            }
        }
        return AaptCompoundValue.Plural(entries)
    }

    private fun parsePluralEntry(r: ProtoReader): PluralEntry {
        var arity = 5
        var item: AaptItem = AaptItem.Primitive(AaptResTypes.TYPE_NULL, AaptResTypes.DATA_NULL_UNDEFINED)
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                3 -> arity = r.readVarint32()
                4 -> item = r.readSubMessage(::parseItem)
                else -> r.skipField(wire)
            }
        }
        return PluralEntry(arity, item)
    }

    fun parseXmlNode(bytes: ByteArray): AaptXmlNode = parseXmlNodeReader(ProtoReader(bytes))

    private fun parseXmlNodeReader(r: ProtoReader): AaptXmlNode {
        var element: AaptXmlElement? = null
        var text: String? = null
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> element = r.readSubMessage(::parseXmlElement)
                2 -> text = r.readString()
                else -> r.skipField(wire)
            }
        }
        return AaptXmlNode(element, text)
    }

    private fun parseXmlElement(r: ProtoReader): AaptXmlElement {
        val namespaces = mutableListOf<AaptXmlNamespace>()
        var namespaceUri = ""
        var name = ""
        val attributes = mutableListOf<AaptXmlAttribute>()
        val children = mutableListOf<AaptXmlNode>()
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> namespaces += r.readSubMessage(::parseXmlNamespace)
                2 -> namespaceUri = r.readString()
                3 -> name = r.readString()
                4 -> attributes += r.readSubMessage(::parseXmlAttribute)
                5 -> children += r.readSubMessage(::parseXmlNodeReader)
                else -> r.skipField(wire)
            }
        }
        return AaptXmlElement(namespaces, namespaceUri, name, attributes, children)
    }

    private fun parseXmlNamespace(r: ProtoReader): AaptXmlNamespace {
        var prefix = ""
        var uri = ""
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> prefix = r.readString()
                2 -> uri = r.readString()
                else -> r.skipField(wire)
            }
        }
        return AaptXmlNamespace(prefix, uri)
    }

    private fun parseXmlAttribute(r: ProtoReader): AaptXmlAttribute {
        var namespaceUri = ""
        var name = ""
        var value = ""
        var resourceId = 0
        var compiledItem: AaptItem? = null
        while (r.hasNext()) {
            val tag = r.readTag()
            val field = tag ushr 3
            val wire = tag and 7
            when (field) {
                1 -> namespaceUri = r.readString()
                2 -> name = r.readString()
                3 -> value = r.readString()
                5 -> resourceId = r.readVarint32()
                6 -> compiledItem = r.readSubMessage(::parseItem)
                else -> r.skipField(wire)
            }
        }
        return AaptXmlAttribute(namespaceUri, name, value, resourceId, compiledItem)
    }
}
