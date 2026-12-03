package feature.extractor.model

import io.github.feliperce.aabtoapk.utils.extractor.ApksExtractor

data class ExtractionHistoryItem(
    val id: Long = 0L,
    val aabName: String,
    val outputPath: String,
    val format: ApksExtractor.ExtractorOption,
    val usedDebugKeystore: Boolean,
    val createdAt: Long
)
