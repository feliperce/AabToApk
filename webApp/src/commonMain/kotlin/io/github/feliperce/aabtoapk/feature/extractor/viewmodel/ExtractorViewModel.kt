package io.github.feliperce.aabtoapk.feature.extractor.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.feliperce.aabtoapk.feature.extractor.state.ExtractionResult
import io.github.feliperce.aabtoapk.feature.extractor.state.ExtractionStage
import io.github.feliperce.aabtoapk.feature.extractor.state.ExtractorIntent
import io.github.feliperce.aabtoapk.feature.extractor.state.ExtractorUiState
import io.github.feliperce.aabtoapk.feature.extractor.state.KeystoreConfig
import io.github.feliperce.aabtoapk.feature.extractor.state.SelectedAabFile
import io.github.feliperce.aabtoapk.platform.LocalFileHandle
import io.github.feliperce.aabtoapk.platform.revokeBlobUrl
import io.github.feliperce.aabtoapk.platform.startLocalExtractionWorker
import io.github.feliperce.aabtoapk.platform.toLocalFileHandle
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.size
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ui.handler.DefaultErrorMsg
import ui.handler.DefaultErrorType

class ExtractorViewModel : ViewModel() {

    private val intentChannel = Channel<ExtractorIntent>(Channel.UNLIMITED)

    private val _extractorState = MutableStateFlow(ExtractorUiState())
    val extractorState: StateFlow<ExtractorUiState> = _extractorState.asStateFlow()

    private var cancelWorker: (() -> Unit)? = null

    init {
        handleIntents()
    }

