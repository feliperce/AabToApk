package feature.extractor.model

import io.github.feliperce.aabtoapk.utils.extractor.ExtractorOption

data class ExtractionHistoryItem(
    val id: Long = 0L,
    val aabName: String,
    val outputPath: String,
    val format: ExtractorOption,
    val usedDebugKeystore: Boolean,
    val createdAt: Long
)
