package feature.extractor.mapper

import data.local.entity.ExtractionHistoryEntity
import feature.extractor.model.ExtractionHistoryItem
import io.github.feliperce.aabtoapk.utils.extractor.ApksExtractor

fun ExtractionHistoryEntity.toDomain(): ExtractionHistoryItem {
    val option = ApksExtractor.ExtractorOption.entries.firstOrNull { it.name == format }
        ?: ApksExtractor.ExtractorOption.APKS
    return ExtractionHistoryItem(
        id = id ?: 0L,
        aabName = aabName,
        outputPath = outputPath,
        format = option,
        usedDebugKeystore = usedDebugKeystore,
        createdAt = createdAt
    )
}

fun ExtractionHistoryItem.toEntity(): ExtractionHistoryEntity {
    return ExtractionHistoryEntity(
        id = if (id == 0L) null else id,
        aabName = aabName,
        outputPath = outputPath,
        format = format.name,
        usedDebugKeystore = usedDebugKeystore,
        createdAt = createdAt
    )
}
