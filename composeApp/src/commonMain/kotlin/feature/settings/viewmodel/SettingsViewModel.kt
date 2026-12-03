package feature.settings.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import feature.settings.model.SettingsFormData
import feature.settings.repository.SettingsRepository
import feature.settings.state.SdkDetectionStatus
import feature.settings.state.SettingsIntent
import feature.settings.state.SettingsUiState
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
import shared.platform.detectAndroidSdkPaths
import shared.platform.isDesktop
import shared.platform.validateSettingsPaths
import shared.settings.SettingsData

class SettingsViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val intentChannel = Channel<SettingsIntent>(Channel.UNLIMITED)

    private val _settingsState = MutableStateFlow(SettingsUiState(isFormValid = false))
    val settingsState: StateFlow<SettingsUiState> = _settingsState.asStateFlow()

    init {
        handleIntents()
    }

    fun sendIntent(intent: SettingsIntent) {
        viewModelScope.launch {
            intentChannel.send(intent)
        }
    }

    private fun handleIntents() {
        intentChannel
            .consumeAsFlow()
            .onEach { intent ->
                when (intent) {
                    is SettingsIntent.GetSettings -> {
                        getSettings()
                    }
                    is SettingsIntent.GetIsFirstAccess -> {
                        getIsFirstAccess()
                    }
                    is SettingsIntent.SaveSettings -> {
                        saveSettings(intent.settingsFormData)
                    }
                    is SettingsIntent.ValidateForm -> {
                        validateForm(intent.settingsFormData)
                    }
                    is SettingsIntent.SaveIsFirstAccess -> {
                        saveIsFirstAccess(intent.isFirstAccess)
                    }
                    is SettingsIntent.UpdateFormData -> {
                        updateFormData(intent.settingsFormData)
                    }
                    is SettingsIntent.DetectAndroidSdk -> {
                        detectAndroidSdk()
                    }
                }
            }.launchIn(viewModelScope)
    }

    private fun updateState(stateReducer: (SettingsUiState) -> SettingsUiState) {
        _settingsState.update(stateReducer)
    }

    private fun getIsFirstAccess() {
        viewModelScope.launch {
            settingsRepository.getIsFirstAccess().collect { isFirstAccess ->
                updateState { it.copy(isFirstAccess = isFirstAccess) }
            }
        }
    }

    private fun getSettings() {
        viewModelScope.launch {
            settingsRepository.getSettings().collect { settingsData ->
                updateState { it.copy(settingsData = settingsData) }
            }
        }
    }

    private fun saveSettings(settingsFormData: SettingsFormData) {
        val settingsData = SettingsData(
            adbPath = settingsFormData.adbPath,
            buildToolsPath = settingsFormData.buildToolsPath,
            outputPath = settingsFormData.outputApksPath
        )

        viewModelScope.launch {
            settingsRepository.saveSettings(settingsData)
            updateState {
                it.copy(
                    successMsg = SuccessMsg(
                        type = SuccessMsgType.SETTINGS_CHANGED
                    )
                )
            }
        }
    }

    private fun saveIsFirstAccess(isFirstAccess: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveIsFirstAccess(isFirstAccess)
        }
    }

    private fun validateForm(settingsFormData: SettingsFormData) {
        viewModelScope.launch {
            val validation = withContext(Dispatchers.IO) {
                validateSettingsPaths(
                    adbPath = settingsFormData.adbPath,
                    buildToolsPath = settingsFormData.buildToolsPath,
                    outputPath = settingsFormData.outputApksPath
                )
            }
            updateState {
                it.copy(
                    pathValidation = validation,
                    isFormValid = if (isDesktop) validation.isAllValid else true
                )
            }
        }
    }

    private fun detectAndroidSdk() {
        viewModelScope.launch {
            val detected = withContext(Dispatchers.IO) {
                detectAndroidSdkPaths()
            }
            if (detected.hasSdkTools) {
                val current = _settingsState.value.settingsFormData
                val updatedForm = current.copy(
                    adbPath = detected.adbPath.ifEmpty { current.adbPath },
                    buildToolsPath = detected.buildToolsPath.ifEmpty { current.buildToolsPath },
                    outputApksPath = current.outputApksPath.ifEmpty { detected.outputPath }
                )
                val validation = withContext(Dispatchers.IO) {
                    validateSettingsPaths(
                        adbPath = updatedForm.adbPath,
                        buildToolsPath = updatedForm.buildToolsPath,
                        outputPath = updatedForm.outputApksPath
                    )
                }
                updateState {
                    it.copy(
                        settingsFormData = updatedForm,
                        pathValidation = validation,
                        isFormValid = if (isDesktop) validation.isAllValid else true,
                        sdkDetectionStatus = SdkDetectionStatus.FOUND,
                        sdkDetectionEventId = it.sdkDetectionEventId + 1
                    )
                }
            } else {
                updateState {
                    it.copy(
                        sdkDetectionStatus = SdkDetectionStatus.NOT_FOUND,
                        sdkDetectionEventId = it.sdkDetectionEventId + 1
                    )
                }
            }
        }
    }

    private fun updateFormData(settingsFormData: SettingsFormData) {
        updateState {
            it.copy(settingsFormData = settingsFormData)
        }
    }
}
