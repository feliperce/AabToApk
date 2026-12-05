package io.github.feliperce.aabtoapk.localextractor

import kotlinx.coroutines.yield

enum class LocalConversionStage {
    READING_AAB,
    CONVERTING_RESOURCES,
    CONVERTING_XML,
    PACKAGING_APK,
    SIGNING_APK
}

data class LocalConversionProgress(
    val stage: LocalConversionStage,
    val fraction: Float
)

data class LocalConversionResult(
    val apkBytes: ByteArray,
    val convertedXmlCount: Int,
    val totalEntries: Int
)

object LocalAabToApkConverter {

    private const val NATIVE_LIB_ALIGNMENT = 16384

    suspend fun convert(
        aabBytes: ByteArray,
        signingKey: SigningKeyMaterial = DebugSigningKey.create(),
        onProgress: (LocalConversionProgress) -> Unit = {}
    ): LocalConversionResult {
        onProgress(LocalConversionProgress(LocalConversionStage.READING_AAB, 0.05f))
        yield()

        val entries = ZipReader.readEntries(aabBytes)
        val unsupportedModules = entries.asSequence()
            .map { it.name }
            .filter { it.endsWith("/manifest/AndroidManifest.xml") && it.count { char -> char == '/' } == 2 }
            .map { it.substringBefore('/') }
            .filter { it != "base" }
            .distinct()
            .sorted()
            .toList()
        if (unsupportedModules.isNotEmpty()) {
            throw IllegalArgumentException(
                "This bundle contains dynamic feature modules (${unsupportedModules.joinToString()}), " +
                    "which local extraction does not support."
            )
        }
        val resourcesPbEntry = entries.firstOrNull { it.name == "base/resources.pb" }
            ?: throw IllegalArgumentException("Invalid AAB: missing base/resources.pb")
        val manifestEntry = entries.firstOrNull { it.name == "base/manifest/AndroidManifest.xml" }
            ?: throw IllegalArgumentException("Invalid AAB: missing base/manifest/AndroidManifest.xml")

        onProgress(LocalConversionProgress(LocalConversionStage.CONVERTING_RESOURCES, 0.15f))
        yield()

        val resourcesPbBytes = extractUncompressed(aabBytes, resourcesPbEntry)
        val resourceTable = AaptProtoParser.parseResourceTable(resourcesPbBytes)
        val protoXmlPaths = AaptProtoParser.collectProtoXmlPaths(resourceTable)
        val arscBytes = ArscEncoder.encode(resourceTable)

        onProgress(LocalConversionProgress(LocalConversionStage.CONVERTING_XML, 0.30f))
        yield()

        val manifestProtoBytes = extractUncompressed(aabBytes, manifestEntry)
        val manifestXmlBytes = BinaryXmlEncoder.encode(
            rootNode = AaptProtoParser.parseXmlNode(manifestProtoBytes),
            sanitizeManifestForUniversalApk = true
        )
        val manifestDeflated = platformDeflateRaw(manifestXmlBytes)

        val zipWriter = AlignedZipWriter(aabBytes.size + arscBytes.size + 65536)
        var writtenEntries = 0
        var convertedXmlCount = 1

        zipWriter.writeEntry(
            name = "AndroidManifest.xml",
            method = 8,
            crc32 = Crc32.compute(manifestXmlBytes),
            compressedBytes = manifestDeflated,
            uncompressedSize = manifestXmlBytes.size
        )
        writtenEntries++

        zipWriter.writeEntry(
            name = "resources.arsc",
            method = 0,
            crc32 = Crc32.compute(arscBytes),
            compressedBytes = arscBytes,
            uncompressedSize = arscBytes.size,
            alignment = 4
        )
        writtenEntries++

        val packEntries = entries.filter { shouldIncludeEntry(it.name) }
        val totalToPack = packEntries.size.coerceAtLeast(1)

        packEntries.forEachIndexed { index, entry ->
            val targetName = mapEntryPath(entry.name)
            if (targetName != null) {
                if (targetName in protoXmlPaths) {
                    val rawXml = extractUncompressed(aabBytes, entry)
                    val binaryXml = BinaryXmlEncoder.encode(AaptProtoParser.parseXmlNode(rawXml))
                    val compressed = platformDeflateRaw(binaryXml)
                    zipWriter.writeEntry(
                        name = targetName,
                        method = 8,
                        crc32 = Crc32.compute(binaryXml),
                        compressedBytes = compressed,
                        uncompressedSize = binaryXml.size
                    )
                    convertedXmlCount++
                    writtenEntries++
                } else if (targetName.startsWith("lib/") && targetName.endsWith(".so")) {
                    if (entry.compressionMethod == 0) {
                        zipWriter.writeEntry(
                            name = targetName,
                            method = 0,
                            crc32 = entry.crc32,
                            compressedBytes = aabBytes,
                            uncompressedSize = entry.uncompressedSize,
                            alignment = NATIVE_LIB_ALIGNMENT,
                            sourceOffset = entry.dataOffset,
                            sourceLength = entry.compressedSize
                        )
                    } else {
                        val rawSo = extractUncompressed(aabBytes, entry)
                        zipWriter.writeEntry(
                            name = targetName,
                            method = 0,
                            crc32 = Crc32.compute(rawSo),
                            compressedBytes = rawSo,
                            uncompressedSize = rawSo.size,
                            alignment = NATIVE_LIB_ALIGNMENT
                        )
                    }
                    writtenEntries++
                } else {
                    val alignment = if (entry.compressionMethod == 0) 4 else 1
                    zipWriter.writeEntry(
                        name = targetName,
                        method = entry.compressionMethod,
                        crc32 = entry.crc32,
                        compressedBytes = aabBytes,
                        uncompressedSize = entry.uncompressedSize,
                        alignment = alignment,
                        sourceOffset = entry.dataOffset,
                        sourceLength = entry.compressedSize
                    )
                    writtenEntries++
                }
            }

            if (index % 16 == 0 || index == packEntries.lastIndex) {
                val stage = if (index < packEntries.size / 2) {
                    LocalConversionStage.CONVERTING_XML
                } else {
                    LocalConversionStage.PACKAGING_APK
                }
                val fraction = 0.30f + 0.55f * ((index + 1).toFloat() / totalToPack.toFloat())
                onProgress(LocalConversionProgress(stage, fraction))
                yield()
            }
        }

        val unsignedApk = zipWriter.finishBuffer()

        onProgress(LocalConversionProgress(LocalConversionStage.SIGNING_APK, 0.90f))
        yield()

        val signedApk = ApkV2Signer.signApk(
            apkBytes = unsignedApk.buffer,
            keyMaterial = signingKey,
            apkLength = unsignedApk.size
        )

        onProgress(LocalConversionProgress(LocalConversionStage.SIGNING_APK, 1.0f))
        return LocalConversionResult(
            apkBytes = signedApk,
            convertedXmlCount = convertedXmlCount,
            totalEntries = writtenEntries
        )
    }

