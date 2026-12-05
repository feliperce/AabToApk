package feature.extractor.state

import feature.extractor.model.ExtractionHistoryItem
import feature.extractor.model.Keystore
import io.github.feliperce.aabtoapk.utils.extractor.AdbDevice
import io.github.feliperce.aabtoapk.utils.extractor.ErrorMsg
import io.github.feliperce.aabtoapk.utils.extractor.SuccessMsg
import shared.platform.DebugKeystoreInfo
import shared.platform.SettingsPathValidation
import shared.settings.SettingsData
import ui.components.RadioItem

data class ExtractorUiState(
    val loading: Boolean = false,
    val errorMsg: ErrorMsg = ErrorMsg(),
    val successMsg: SuccessMsg = SuccessMsg(),
    val extractedApksPath: String = "",
    val lastInstalledIsApks: Boolean = true,
    val settingsData: SettingsData? = null,
    val settingsValidation: SettingsPathValidation? = null,
    val debugKeystoreInfo: DebugKeystoreInfo = DebugKeystoreInfo(),
    val keystoreList: List<Keystore> = listOf(),
    val extractionHistory: List<ExtractionHistoryItem> = emptyList(),
    val adbDevices: List<AdbDevice> = emptyList(),
    val selectedDeviceId: String? = null,
    val isRefreshingDevices: Boolean = false,
    val showKeystoreRemoveDialog: Boolean = false,
    val showErrorDialog: Boolean = false,
    val aabPath: String = "",
    val aabDisplayName: String = "",
    val keystore: Keystore = Keystore(),
    val keystoreDisplayName: String = "",
    val useDebugKeystore: Boolean = shared.platform.isAndroid,
    val extractOptions: List<RadioItem> = listOf(),
    val selectedExtractOption: RadioItem? = null
)
