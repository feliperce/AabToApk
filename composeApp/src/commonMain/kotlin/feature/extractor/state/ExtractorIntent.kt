package feature.extractor.state

import feature.extractor.model.Keystore
import feature.extractor.model.ExtractorFormData
import ui.components.RadioItem

sealed class ExtractorIntent {
    class ExtractAab(val extractorFormData: ExtractorFormData) : ExtractorIntent()
    class InstallApks(val extractorFormData: ExtractorFormData) : ExtractorIntent()
    class InstallApk(val extractorFormData: ExtractorFormData) : ExtractorIntent()
    class SaveKeystore(val keystore: Keystore) : ExtractorIntent()
    class RemoveKeystore(val keystore: Keystore) : ExtractorIntent()
    class SetShowKeystoreRemoveDialog(val show: Boolean) : ExtractorIntent()
    class SetShowErrorDialog(val show: Boolean) : ExtractorIntent()
    class UpdateAabPath(val path: String) : ExtractorIntent()
    class UpdateKeystore(val keystore: Keystore) : ExtractorIntent()
    class UpdateExtractOptions(val options: List<RadioItem>) : ExtractorIntent()
    class UpdateSelectedExtractOption(val option: RadioItem) : ExtractorIntent()
    data object GetSettingsData : ExtractorIntent()
    data object GetKeystoreData : ExtractorIntent()
}
