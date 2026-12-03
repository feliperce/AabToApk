package feature.settings.state

import feature.settings.model.SettingsFormData
import io.github.feliperce.aabtoapk.utils.extractor.SuccessMsg
import shared.platform.SettingsPathValidation
import shared.settings.SettingsData

enum class SdkDetectionStatus {
    NONE,
    FOUND,
    NOT_FOUND
}

data class SettingsUiState(
    val settingsData: SettingsData? = null,
    val settingsFormData: SettingsFormData = SettingsFormData(),
    val pathValidation: SettingsPathValidation = SettingsPathValidation(),
    val isFormValid: Boolean = false,
    val isFirstAccess: Boolean = true,
    val successMsg: SuccessMsg = SuccessMsg(),
    val sdkDetectionStatus: SdkDetectionStatus = SdkDetectionStatus.NONE,
    val sdkDetectionEventId: Int = 0
)
