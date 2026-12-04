package io.github.feliperce.aabtoapk.feature.extractor.state

import io.github.feliperce.aabtoapk.feature.extractor.model.AabFileDto
import io.github.feliperce.aabtoapk.feature.extractor.model.ExtractorResponseDto
import io.github.feliperce.aabtoapk.feature.extractor.model.KeystoreDto
import kotlinx.serialization.Serializable
import ui.handler.DefaultErrorMsg

enum class ExtractionStage {
    IDLE,
    UPLOADING,
    EXTRACTING
}

data class UploadProgress(
    val bytesSent: Long = 0L,
    val totalBytes: Long = 0L
) {
    val fraction: Float?
        get() = if (totalBytes > 0L) {
            (bytesSent.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }
}

@Serializable
data class WebExtractionHistoryItem(
    val id: String,
    val fileName: String,
    val fileType: String,
    val downloadUrl: String,
    val debugKeystore: Boolean,
    val createdAtMillis: Long
)

data class ExtractorUiState(
    val loading: Boolean = false,
    val stage: ExtractionStage = ExtractionStage.IDLE,
    val uploadProgress: UploadProgress = UploadProgress(),
    val extractorResponseDto: ExtractorResponseDto? = null,
    val aabFileDto: AabFileDto = AabFileDto(),
    val keystore: KeystoreDto = KeystoreDto(),
    val errorMsg: DefaultErrorMsg? = null,
    val history: List<WebExtractionHistoryItem> = emptyList()
)