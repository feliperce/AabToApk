package feature.extractor.model

import feature.extractor.model.Keystore
import shared.settings.SettingsData
import ui.components.RadioItem

data class ExtractorFormData(
    val settingsData: SettingsData? = null,
    val keystore: Keystore = Keystore(),
    val useDebugKeystore: Boolean = false,
    val aabPath: String = "",
    val extractOptions: List<RadioItem> = listOf(),
    val selectedExtractOption: RadioItem
)

data class ExtractorFormDataCallback(
    val onKeystoreSpinnerItemChanged: (Keystore) -> Unit,
    val onKeystoreRemoveClick: () -> Unit,
    val onItemSelected: (radioItem: RadioItem) -> Unit
)