    override fun onCleared() {
        cancelWorker?.invoke()
        cancelWorker = null
        _extractorState.value.result?.blobUrl?.let(::revokeBlobUrl)
        super.onCleared()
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
                    is ExtractorIntent.ExtractApk -> extractApk()
                    is ExtractorIntent.UpdateKeystoreDebug -> {
                        updateState {
                            it.copy(keystore = it.keystore.copy(isDebugKeystore = intent.isDebugKeystore))
                        }
                    }
                    is ExtractorIntent.UpdateAabFile -> {
                        viewModelScope.launch {
                            val file = intent.file
                            val handle = file.toLocalFileHandle()
                            updateState {
                                it.copy(
                                    aabFileHandle = handle,
                                    aabFile = SelectedAabFile(
                                        fileName = file.name,
                                        fileSize = file.size()
                                    )
                                )
                            }
                        }
                    }
                    is ExtractorIntent.UpdateAabFileHandle -> {
                        updateState {
                            it.copy(
                                aabFileHandle = intent.handle,
                                aabFile = SelectedAabFile(
                                    fileName = intent.fileName,
                                    fileSize = intent.fileSize
                                )
                            )
                        }
                    }
                    is ExtractorIntent.ClearAabFile -> {
                        updateState {
                            it.copy(
                                aabFileHandle = null,
                                aabFile = SelectedAabFile()
                            )
                        }
                    }
                    is ExtractorIntent.UpdateKeystoreFile -> {
                        viewModelScope.launch {
                            val file = intent.file
                            val handle = file.toLocalFileHandle()
                            updateState {
                                it.copy(
                                    keystoreFileHandle = handle,
                                    keystore = it.keystore.copy(fileName = file.name)
                                )
                            }
                        }
                    }
                    is ExtractorIntent.UpdateKeystoreFileHandle -> {
                        updateState {
                            it.copy(
                                keystoreFileHandle = intent.handle,
                                keystore = it.keystore.copy(fileName = intent.fileName)
                            )
                        }
                    }
                    is ExtractorIntent.ClearKeystoreFile -> {
                        updateState {
                            it.copy(
                                keystoreFileHandle = null,
                                keystore = it.keystore.copy(fileName = "")
                            )
                        }
                    }
                    is ExtractorIntent.UpdateKeystorePassword -> {
                        updateState {
                            it.copy(keystore = it.keystore.copy(password = intent.password))
                        }
                    }
                    is ExtractorIntent.UpdateKeystoreAlias -> {
                        updateState {
                            it.copy(keystore = it.keystore.copy(alias = intent.alias))
                        }
                    }
                    is ExtractorIntent.UpdateKeystoreKeyPassword -> {
                        updateState {
                            it.copy(keystore = it.keystore.copy(keyPassword = intent.keyPassword))
                        }
                    }
                    is ExtractorIntent.CancelExtraction -> cancelExtraction()
                    is ExtractorIntent.DismissResult -> {
                        _extractorState.value.result?.blobUrl?.let(::revokeBlobUrl)
                        updateState { it.copy(result = null) }
                    }
                    is ExtractorIntent.DismissError -> {
                        updateState { it.copy(errorMsg = null) }
                    }
                }
            }.launchIn(viewModelScope)
    }

    private fun updateState(stateReducer: (ExtractorUiState) -> ExtractorUiState) {
        _extractorState.update(stateReducer)
    }

    private fun cancelExtraction() {
        cancelWorker?.invoke()
        cancelWorker = null
        updateState {
            it.copy(
                loading = false,
                stage = ExtractionStage.IDLE,
                progress = 0f
            )
        }
    }

    private fun extractApk() {
        val state = _extractorState.value
        val aabHandle = state.aabFileHandle
        val keystoreHandle = state.keystoreFileHandle

        if (!validateForm(state.aabFile, aabHandle, state.keystore, keystoreHandle)) {
            return
        }
        val requiredAabHandle = aabHandle ?: return

        cancelWorker?.invoke()
        cancelWorker = null
        state.result?.blobUrl?.let(::revokeBlobUrl)

        updateState {
            it.copy(
                loading = true,
                stage = ExtractionStage.READING,
                progress = 0.02f,
                result = null
            )
        }

        val baseName = state.aabFile.fileName.substringBeforeLast(".").ifBlank { "extracted" }
        val outFileName = "$baseName-(universal).apk"

        cancelWorker = startLocalExtractionWorker(
            aabHandle = requiredAabHandle,
            keystoreHandle = if (state.keystore.isDebugKeystore) null else keystoreHandle,
            isDebugKeystore = state.keystore.isDebugKeystore,
            storePassword = state.keystore.password,
            alias = state.keystore.alias,
            keyPassword = state.keystore.keyPassword,
            onProgress = { stageName, fraction ->
                val mappedStage = when (stageName) {
                    "CONVERTING_RESOURCES" -> ExtractionStage.PREPARING_RESOURCES
                    "CONVERTING_XML" -> ExtractionStage.CONVERTING_FILES
                    "PACKAGING_APK" -> ExtractionStage.PACKAGING
                    "SIGNING_APK" -> ExtractionStage.SIGNING
                    else -> ExtractionStage.READING
                }
                updateState {
                    it.copy(
                        stage = mappedStage,
                        progress = fraction
                    )
                }
            },
            onSuccess = { workerResult ->
                cancelWorker = null
                updateState {
                    it.copy(
                        loading = false,
                        stage = ExtractionStage.IDLE,
                        progress = 0f,
                        result = ExtractionResult(
                            fileName = outFileName,
                            blobUrl = workerResult.blobUrl,
                            sizeBytes = workerResult.sizeBytes,
                            durationMs = workerResult.durationMs,
                            debugKeystore = state.keystore.isDebugKeystore
                        )
                    )
                }
            },
            onError = { message ->
                cancelWorker = null
                updateState {
                    it.copy(
                        loading = false,
                        stage = ExtractionStage.IDLE,
                        progress = 0f,
                        errorMsg = DefaultErrorMsg(
                            type = DefaultErrorType.GENERIC,
                            detail = message
                        )
                    )
                }
            }
        )
    }

    private fun validateForm(
        aabFile: SelectedAabFile,
        aabHandle: LocalFileHandle?,
        keystore: KeystoreConfig,
        keystoreHandle: LocalFileHandle?
    ): Boolean {
        if (aabHandle == null || aabFile.fileName.isBlank()) {
            updateState { it.copy(errorMsg = DefaultErrorMsg(type = DefaultErrorType.AAB_FILE)) }
            return false
        }
        if (keystore.isDebugKeystore) return true

        val errorType = when {
            keystoreHandle == null || keystore.fileName.isBlank() -> DefaultErrorType.KEYSTORE_FILE
            keystore.password.isEmpty() -> DefaultErrorType.KEYSTORE_PASSWORD
            keystore.alias.isEmpty() -> DefaultErrorType.KEYSTORE_KEY_ALIAS
            keystore.keyPassword.isEmpty() -> DefaultErrorType.KEYSTORE_KEY_PASSWORD
            else -> null
        }
        if (errorType != null) {
            updateState { it.copy(errorMsg = DefaultErrorMsg(type = errorType)) }
            return false
        }
        return true
    }
}
