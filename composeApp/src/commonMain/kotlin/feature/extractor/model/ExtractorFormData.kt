package feature.extractor.model

import shared.settings.SettingsData
import ui.components.RadioItem

data class ExtractorFormData(
    val settingsData: SettingsData? = null,
    val keystore: Keystore = Keystore(),
    val keystoreDisplayName: String = "",
    val useDebugKeystore: Boolean = false,
    val aabPath: String = "",
    val aabDisplayName: String = "",
    val extractOptions: List<RadioItem> = listOf(),
    val selectedExtractOption: RadioItem
)

data class ExtractorFormDataCallback(
    val onKeystoreSpinnerItemChanged: (Keystore) -> Unit,
    val onKeystoreRemoveClick: () -> Unit,
    val onItemSelected: (radioItem: RadioItem) -> Unit
)
