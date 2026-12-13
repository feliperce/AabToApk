package feature.extractor.state

import feature.extractor.model.ExtractionHistoryItem
import feature.extractor.model.ExtractorFormData
import feature.extractor.model.Keystore
import ui.components.RadioItem

sealed class ExtractorIntent {
    class ExtractAab(val extractorFormData: ExtractorFormData) : ExtractorIntent()
    class InstallApks(val extractorFormData: ExtractorFormData) : ExtractorIntent()
    class InstallApk(val extractorFormData: ExtractorFormData) : ExtractorIntent()
    class InstallHistoryItem(val item: ExtractionHistoryItem) : ExtractorIntent()
    class SaveKeystore(val keystore: Keystore) : ExtractorIntent()
    class RemoveKeystore(val keystore: Keystore) : ExtractorIntent()
    class SetShowKeystoreRemoveDialog(val show: Boolean) : ExtractorIntent()
    class SetShowErrorDialog(val show: Boolean) : ExtractorIntent()
    class UpdateAabPath(val path: String, val displayName: String = "") : ExtractorIntent()
    class UpdateKeystore(val keystore: Keystore, val displayName: String? = null) : ExtractorIntent()
    class UpdateUseDebugKeystore(val useDebug: Boolean) : ExtractorIntent()
    class UpdateExtractOptions(val options: List<RadioItem>) : ExtractorIntent()
    class UpdateSelectedExtractOption(val option: RadioItem) : ExtractorIntent()
    class SelectAdbDevice(val deviceId: String?) : ExtractorIntent()
    class DeleteExtractionHistoryItem(val id: Long) : ExtractorIntent()
    data object GetSettingsData : ExtractorIntent()
    data object CheckDebugKeystore : ExtractorIntent()
    data object GetKeystoreData : ExtractorIntent()
    data object GetExtractionHistory : ExtractorIntent()
    data object ClearExtractionHistory : ExtractorIntent()
    data object RefreshAdbDevices : ExtractorIntent()
    data object ClearExtractedResult : ExtractorIntent()
}
