package feature.extractor.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import feature.extractor.domain.ExtractorUseCase
import feature.extractor.model.ExtractionHistoryItem
import feature.extractor.model.ExtractorFormData
import feature.extractor.model.Keystore
import feature.extractor.state.ExtractorIntent
import feature.extractor.state.ExtractorUiState
import io.github.feliperce.aabtoapk.utils.extractor.ErrorMsg
import io.github.feliperce.aabtoapk.utils.extractor.ErrorType
import io.github.feliperce.aabtoapk.utils.extractor.ExtractorOption
import io.github.feliperce.aabtoapk.utils.extractor.SuccessMsg
import io.github.feliperce.aabtoapk.utils.extractor.SuccessMsgType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shared.platform.currentTimeMillis
import shared.platform.findDebugKeystore
import shared.platform.isDesktop
import shared.platform.validateSettingsPaths
import shared.settings.SettingsData
import ui.components.RadioItem

class ExtractorViewModel(
    private val extractorUseCase: ExtractorUseCase
) : ViewModel() {

    private val intentChannel = Channel<ExtractorIntent>(Channel.UNLIMITED)

    private val _extractorState = MutableStateFlow(ExtractorUiState(loading = false))
    val extractorState: StateFlow<ExtractorUiState> = _extractorState.asStateFlow()

    private var observingSettings = false
    private var observingKeystores = false
    private var observingHistory = false

    init {
        handleIntents()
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
                    is ExtractorIntent.ExtractAab -> {
                        extractAab(intent.extractorFormData)
                    }
                    is ExtractorIntent.InstallApks -> {
                        installApks(intent.extractorFormData)
                    }
                    is ExtractorIntent.InstallApk -> {
                        installApk(intent.extractorFormData)
                    }
                    is ExtractorIntent.InstallHistoryItem -> {
                        installHistoryItem(intent.item)
                    }
                    is ExtractorIntent.GetSettingsData -> {
                        getSettingsData()
                    }
                    is ExtractorIntent.CheckDebugKeystore -> {
                        checkDebugKeystore()
                    }
                    is ExtractorIntent.SaveKeystore -> {
                        saveKeystore(intent.keystore)
                    }
                    is ExtractorIntent.GetKeystoreData -> {
                        getKeystoreData()
                    }
                    is ExtractorIntent.GetExtractionHistory -> {
                        getExtractionHistory()
                    }
                    is ExtractorIntent.DeleteExtractionHistoryItem -> {
                        deleteExtractionHistoryItem(intent.id)
                    }
                    is ExtractorIntent.ClearExtractionHistory -> {
                        clearExtractionHistory()
                    }
                    is ExtractorIntent.RemoveKeystore -> {
                        removeKeystore(intent.keystore)
                    }
                    is ExtractorIntent.SetShowKeystoreRemoveDialog -> {
                        setShowKeystoreRemoveDialog(intent.show)
                    }
                    is ExtractorIntent.SetShowErrorDialog -> {
                        setShowErrorDialog(intent.show)
                    }
                    is ExtractorIntent.UpdateAabPath -> {
                        updateAabPath(intent.path, intent.displayName)
                    }
                    is ExtractorIntent.UpdateKeystore -> {
                        updateKeystore(intent.keystore, intent.displayName)
                    }
                    is ExtractorIntent.UpdateUseDebugKeystore -> {
                        updateUseDebugKeystore(intent.useDebug)
                    }
                    is ExtractorIntent.UpdateExtractOptions -> {
                        updateExtractOptions(intent.options)
                    }
                    is ExtractorIntent.UpdateSelectedExtractOption -> {
                        updateSelectedExtractOption(intent.option)
                    }
                    is ExtractorIntent.SelectAdbDevice -> {
                        selectAdbDevice(intent.deviceId)
                    }
                    is ExtractorIntent.RefreshAdbDevices -> {
                        refreshAdbDevices()
                    }
                    is ExtractorIntent.ClearExtractedResult -> {
                        clearExtractedResult()
                    }
                }
            }.launchIn(viewModelScope)
    }

    private fun reduce(currentState: ExtractorUiState, newState: ExtractorUiState): ExtractorUiState {
        return newState
    }

    private fun updateState(stateReducer: (ExtractorUiState) -> ExtractorUiState) {
        _extractorState.update { currentState ->
            reduce(currentState, stateReducer(currentState))
        }
    }

    private fun removeKeystore(keystore: Keystore) {
        updateState {
            it.copy(
                keystore = Keystore(),
                keystoreDisplayName = "",
                showKeystoreRemoveDialog = false
            )
        }
        viewModelScope.launch {
            extractorUseCase.deleteKeystore(keystore)
        }
    }

    private fun saveKeystore(keystore: Keystore) {
        viewModelScope.launch {
            extractorUseCase.insertOrUpdateKeystore(keystore)
        }
    }

    private fun getKeystoreData() {
        if (observingKeystores) return
        observingKeystores = true
        viewModelScope.launch {
            extractorUseCase.getKeystoreAll().collect { keystoreList ->
                updateState { it.copy(keystoreList = keystoreList) }
            }
        }
    }

    private fun getExtractionHistory() {
        if (observingHistory) return
        observingHistory = true
        viewModelScope.launch {
            extractorUseCase.getExtractionHistory().collect { history ->
                updateState { it.copy(extractionHistory = history) }
            }
        }
    }

    private fun deleteExtractionHistoryItem(id: Long) {
        viewModelScope.launch {
            extractorUseCase.deleteExtractionHistoryItem(id)
        }
    }

    private fun clearExtractionHistory() {
        viewModelScope.launch {
            extractorUseCase.clearExtractionHistory()
        }
    }

    private fun checkDebugKeystore() {
        if (!isDesktop) return
        viewModelScope.launch {
            val info = withContext(Dispatchers.IO) {
                findDebugKeystore()
            }
            updateState { it.copy(debugKeystoreInfo = info) }
        }
    }

    private fun getSettingsData() {
        if (observingSettings) return
        observingSettings = true
        viewModelScope.launch {
            extractorUseCase.getSettings().collect { settings ->
                val validation = if (isDesktop) {
                    withContext(Dispatchers.IO) {
                        validateSettingsPaths(
                            adbPath = settings.adbPath,
                            buildToolsPath = settings.buildToolsPath,
                            outputPath = settings.outputPath
                        )
                    }
                } else {
                    null
                }
                updateState {
                    it.copy(
                        settingsData = settings,
                        settingsValidation = validation
                    )
                }
                if (isDesktop && settings.adbPath.isNotBlank()) {
                    refreshAdbDevices(settings)
                }
            }
        }
    }

    private fun refreshAdbDevices(settingsOverride: SettingsData? = null) {
        if (!isDesktop) return
        val settings = settingsOverride ?: _extractorState.value.settingsData
        if (settings == null || settings.adbPath.isBlank()) {
            updateState {
                it.copy(
                    adbDevices = emptyList(),
                    selectedDeviceId = null,
                    isRefreshingDevices = false
                )
            }
            return
        }

        updateState { it.copy(isRefreshingDevices = true) }
        viewModelScope.launch {
            val devices = extractorUseCase.listAdbDevices(settings)
            updateState { state ->
                val currentSelected = state.selectedDeviceId
                val nextSelected = when {
                    currentSelected != null && devices.any { it.serial == currentSelected && it.isReady } ->
                        currentSelected
                    else ->
                        devices.firstOrNull { it.isReady }?.serial
                }
                state.copy(
                    adbDevices = devices,
                    selectedDeviceId = nextSelected,
                    isRefreshingDevices = false
                )
            }
        }
    }

    private fun selectAdbDevice(deviceId: String?) {
        updateState { it.copy(selectedDeviceId = deviceId) }
    }

    private fun extractAab(extractorFormData: ExtractorFormData) {
        if (!extractorFormData.useDebugKeystore) {
            val keystore = extractorFormData.keystore
            if (keystore.name.isNotEmpty()) {
                val existingKeystore = _extractorState.value.keystoreList.find { it.name == keystore.name }
                val keystoreToSave = if (existingKeystore != null && keystore.id == null) {
                    keystore.copy(id = existingKeystore.id)
                } else {
                    keystore
                }
                saveKeystore(keystoreToSave)
            }
        }

        updateState { it.copy(loading = true, extractedApksPath = "") }
        viewModelScope.launch {
            extractorUseCase.extractAab(
                formData = extractorFormData,
                onSuccess = { output ->
                    updateState {
                        it.copy(
                            loading = false,
                            successMsg = SuccessMsg(type = SuccessMsgType.EXTRACT_AAB),
                            extractedApksPath = output
                        )
                    }
                    val formatOption = (extractorFormData.selectedExtractOption.data as? ExtractorOption)
                        ?: if (isDesktop) ExtractorOption.APKS else ExtractorOption.UNIVERSAL_APK
                    val outputFileName = output.substringAfterLast('/').substringAfterLast('\\')
                    val aabName = when {
                        extractorFormData.aabDisplayName.isNotBlank() -> extractorFormData.aabDisplayName
                        extractorFormData.aabPath.startsWith("content://", ignoreCase = true) -> {
                            outputFileName
                                .removeSuffix("-(universal).apk")
                                .removeSuffix(".apk")
                                .removeSuffix(".apks")
                                .ifBlank { "extracted" } + ".aab"
                        }
                        else -> {
                            extractorFormData.aabPath
                                .substringAfterLast('/')
                                .substringAfterLast('\\')
                                .ifBlank { outputFileName }
                        }
                    }
                    viewModelScope.launch {
                        extractorUseCase.addExtractionHistory(
                            ExtractionHistoryItem(
                                aabName = aabName,
                                outputPath = output,
                                format = formatOption,
                                usedDebugKeystore = extractorFormData.useDebugKeystore,
                                createdAt = currentTimeMillis()
                            )
                        )
                    }
                },
                onFailure = { errorMsg ->
                    updateState {
                        it.copy(
                            loading = false,
                            errorMsg = errorMsg,
                            showErrorDialog = errorMsg.type != ErrorType.NONE
                        )
                    }
                }
            )
        }
    }

    private fun clearExtractedResult() {
        updateState {
            it.copy(
                extractedApksPath = "",
                successMsg = SuccessMsg()
            )
        }
    }

    private fun installApks(extractorFormData: ExtractorFormData) {
        val settingsData = extractorFormData.settingsData
            ?: _extractorState.value.settingsData
            ?: if (!isDesktop) SettingsData("", "", "") else null
        installPath(
            path = _extractorState.value.extractedApksPath,
            isApks = true,
            settingsData = settingsData
        )
    }

    private fun installApk(extractorFormData: ExtractorFormData) {
        val settingsData = extractorFormData.settingsData
            ?: _extractorState.value.settingsData
            ?: if (!isDesktop) SettingsData("", "", "") else null
        installPath(
            path = _extractorState.value.extractedApksPath,
            isApks = false,
            settingsData = settingsData
        )
    }

    private fun installHistoryItem(item: ExtractionHistoryItem) {
        val settingsData = _extractorState.value.settingsData
            ?: if (!isDesktop) SettingsData("", "", "") else null
        installPath(
            path = item.outputPath,
            isApks = item.format == ExtractorOption.APKS,
            settingsData = settingsData
        )
    }

    private fun installPath(
        path: String,
        isApks: Boolean,
        settingsData: SettingsData?
    ) {
        updateState { it.copy(loading = true) }
        val deviceId = _extractorState.value.selectedDeviceId
        if (settingsData == null) {
            updateState {
                it.copy(
                    loading = false,
                    errorMsg = ErrorMsg(type = ErrorType.INVALID_SETTINGS),
                    showErrorDialog = true
                )
            }
            return
        }

        viewModelScope.launch {
            if (isApks) {
                extractorUseCase.installApks(
                    apksPath = path,
                    settingsData = settingsData,
                    deviceId = deviceId,
                    onSuccess = {
                        updateState {
                            it.copy(
                                loading = false,
                                lastInstalledIsApks = true,
                                successMsg = SuccessMsg(type = SuccessMsgType.INSTALL_APKS)
                            )
                        }
                    },
                    onFailure = { errorMsg ->
                        updateState {
                            it.copy(
                                loading = false,
                                errorMsg = errorMsg,
                                showErrorDialog = errorMsg.type != ErrorType.NONE
                            )
                        }
                    }
                )
            } else {
                extractorUseCase.installApk(
                    apkPath = path,
                    settingsData = settingsData,
                    deviceId = deviceId,
                    onSuccess = {
                        updateState {
                            it.copy(
                                loading = false,
                                lastInstalledIsApks = false,
                                successMsg = SuccessMsg(type = SuccessMsgType.INSTALL_APKS)
                            )
                        }
                    },
                    onFailure = { errorMsg ->
                        updateState {
                            it.copy(
                                loading = false,
                                errorMsg = errorMsg,
                                showErrorDialog = errorMsg.type != ErrorType.NONE
                            )
                        }
                    }
                )
            }
        }
    }

    private fun setShowKeystoreRemoveDialog(show: Boolean) {
        updateState { it.copy(showKeystoreRemoveDialog = show) }
    }

    private fun setShowErrorDialog(show: Boolean) {
        updateState { it.copy(showErrorDialog = show) }
    }

    private fun updateAabPath(path: String, displayName: String) {
        val resolvedName = when {
            path.isBlank() -> ""
            displayName.isNotBlank() -> displayName
            else -> ""
        }
        updateState {
            it.copy(
                aabPath = path,
                aabDisplayName = resolvedName
            )
        }
    }

    private fun updateKeystore(keystore: Keystore, displayName: String?) {
        updateState { state ->
            val resolvedName = when {
                keystore.path.isBlank() -> ""
                displayName != null -> displayName
                keystore.path != state.keystore.path -> ""
                else -> state.keystoreDisplayName
            }
            state.copy(
                keystore = keystore,
                keystoreDisplayName = resolvedName
            )
        }
    }

    private fun updateUseDebugKeystore(useDebug: Boolean) {
        updateState { it.copy(useDebugKeystore = useDebug) }
    }

    private fun updateExtractOptions(options: List<RadioItem>) {
        updateState { it.copy(extractOptions = options) }
    }

    private fun updateSelectedExtractOption(option: RadioItem) {
        updateState { it.copy(selectedExtractOption = option) }
    }
}