    private suspend fun extractUncompressed(aabBytes: ByteArray, entry: ZipRawEntry): ByteArray {
        val slice = aabBytes.copyOfRange(entry.dataOffset, entry.dataOffset + entry.compressedSize)
        return when (entry.compressionMethod) {
            0 -> slice
            8 -> platformInflateRaw(slice)
            else -> throw IllegalArgumentException(
                "Unsupported ZIP compression method ${entry.compressionMethod} for ${entry.name}"
            )
        }
    }

    private fun shouldIncludeEntry(name: String): Boolean {
        if (!name.startsWith("base/")) return false
        if (name == "base/resources.pb" ||
            name == "base/manifest/AndroidManifest.xml" ||
            name == "base/assets.pb" ||
            name == "base/native.pb"
        ) {
            return false
        }
        return true
    }

    private fun mapEntryPath(name: String): String? {
        return when {
            name.startsWith("base/dex/") -> name.removePrefix("base/dex/")
            name.startsWith("base/lib/") -> name.removePrefix("base/")
            name.startsWith("base/assets/") -> name.removePrefix("base/")
            name.startsWith("base/res/") -> name.removePrefix("base/")
            name.startsWith("base/root/") -> {
                val target = name.removePrefix("base/root/")
                if (isJarSignatureFile(target)) null else target
            }
            else -> null
        }
    }

    private fun isJarSignatureFile(path: String): Boolean {
        if (!path.startsWith("META-INF/")) return false
        val upper = path.uppercase()
        return upper == "META-INF/MANIFEST.MF" ||
            upper.endsWith(".SF") ||
            upper.endsWith(".RSA") ||
            upper.endsWith(".DSA") ||
            upper.endsWith(".EC")
    }
}
