package io.github.feliperce.aabtoapk.feature.extractor.state

import io.github.feliperce.aabtoapk.platform.LocalFileHandle
import ui.handler.DefaultErrorMsg

enum class ExtractionStage {
    IDLE,
    READING,
    PREPARING_RESOURCES,
    CONVERTING_FILES,
    PACKAGING,
    SIGNING
}

data class SelectedAabFile(
    val fileName: String = "",
    val fileSize: Long = 0L
)

data class KeystoreConfig(
    val isDebugKeystore: Boolean = true,
    val fileName: String = "",
    val password: String = "",
    val alias: String = "",
    val keyPassword: String = ""
)

data class ExtractionResult(
    val fileName: String,
    val blobUrl: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val debugKeystore: Boolean
)

data class ExtractorUiState(
    val loading: Boolean = false,
    val stage: ExtractionStage = ExtractionStage.IDLE,
    val progress: Float = 0f,
    val result: ExtractionResult? = null,
    val aabFile: SelectedAabFile = SelectedAabFile(),
    val aabFileHandle: LocalFileHandle? = null,
    val keystore: KeystoreConfig = KeystoreConfig(),
    val keystoreFileHandle: LocalFileHandle? = null,
    val errorMsg: DefaultErrorMsg? = null
)
