package feature.settings.state

import shared.settings.SettingsData
import io.github.feliperce.aabtoapk.utils.extractor.SuccessMsg
import feature.settings.model.SettingsFormData

data class SettingsUiState (
    val settingsData: SettingsData? = null,
    val settingsFormData: SettingsFormData = SettingsFormData(),
    val isFormValid: Boolean = false,
    val isFirstAccess: Boolean = true,
    val successMsg: SuccessMsg = SuccessMsg()
)
