package io.github.feliperce.aabtoapk.feature.extractor.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.feliperce.aabtoapk.data.remote.Resource
import io.github.feliperce.aabtoapk.data.remote.ServerConstants
import io.github.feliperce.aabtoapk.feature.extractor.mapper.toErrorMsg
import io.github.feliperce.aabtoapk.feature.extractor.model.AabFileDto
import io.github.feliperce.aabtoapk.feature.extractor.model.ExtractorResponseDto
import io.github.feliperce.aabtoapk.feature.extractor.model.KeystoreDto
import io.github.feliperce.aabtoapk.feature.extractor.repository.ExtractorRepository
import io.github.feliperce.aabtoapk.feature.extractor.state.ExtractionStage
import io.github.feliperce.aabtoapk.feature.extractor.state.ExtractorIntent
import io.github.feliperce.aabtoapk.feature.extractor.state.ExtractorUiState
import io.github.feliperce.aabtoapk.feature.extractor.state.UploadProgress
import io.github.feliperce.aabtoapk.feature.extractor.state.WebExtractionHistoryItem
import io.github.feliperce.aabtoapk.platform.clearHistoryStorage
import io.github.feliperce.aabtoapk.platform.currentEpochMillis
import io.github.feliperce.aabtoapk.platform.loadHistoryJson
import io.github.feliperce.aabtoapk.platform.saveHistoryJson
import io.github.feliperce.aabtoapk.utils.format.convertMegaByteToBytesLong
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.size
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import ui.handler.DefaultErrorMsg
import ui.handler.DefaultErrorType
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ExtractorViewModel(
    private val extractorRepository: ExtractorRepository
) : ViewModel() {

    private val intentChannel = Channel<ExtractorIntent>(Channel.UNLIMITED)

    private val _extractorState = MutableStateFlow(ExtractorUiState(loading = false))
    val extractorState: StateFlow<ExtractorUiState> = _extractorState.asStateFlow()

    private val json = Json { ignoreUnknownKeys = true }
    private var uploadJob: Job? = null

    init {
        handleIntents()
        loadHistory()
    }

    fun sendIntent(intent: ExtractorIntent) {
        viewModelScope.launch {
            intentChannel.send(intent)
        }
    }

    private fun handleIntents() {
        intentChannel
            .consumeAsFlow()
            .onEach { intent ->
                when (intent) {
                    is ExtractorIntent.UploadAndExtract -> {
                        uploadAndExtract(
                            keystoreDto = intent.keystoreDto,
                            aabFileDto = intent.aabFileDto
                        )
                    }
                    is ExtractorIntent.UpdateKeystoreDebug -> {
                        updateState {
                            it.copy(
                                keystore = it.keystore.copy(
                                    isDebugKeystore = intent.isDebugKeystore
                                )
                            )
                        }
                    }
                    is ExtractorIntent.UpdateExtractorOption -> {
                        updateState {
                            it.copy(
                                aabFileDto = it.aabFileDto.copy(
                                    extractorOption = intent.extractorOption
                                )
                            )
                        }
                    }
                    is ExtractorIntent.UpdateAabFile -> {
                        viewModelScope.launch {
                            val file = intent.file
                            val fileBytes = file.readBytes()
                            val fileName = file.name
                            val fileSize = file.size().takeIf { it > 0 } ?: fileBytes.size.toLong()
                            updateState {
                                it.copy(
                                    aabFileDto = it.aabFileDto.copy(
                                        aabByteArray = fileBytes,
                                        fileName = fileName,
                                        fileSize = fileSize
                                    )
                                )
                            }
                        }
                    }
                    is ExtractorIntent.UpdateAabFileBytes -> {
                        updateState {
                            it.copy(
                                aabFileDto = it.aabFileDto.copy(
                                    aabByteArray = intent.bytes,
                                    fileName = intent.fileName,
                                    fileSize = intent.bytes.size.toLong()
                                )
                            )
                        }
                    }
                    is ExtractorIntent.ClearAabFile -> {
                        updateState {
                            it.copy(
                                aabFileDto = AabFileDto(
                                    extractorOption = it.aabFileDto.extractorOption
                                )
                            )
                        }
                    }
                    is ExtractorIntent.UpdateKeystoreFile -> {
                        viewModelScope.launch {
                            val file = intent.file
                            val fileName = file.name
                            val keystoreBytes = file.readBytes()
                            updateState {
                                it.copy(
                                    keystore = it.keystore.copy(
                                        keystoreFileName = fileName,
                                        keystoreByteArray = keystoreBytes
                                    )
                                )
                            }
                        }
                    }
                    is ExtractorIntent.UpdateKeystoreFileBytes -> {
                        updateState {
                            it.copy(
                                keystore = it.keystore.copy(
                                    keystoreFileName = intent.fileName,
                                    keystoreByteArray = intent.bytes
                                )
                            )
                        }
                    }
                    is ExtractorIntent.ClearKeystoreFile -> {
                        updateState {
                            it.copy(
                                keystore = it.keystore.copy(
                                    keystoreFileName = "",
                                    keystoreByteArray = byteArrayOf()
                                )
                            )
                        }
                    }
                    is ExtractorIntent.UpdateKeystorePassword -> {
                        updateState {
                            it.copy(
                                keystore = it.keystore.copy(
                                    password = intent.password
                                )
                            )
                        }
                    }
                    is ExtractorIntent.UpdateKeystoreAlias -> {
                        updateState {
                            it.copy(
                                keystore = it.keystore.copy(
                                    alias = intent.alias
                                )
                            )
                        }
                    }
                    is ExtractorIntent.UpdateKeystoreKeyPassword -> {
                        updateState {
                            it.copy(
                                keystore = it.keystore.copy(
                                    keyPassword = intent.keyPassword
                                )
                            )
                        }
                    }
                    is ExtractorIntent.CancelExtraction -> {
                        cancelExtraction()
                    }
                    is ExtractorIntent.ResetExtractorResponse -> {
                        updateState { it.copy(extractorResponseDto = null) }
                    }
                    is ExtractorIntent.LoadHistory -> {
                        loadHistory()
                    }
                    is ExtractorIntent.RemoveHistoryItem -> {
                        removeHistoryItem(intent.id)
                    }
                    is ExtractorIntent.ClearHistory -> {
                        clearHistory()
                    }
                }
            }.launchIn(viewModelScope)
    }

    private fun updateState(stateReducer: (ExtractorUiState) -> ExtractorUiState) {
        _extractorState.update(stateReducer)
    }

    private fun cancelExtraction() {
        uploadJob?.cancel()
        uploadJob = null
        updateState {
            it.copy(
                loading = false,
                stage = ExtractionStage.IDLE,
                uploadProgress = UploadProgress()
            )
        }
    }

    private fun uploadAndExtract(
        keystoreDto: KeystoreDto,
        aabFileDto: AabFileDto
    ) {
        if (!validateAabForm(aabFileDto) || !validateKeystoreForm(keystoreDto)) {
            return
        }

        uploadJob?.cancel()
        updateState {
            it.copy(
                loading = true,
                stage = ExtractionStage.UPLOADING,
                uploadProgress = UploadProgress(
                    bytesSent = 0L,
                    totalBytes = aabFileDto.fileSize
                ),
                extractorResponseDto = null
            )
        }

        uploadJob = viewModelScope.launch {
            try {
                extractorRepository.uploadAndExtract(
                    keystoreDto = keystoreDto,
                    aabFileDto = aabFileDto,
                    onProgress = { bytesSent, totalBytes ->
                        val effectiveTotal = totalBytes?.takeIf { it > 0L } ?: aabFileDto.fileSize
                        val nextStage = if (effectiveTotal > 0L && bytesSent >= effectiveTotal) {
                            ExtractionStage.EXTRACTING
                        } else {
                            ExtractionStage.UPLOADING
                        }
                        updateState {
                            it.copy(
                                stage = nextStage,
                                uploadProgress = UploadProgress(
                                    bytesSent = bytesSent.coerceAtMost(effectiveTotal.coerceAtLeast(bytesSent)),
                                    totalBytes = effectiveTotal
                                )
                            )
                        }
                    }
                ).collect { res ->
                    when (res) {
                        is Resource.Success -> {
                            val response = res.data
                            updateState {
                                it.copy(
                                    loading = false,
                                    stage = ExtractionStage.IDLE,
                                    uploadProgress = UploadProgress(),
                                    extractorResponseDto = response
                                )
                            }
                            if (response != null) {
                                addToHistory(response)
                            }
                        }
                        is Resource.Error -> {
                            updateState {
                                it.copy(
                                    loading = false,
                                    stage = ExtractionStage.IDLE,
                                    uploadProgress = UploadProgress(),
                                    errorMsg = res.error?.toErrorMsg() ?: DefaultErrorMsg(
                                        type = DefaultErrorType.GENERIC
                                    )
                                )
                            }
                        }
                        is Resource.Loading -> {
                            if (!res.isLoading) {
                                updateState {
                                    it.copy(
                                        loading = false,
                                        stage = ExtractionStage.IDLE
                                    )
                                }
                            }
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    private fun addToHistory(response: ExtractorResponseDto) {
        val item = WebExtractionHistoryItem(
            id = Uuid.random().toHexString(),
            fileName = response.fileName,
            fileType = response.fileType,
            downloadUrl = response.downloadUrl,
            debugKeystore = response.debugKeystore,
            createdAtMillis = currentEpochMillis()
        )
        val updated = (listOf(item) + _extractorState.value.history).take(20)
        updateState { it.copy(history = updated) }
        persistHistory(updated)
    }

    private fun loadHistory() {
        val raw = loadHistoryJson() ?: return
        val parsed = runCatching {
            json.decodeFromString<List<WebExtractionHistoryItem>>(raw)
        }.getOrDefault(emptyList())
        updateState { it.copy(history = parsed) }
    }

    private fun removeHistoryItem(id: String) {
        val updated = _extractorState.value.history.filterNot { it.id == id }
        updateState { it.copy(history = updated) }
        if (updated.isEmpty()) {
            clearHistoryStorage()
        } else {
            persistHistory(updated)
        }
    }

    private fun clearHistory() {
        updateState { it.copy(history = emptyList()) }
        clearHistoryStorage()
    }

    private fun persistHistory(items: List<WebExtractionHistoryItem>) {
        try {
            saveHistoryJson(json.encodeToString(items))
        } catch (_: Throwable) {
        }
    }

    private fun validateKeystoreForm(keystoreDto: KeystoreDto): Boolean {
        return with(keystoreDto) {
            if (isDebugKeystore) {
                true
            } else {
                when {
                    password.isEmpty() -> {
                        updateState {
                            it.copy(
                                errorMsg = DefaultErrorMsg(type = DefaultErrorType.KEYSTORE_PASSWORD)
                            )
                        }
                        false
                    }
                    alias.isEmpty() -> {
                        updateState {
                            it.copy(
                                errorMsg = DefaultErrorMsg(type = DefaultErrorType.KEYSTORE_KEY_ALIAS)
                            )
                        }
                        false
                    }
                    keyPassword.isEmpty() -> {
                        updateState {
                            it.copy(
                                errorMsg = DefaultErrorMsg(type = DefaultErrorType.KEYSTORE_KEY_PASSWORD)
                            )
                        }
                        false
                    }
                    keystoreByteArray.isEmpty() -> {
                        updateState {
                            it.copy(
                                errorMsg = DefaultErrorMsg(type = DefaultErrorType.KEYSTORE_FILE)
                            )
                        }
                        false
                    }
                    else -> true
                }
            }
        }
    }

    private fun validateAabForm(aabFileDto: AabFileDto): Boolean {
        return with(aabFileDto) {
            if (aabByteArray.isEmpty() || this.fileName.isEmpty()) {
                updateState {
                    it.copy(
                        errorMsg = DefaultErrorMsg(type = DefaultErrorType.AAB_FILE)
                    )
                }
                false
            } else if (this.fileSize > ServerConstants.MAX_AAB_UPLOAD_MB.convertMegaByteToBytesLong()) {
                updateState {
                    it.copy(
                        errorMsg = DefaultErrorMsg(type = DefaultErrorType.MAX_FILE_SIZE)
                    )
                }
                false
            } else {
                true
            }
        }
    }
}
