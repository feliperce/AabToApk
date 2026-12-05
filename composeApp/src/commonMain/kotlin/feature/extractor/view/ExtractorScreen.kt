package feature.extractor.view

import aabtoapk.composeapp.generated.resources.Res
import aabtoapk.composeapp.generated.resources.aab
import aabtoapk.composeapp.generated.resources.aab_extract_failure
import aabtoapk.composeapp.generated.resources.aab_extract_install
import aabtoapk.composeapp.generated.resources.aab_path
import aabtoapk.composeapp.generated.resources.alias
import aabtoapk.composeapp.generated.resources.apk_installed_success
import aabtoapk.composeapp.generated.resources.apks
import aabtoapk.composeapp.generated.resources.apks_installed_success
import aabtoapk.composeapp.generated.resources.cancel
import aabtoapk.composeapp.generated.resources.clear_file
import aabtoapk.composeapp.generated.resources.debug_keystore_builtin_ready
import aabtoapk.composeapp.generated.resources.debug_keystore_missing
import aabtoapk.composeapp.generated.resources.debug_keystore_ready
import aabtoapk.composeapp.generated.resources.debug_keystore_subtitle
import aabtoapk.composeapp.generated.resources.dismiss
import aabtoapk.composeapp.generated.resources.drop_aab_hint
import aabtoapk.composeapp.generated.resources.drop_file_active
import aabtoapk.composeapp.generated.resources.drop_keystore_hint
import aabtoapk.composeapp.generated.resources.error_extract_aab
import aabtoapk.composeapp.generated.resources.error_install_apks
import aabtoapk.composeapp.generated.resources.extract
import aabtoapk.composeapp.generated.resources.extracted_with_success
import aabtoapk.composeapp.generated.resources.extracting
import aabtoapk.composeapp.generated.resources.extraction_ready
import aabtoapk.composeapp.generated.resources.extractor_label
import aabtoapk.composeapp.generated.resources.extractor_subtitle
import aabtoapk.composeapp.generated.resources.go_to_settings
import aabtoapk.composeapp.generated.resources.hide_details
import aabtoapk.composeapp.generated.resources.hide_password
import aabtoapk.composeapp.generated.resources.hint_complete_keystore
import aabtoapk.composeapp.generated.resources.hint_configure_settings
import aabtoapk.composeapp.generated.resources.hint_debug_keystore_missing
import aabtoapk.composeapp.generated.resources.hint_select_aab
import aabtoapk.composeapp.generated.resources.install
import aabtoapk.composeapp.generated.resources.install_apk_error
import aabtoapk.composeapp.generated.resources.invalid_settings
import aabtoapk.composeapp.generated.resources.key_password
import aabtoapk.composeapp.generated.resources.keystore
import aabtoapk.composeapp.generated.resources.keystore_password
import aabtoapk.composeapp.generated.resources.keystore_path
import aabtoapk.composeapp.generated.resources.keystore_sign
import aabtoapk.composeapp.generated.resources.keystore_sign_error
import aabtoapk.composeapp.generated.resources.keystore_subtitle
import aabtoapk.composeapp.generated.resources.name
import aabtoapk.composeapp.generated.resources.open_folder
import aabtoapk.composeapp.generated.resources.open_settings
import aabtoapk.composeapp.generated.resources.output_format
import aabtoapk.composeapp.generated.resources.pay_attention
import aabtoapk.composeapp.generated.resources.remove
import aabtoapk.composeapp.generated.resources.remove_keystore
import aabtoapk.composeapp.generated.resources.remove_keystore_data
import aabtoapk.composeapp.generated.resources.select_name_to_save_keystore
import aabtoapk.composeapp.generated.resources.settings_need_configuration
import aabtoapk.composeapp.generated.resources.show_details
import aabtoapk.composeapp.generated.resources.show_password
import aabtoapk.composeapp.generated.resources.sign_failure
import aabtoapk.composeapp.generated.resources.universal_apk
import aabtoapk.composeapp.generated.resources.use_debug_keystore
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import feature.extractor.model.ExtractorFormData
import feature.extractor.model.ExtractorFormDataCallback
import feature.extractor.model.Keystore
import feature.extractor.state.ExtractorIntent
import feature.extractor.viewmodel.ExtractorViewModel
import io.github.feliperce.aabtoapk.utils.extractor.AdbDevice
import io.github.feliperce.aabtoapk.utils.extractor.ErrorType
import io.github.feliperce.aabtoapk.utils.extractor.ExtractorOption
import io.github.feliperce.aabtoapk.utils.extractor.SuccessMsgType
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.path
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import shared.platform.DebugKeystoreInfo
import shared.platform.openDirectoryInFileManager
import ui.components.CardType
import ui.components.ErrorDialog
import ui.components.FilePickerTextField
import ui.components.FormCard
import ui.components.MessageCard
import ui.components.PlatformVerticalScrollbar
import ui.components.RadioGroup
import ui.components.RadioItem
import ui.components.SpinnerItem
import ui.components.SpinnerTextInput
import ui.components.aabInputType
import ui.components.keystoreInputType
import ui.theme.AabToApkTheme
import ui.theme.LocalSemanticColors

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExtractorScreen(
    snackbarHostState: SnackbarHostState,
    extractorViewModel: ExtractorViewModel = koinViewModel(),
    onNavigateToSettings: () -> Unit = {}
) {
    val extractorUiState by extractorViewModel.extractorState.collectAsState()

    val extractorFormData = ExtractorFormData(
        settingsData = extractorUiState.settingsData,
        keystore = extractorUiState.keystore,
        keystoreDisplayName = extractorUiState.keystoreDisplayName,
        useDebugKeystore = extractorUiState.useDebugKeystore,
        aabPath = extractorUiState.aabPath,
        aabDisplayName = extractorUiState.aabDisplayName,
        extractOptions = extractorUiState.extractOptions,
        selectedExtractOption = extractorUiState.selectedExtractOption ?: RadioItem(text = "")
    )

    var lastHandledSuccessId by remember { mutableStateOf(extractorUiState.successMsg.id) }

    val apksText = stringResource(Res.string.apks)
    val universalApkText = stringResource(Res.string.universal_apk)

    LaunchedEffect(Unit) {
        if (extractorUiState.extractOptions.isEmpty()) {
            val extractorOptionsList = if (shared.platform.isDesktop) {
                listOf(
                    RadioItem(
                        id = ExtractorOption.APKS.name,
                        text = apksText,
                        data = ExtractorOption.APKS,
                        isSelected = true
                    ),
                    RadioItem(
                        id = ExtractorOption.UNIVERSAL_APK.name,
                        data = ExtractorOption.UNIVERSAL_APK,
                        text = universalApkText
                    )
                )
            } else {
                listOf(
                    RadioItem(
                        id = ExtractorOption.UNIVERSAL_APK.name,
                        data = ExtractorOption.UNIVERSAL_APK,
                        text = universalApkText,
                        isSelected = true
                    )
                )
            }
            extractorViewModel.sendIntent(ExtractorIntent.UpdateExtractOptions(extractorOptionsList))
            extractorViewModel.sendIntent(ExtractorIntent.UpdateSelectedExtractOption(extractorOptionsList[0]))
        }
        extractorViewModel.sendIntent(ExtractorIntent.GetSettingsData)
        extractorViewModel.sendIntent(ExtractorIntent.GetKeystoreData)
        extractorViewModel.sendIntent(ExtractorIntent.GetExtractionHistory)
        extractorViewModel.sendIntent(ExtractorIntent.CheckDebugKeystore)
    }

    val onFormDataChange: (ExtractorFormData) -> Unit = { newFormData ->
        if (newFormData.aabPath != extractorFormData.aabPath ||
            newFormData.aabDisplayName != extractorFormData.aabDisplayName
        ) {
            extractorViewModel.sendIntent(
                ExtractorIntent.UpdateAabPath(
                    path = newFormData.aabPath,
                    displayName = newFormData.aabDisplayName
                )
            )
        }
        if (newFormData.keystore != extractorFormData.keystore ||
            newFormData.keystoreDisplayName != extractorFormData.keystoreDisplayName
        ) {
            val displayNameOverride = if (newFormData.keystoreDisplayName != extractorFormData.keystoreDisplayName) {
                newFormData.keystoreDisplayName
            } else {
                null
            }
            extractorViewModel.sendIntent(
                ExtractorIntent.UpdateKeystore(
                    keystore = newFormData.keystore,
                    displayName = displayNameOverride
                )
            )
        }
        if (newFormData.useDebugKeystore != extractorFormData.useDebugKeystore) {
            extractorViewModel.sendIntent(ExtractorIntent.UpdateUseDebugKeystore(newFormData.useDebugKeystore))
        }
    }

    val onInstallClick: () -> Unit = {
        if (extractorFormData.selectedExtractOption.data == ExtractorOption.APKS) {
            extractorViewModel.sendIntent(
                ExtractorIntent.InstallApks(
                    extractorFormData = extractorFormData
                )
            )
        } else {
            extractorViewModel.sendIntent(
                ExtractorIntent.InstallApk(
                    extractorFormData = extractorFormData
                )
            )
        }
    }

    val installText = stringResource(Res.string.install)

    val successMsg = getSuccessMessage(
        successType = extractorUiState.successMsg.type,
        extractedPath = extractorUiState.extractedApksPath,
        isApks = extractorUiState.lastInstalledIsApks
    )

    LaunchedEffect(extractorUiState.successMsg.id) {
        if (extractorUiState.successMsg.id != lastHandledSuccessId) {
            lastHandledSuccessId = extractorUiState.successMsg.id
            if (successMsg.isNotEmpty()) {
                if (extractorUiState.successMsg.type == SuccessMsgType.EXTRACT_AAB) {
                    val result = snackbarHostState
                        .showSnackbar(
                            message = successMsg,
                            actionLabel = installText,
                            duration = SnackbarDuration.Indefinite
                        )
                    when (result) {
                        SnackbarResult.ActionPerformed -> onInstallClick()
                        SnackbarResult.Dismissed -> { }
                    }
                } else {
                    snackbarHostState
                        .showSnackbar(
                            message = successMsg,
                            duration = SnackbarDuration.Long
                        )
                }
            }
        }
    }

    ErrorDialog(
        visible = extractorUiState.showErrorDialog,
        onDismiss = {
            extractorViewModel.sendIntent(ExtractorIntent.SetShowErrorDialog(false))
        },
        title = getErrorTitle(extractorUiState.errorMsg.type),
        msg = getErrorMessage(extractorUiState.errorMsg.type),
        detail = extractorUiState.errorMsg.detail,
        showDetailsLabel = stringResource(Res.string.show_details),
        hideDetailsLabel = stringResource(Res.string.hide_details)
    )

    val extractorFormDataCallback = ExtractorFormDataCallback(
        onKeystoreSpinnerItemChanged = { keystore ->
            extractorViewModel.sendIntent(ExtractorIntent.UpdateKeystore(keystore))
        },
        onKeystoreRemoveClick = {
            extractorViewModel.sendIntent(ExtractorIntent.SetShowKeystoreRemoveDialog(true))
        },
        onItemSelected = { item ->
            extractorViewModel.sendIntent(ExtractorIntent.UpdateSelectedExtractOption(item))
        }
    )

    if (extractorUiState.showKeystoreRemoveDialog) {
        KeystoreRemovalDialog(
            keystoreName = extractorFormData.keystore.name,
            onDismiss = {
                extractorViewModel.sendIntent(ExtractorIntent.SetShowKeystoreRemoveDialog(false))
            },
            onPositiveButtonClick = {
                extractorViewModel.sendIntent(
                    ExtractorIntent.RemoveKeystore(extractorFormData.keystore)
                )
            }
        )
    }

    val needsSettingsConfig = shared.platform.isDesktop && extractorUiState.settingsValidation?.isAllValid == false
    val scrollState = rememberScrollState()

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
            contentAlignment = Alignment.TopStart
        ) {
            ExtractorContent(
                modifier = Modifier
                    .widthIn(max = 1080.dp)
                    .fillMaxWidth()
                    .padding(
                        start = if (shared.platform.isDesktop) 32.dp else 16.dp,
                        end = if (shared.platform.isDesktop) 32.dp else 16.dp,
                        top = if (shared.platform.isDesktop) 24.dp else 16.dp,
                        bottom = if (shared.platform.isDesktop) 24.dp else 16.dp
                    ),
                keystoreList = extractorUiState.keystoreList,
                extractorFormData = extractorFormData,
                extractorFormDataCallback = extractorFormDataCallback,
                onFormDataChange = onFormDataChange,
                isLoading = extractorUiState.loading,
                extractedPath = extractorUiState.extractedApksPath,
                needsSettingsConfig = needsSettingsConfig,
                debugKeystoreInfo = extractorUiState.debugKeystoreInfo,
                adbDevices = extractorUiState.adbDevices,
                selectedDeviceId = extractorUiState.selectedDeviceId,
                isRefreshingDevices = extractorUiState.isRefreshingDevices,
                selectedExtractOption = extractorFormData.selectedExtractOption,
                onOpenSettingsClick = onNavigateToSettings,
                onInstallClick = onInstallClick,
                onSelectAdbDevice = { deviceId ->
                    extractorViewModel.sendIntent(ExtractorIntent.SelectAdbDevice(deviceId))
                },
                onRefreshAdbDevices = {
                    extractorViewModel.sendIntent(ExtractorIntent.RefreshAdbDevices)
                },
                onOpenFolderClick = {
                    openDirectoryInFileManager(extractorUiState.extractedApksPath)
                },
                onDismissExtractedClick = {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    extractorViewModel.sendIntent(ExtractorIntent.ClearExtractedResult)
                },
                onExtractApksButtonClick = {
                    extractorViewModel.sendIntent(
                        ExtractorIntent.ExtractAab(
                            extractorFormData = extractorFormData
                        )
                    )
                }
            )
        }

        PlatformVerticalScrollbar(
            scrollState = scrollState,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(vertical = 6.dp, horizontal = 4.dp)
        )

        AnimatedVisibility(
            visible = extractorUiState.loading,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ContainedLoadingIndicator()
                        Text(
                            text = stringResource(Res.string.extracting),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExtractorContent(
    modifier: Modifier = Modifier,
    extractorFormData: ExtractorFormData,
    keystoreList: List<Keystore>,
    extractorFormDataCallback: ExtractorFormDataCallback,
    selectedExtractOption: RadioItem,
    isLoading: Boolean,
    extractedPath: String = "",
    needsSettingsConfig: Boolean = false,
    debugKeystoreInfo: DebugKeystoreInfo = DebugKeystoreInfo(),
    adbDevices: List<AdbDevice> = emptyList(),
    selectedDeviceId: String? = null,
    isRefreshingDevices: Boolean = false,
    onFormDataChange: (ExtractorFormData) -> Unit,
    onOpenSettingsClick: () -> Unit = {},
    onInstallClick: () -> Unit = {},
    onSelectAdbDevice: (String) -> Unit = {},
    onRefreshAdbDevices: () -> Unit = {},
    onOpenFolderClick: () -> Unit = {},
    onDismissExtractedClick: () -> Unit = {},
    onExtractApksButtonClick: () -> Unit
) {
    val keystore = extractorFormData.keystore
    val validationHint = when {
        needsSettingsConfig -> stringResource(Res.string.hint_configure_settings)
        extractorFormData.aabPath.isBlank() -> stringResource(Res.string.hint_select_aab)
        shared.platform.isDesktop && extractorFormData.useDebugKeystore && !debugKeystoreInfo.exists ->
            stringResource(Res.string.hint_debug_keystore_missing)
        !extractorFormData.useDebugKeystore && (
            keystore.path.isBlank() ||
                keystore.keyAlias.isBlank() ||
                keystore.password.isBlank() ||
                keystore.keyPassword.isBlank()
            ) -> stringResource(Res.string.hint_complete_keystore)
        else -> null
    }
    val canExtract = validationHint == null && !isLoading

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (shared.platform.isDesktop) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.extractor_label),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(Res.string.extractor_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!needsSettingsConfig) {
                    Spacer(modifier = Modifier.width(16.dp))
                    AdbDeviceSelector(
                        devices = adbDevices,
                        selectedDeviceId = selectedDeviceId,
                        isRefreshing = isRefreshingDevices,
                        enabled = !isLoading,
                        onSelectDevice = onSelectAdbDevice,
                        onRefreshDevices = onRefreshAdbDevices
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        AnimatedVisibility(
            visible = needsSettingsConfig,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            MessageCard(
                msg = stringResource(Res.string.settings_need_configuration),
                title = stringResource(Res.string.pay_attention),
                cardType = CardType.WARNING,
                action = {
                    OutlinedButton(
                        onClick = onOpenSettingsClick,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(Res.string.open_settings),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            )
        }

        AnimatedVisibility(
            visible = extractedPath.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            val displayedOutput = if (shared.platform.isDesktop) {
                extractedPath
            } else {
                extractedPath.substringAfterLast('/').substringAfterLast('\\')
            }
            MessageCard(
                title = stringResource(Res.string.extraction_ready),
                msg = displayedOutput,
                cardType = CardType.SUCCESS,
                action = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (shared.platform.isDesktop) {
                            OutlinedButton(
                                onClick = onOpenFolderClick,
                                shapes = ButtonDefaults.shapes(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(Res.string.open_folder),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = onInstallClick,
                            enabled = !isLoading,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.InstallMobile,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(Res.string.install))
                        }

                        IconButton(
                            onClick = onDismissExtractedClick,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(Res.string.dismiss),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useTwoColumns = maxWidth >= 740.dp

            if (useTwoColumns) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    OutputForm(
                        modifier = Modifier.weight(0.86f),
                        extractorFormData = extractorFormData,
                        onFormDataChange = onFormDataChange,
                        isLoading = isLoading,
                        selectedExtractOption = selectedExtractOption,
                        onItemSelected = extractorFormDataCallback.onItemSelected
                    )

                    KeystoreSignForm(
                        modifier = Modifier.weight(1.14f),
                        keystoreList = keystoreList,
                        extractorFormData = extractorFormData,
                        debugKeystoreInfo = debugKeystoreInfo,
                        onFormDataChange = onFormDataChange,
                        isLoading = isLoading,
                        onItemChanged = extractorFormDataCallback.onKeystoreSpinnerItemChanged,
                        onKeystoreRemoveIconClick = extractorFormDataCallback.onKeystoreRemoveClick
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutputForm(
                        modifier = Modifier.fillMaxWidth(),
                        extractorFormData = extractorFormData,
                        onFormDataChange = onFormDataChange,
                        isLoading = isLoading,
                        selectedExtractOption = selectedExtractOption,
                        onItemSelected = extractorFormDataCallback.onItemSelected
                    )

                    KeystoreSignForm(
                        modifier = Modifier.fillMaxWidth(),
                        keystoreList = keystoreList,
                        extractorFormData = extractorFormData,
                        debugKeystoreInfo = debugKeystoreInfo,
                        onFormDataChange = onFormDataChange,
                        isLoading = isLoading,
                        onItemChanged = extractorFormDataCallback.onKeystoreSpinnerItemChanged,
                        onKeystoreRemoveIconClick = extractorFormDataCallback.onKeystoreRemoveClick
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (validationHint != null) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = validationHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            Button(
                modifier = Modifier.height(44.dp),
                onClick = onExtractApksButtonClick,
                enabled = canExtract,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Unarchive,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.extract),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun KeystoreSignForm(
    modifier: Modifier = Modifier,
    keystoreList: List<Keystore>,
    extractorFormData: ExtractorFormData,
    debugKeystoreInfo: DebugKeystoreInfo = DebugKeystoreInfo(),
    onFormDataChange: (ExtractorFormData) -> Unit,
    onItemChanged: (keystore: Keystore) -> Unit,
    onKeystoreRemoveIconClick: () -> Unit,
    isLoading: Boolean
) {
    val inputModifier = Modifier.fillMaxWidth()
    var passwordVisible by remember { mutableStateOf(false) }
    var keyPasswordVisible by remember { mutableStateOf(false) }
    val semantic = LocalSemanticColors.current

    val spinnerItems = keystoreList.map {
        SpinnerItem(
            name = it.name,
            data = it
        )
    }

    FormCard(
        modifier = modifier,
        title = stringResource(Res.string.keystore_sign),
        subtitle = stringResource(Res.string.keystore_subtitle),
        leadingIcon = Icons.Rounded.Key,
        actionIcon = if (extractorFormData.useDebugKeystore || extractorFormData.keystore.id == null) {
            null
        } else {
            Icons.Rounded.Delete
        },
        actionContentDescription = stringResource(Res.string.remove),
        isActionButtonEnabled = !isLoading,
        onActionClick = onKeystoreRemoveIconClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !isLoading) {
                        onFormDataChange(
                            extractorFormData.copy(
                                useDebugKeystore = !extractorFormData.useDebugKeystore
                            )
                        )
                    },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (extractorFormData.useDebugKeystore) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.use_debug_keystore),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(Res.string.debug_keystore_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Switch(
                        checked = extractorFormData.useDebugKeystore,
                        onCheckedChange = { checked ->
                            onFormDataChange(
                                extractorFormData.copy(useDebugKeystore = checked)
                            )
                        },
                        enabled = !isLoading
                    )
                }
            }

            AnimatedVisibility(
                visible = extractorFormData.useDebugKeystore,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                val found = if (shared.platform.isDesktop) debugKeystoreInfo.exists else true
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = if (found) semantic.successContainer else semantic.errorContainer,
                    border = BorderStroke(
                        width = 1.dp,
                        color = (if (found) semantic.successAccent else semantic.errorAccent).copy(alpha = 0.35f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (found) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (found) semantic.successAccent else semantic.errorAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                !shared.platform.isDesktop -> stringResource(Res.string.debug_keystore_builtin_ready)
                                found -> stringResource(Res.string.debug_keystore_ready, debugKeystoreInfo.path)
                                else -> stringResource(Res.string.debug_keystore_missing, debugKeystoreInfo.path)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (found) semantic.onSuccessContainer else semantic.onErrorContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = !extractorFormData.useDebugKeystore,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SpinnerTextInput(
                        modifier = inputModifier,
                        title = stringResource(Res.string.name),
                        initialText = extractorFormData.keystore.name,
                        placeholder = stringResource(Res.string.select_name_to_save_keystore),
                        items = spinnerItems,
                        isEnabled = !isLoading,
                        onItemChanged = { spinnerItem: SpinnerItem ->
                            var keystore: Keystore? = (spinnerItem.data as Keystore?)

                            keystore = keystore?.copy(
                                name = spinnerItem.name
                            ) ?: run {
                                val existingKeystore = keystoreList.find { it.name == spinnerItem.name }

                                if (existingKeystore != null) {
                                    existingKeystore.copy()
                                } else {
                                    Keystore(
                                        name = spinnerItem.name,
                                        path = extractorFormData.keystore.path,
                                        password = extractorFormData.keystore.password,
                                        keyAlias = extractorFormData.keystore.keyAlias,
                                        keyPassword = extractorFormData.keystore.keyPassword
                                    )
                                }
                            }

                            onItemChanged(keystore)
                        }
                    )

                    FilePickerTextField(
                        modifier = inputModifier,
                        initialText = extractorFormData.keystore.path,
                        displayText = if (!shared.platform.isDesktop) {
                            extractorFormData.keystoreDisplayName.ifBlank { null }
                        } else {
                            null
                        },
                        enabled = !isLoading,
                        onFileResult = {
                            onFormDataChange(
                                extractorFormData.copy(
                                    keystore = extractorFormData.keystore.copy(
                                        path = it.path
                                    ),
                                    keystoreDisplayName = it.name
                                )
                            )
                        },
                        label = stringResource(Res.string.keystore_path),
                        fileType = keystoreInputType,
                        pickerTitle = stringResource(Res.string.keystore),
                        enableDragAndDrop = shared.platform.isDesktop,
                        useDropZoneStyle = false,
                        acceptedExtensions = listOf("keystore", "jks", "p12", "pfx"),
                        dropHint = stringResource(Res.string.drop_keystore_hint),
                        dropActiveText = stringResource(Res.string.drop_file_active),
                        onFilePathDropped = { droppedPath ->
                            onFormDataChange(
                                extractorFormData.copy(
                                    keystore = extractorFormData.keystore.copy(
                                        path = droppedPath
                                    )
                                )
                            )
                        }
                    )

                    OutlinedTextField(
                        modifier = inputModifier,
                        value = extractorFormData.keystore.keyAlias,
                        enabled = !isLoading,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        onValueChange = {
                            onFormDataChange(
                                extractorFormData.copy(
                                    keystore = extractorFormData.keystore.copy(
                                        keyAlias = it
                                    )
                                )
                            )
                        },
                        label = {
                            Text(stringResource(Res.string.alias))
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            modifier = Modifier.weight(1f),
                            value = extractorFormData.keystore.password,
                            enabled = !isLoading,
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            onValueChange = {
                                onFormDataChange(
                                    extractorFormData.copy(
                                        keystore = extractorFormData.keystore.copy(
                                            password = it
                                        )
                                    )
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(Res.string.keystore_password),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                        contentDescription = if (passwordVisible) stringResource(Res.string.hide_password) else stringResource(Res.string.show_password)
                                    )
                                }
                            }
                        )

                        OutlinedTextField(
                            modifier = Modifier.weight(1f),
                            value = extractorFormData.keystore.keyPassword,
                            enabled = !isLoading,
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            onValueChange = {
                                onFormDataChange(
                                    extractorFormData.copy(
                                        keystore = extractorFormData.keystore.copy(
                                            keyPassword = it
                                        )
                                    )
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(Res.string.key_password),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            visualTransformation = if (keyPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { keyPasswordVisible = !keyPasswordVisible }) {
                                    Icon(
                                        imageVector = if (keyPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                        contentDescription = if (keyPasswordVisible) stringResource(Res.string.hide_password) else stringResource(Res.string.show_password)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OutputForm(
    modifier: Modifier = Modifier,
    extractorFormData: ExtractorFormData,
    onFormDataChange: (ExtractorFormData) -> Unit,
    onItemSelected: (item: RadioItem) -> Unit,
    selectedExtractOption: RadioItem,
    isLoading: Boolean
) {
    FormCard(
        modifier = modifier,
        title = stringResource(Res.string.aab_extract_install),
        leadingIcon = Icons.Rounded.Inventory2
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            FilePickerTextField(
                modifier = Modifier.fillMaxWidth(),
                initialText = extractorFormData.aabPath,
                displayText = if (!shared.platform.isDesktop) {
                    extractorFormData.aabDisplayName.ifBlank { null }
                } else {
                    null
                },
                enabled = !isLoading,
                onFileResult = {
                    onFormDataChange(
                        extractorFormData.copy(
                            aabPath = it.path,
                            aabDisplayName = it.name
                        )
                    )
                },
                label = stringResource(Res.string.aab_path),
                fileType = aabInputType,
                pickerTitle = stringResource(Res.string.aab),
                enableDragAndDrop = shared.platform.isDesktop,
                useDropZoneStyle = shared.platform.isDesktop,
                acceptedExtensions = listOf("aab"),
                dropHint = stringResource(Res.string.drop_aab_hint),
                dropActiveText = stringResource(Res.string.drop_file_active),
                onFilePathDropped = { droppedPath ->
                    onFormDataChange(
                        extractorFormData.copy(
                            aabPath = droppedPath,
                            aabDisplayName = ""
                        )
                    )
                },
                onClear = {
                    onFormDataChange(
                        extractorFormData.copy(
                            aabPath = "",
                            aabDisplayName = ""
                        )
                    )
                },
                clearContentDescription = stringResource(Res.string.clear_file)
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.output_format),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (extractorFormData.extractOptions.size > 1) {
                    RadioGroup(
                        radioOptions = extractorFormData.extractOptions,
                        isEnabled = !isLoading,
                        onItemSelected = onItemSelected,
                        selectedOption = selectedExtractOption
                    )
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = selectedExtractOption.text.ifBlank { stringResource(Res.string.universal_apk) },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KeystoreRemovalDialog(
    keystoreName: String,
    onPositiveButtonClick: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(stringResource(Res.string.remove_keystore_data))
        },
        text = {
            Text(stringResource(Res.string.remove_keystore, keystoreName))
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes()
            ) {
                Text(stringResource(Res.string.cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onPositiveButtonClick()
                    onDismiss()
                },
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(stringResource(Res.string.remove))
            }
        }
    )
}

@Composable
fun getErrorMessage(errorType: ErrorType): String {
    return when (errorType) {
        ErrorType.SIGN_FAILURE -> stringResource(Res.string.keystore_sign_error)
        ErrorType.AAB_EXTRACT_FAILURE -> stringResource(Res.string.error_extract_aab)
        ErrorType.INSTALL_APK_ERROR -> stringResource(Res.string.error_install_apks)
        ErrorType.INVALID_SETTINGS -> stringResource(Res.string.go_to_settings)
        else -> ""
    }
}

@Composable
fun getErrorTitle(errorType: ErrorType): String {
    return when (errorType) {
        ErrorType.SIGN_FAILURE -> stringResource(Res.string.sign_failure)
        ErrorType.AAB_EXTRACT_FAILURE -> stringResource(Res.string.aab_extract_failure)
        ErrorType.INSTALL_APK_ERROR -> stringResource(Res.string.install_apk_error)
        ErrorType.INVALID_SETTINGS -> stringResource(Res.string.invalid_settings)
        else -> ""
    }
}

@Composable
fun getSuccessMessage(successType: SuccessMsgType, extractedPath: String, isApks: Boolean): String {
    val displayPath = if (shared.platform.isDesktop) {
        extractedPath
    } else {
        extractedPath.substringAfterLast('/').substringAfterLast('\\')
    }
    return when (successType) {
        SuccessMsgType.EXTRACT_AAB -> stringResource(Res.string.extracted_with_success, displayPath)
        SuccessMsgType.INSTALL_APKS -> if (isApks) stringResource(Res.string.apks_installed_success) else stringResource(Res.string.apk_installed_success)
        else -> ""
    }
}

@Composable
@Preview
private fun ExtractorContentPreview() {
    val options = listOf(
        RadioItem(text = "APKS", isSelected = true),
        RadioItem(text = "Universal APK")
    )
    AabToApkTheme {
        ExtractorContent(
            extractorFormData = ExtractorFormData(
                selectedExtractOption = options.first(),
                extractOptions = options
            ),
            keystoreList = emptyList(),
            extractorFormDataCallback = ExtractorFormDataCallback({}, {}, {}),
            selectedExtractOption = options.first(),
            isLoading = false,
            onFormDataChange = {},
            onExtractApksButtonClick = {}
        )
    }
}

@Composable
@Preview
private fun KeystoreSignFormPreview() {
    AabToApkTheme {
        KeystoreSignForm(
            keystoreList = emptyList(),
            onFormDataChange = {},
            extractorFormData = ExtractorFormData(selectedExtractOption = RadioItem(text = "APKS")),
            isLoading = false,
            onItemChanged = {},
            onKeystoreRemoveIconClick = {}
        )
    }
}

@Composable
@Preview
private fun KeystoreSignFormDebugPreview() {
    AabToApkTheme {
        KeystoreSignForm(
            keystoreList = emptyList(),
            onFormDataChange = {},
            extractorFormData = ExtractorFormData(
                useDebugKeystore = true,
                selectedExtractOption = RadioItem(text = "APKS")
            ),
            debugKeystoreInfo = DebugKeystoreInfo(
                path = "/home/user/.android/debug.keystore",
                exists = true
            ),
            isLoading = false,
            onItemChanged = {},
            onKeystoreRemoveIconClick = {}
        )
    }
}

@Composable
@Preview
private fun OutputFormPreview() {
    AabToApkTheme {
        OutputForm(
            onFormDataChange = {},
            extractorFormData = ExtractorFormData(
                selectedExtractOption = RadioItem(text = "APKS"),
                extractOptions = listOf(RadioItem(text = "APKS"), RadioItem(text = "Universal APK"))
            ),
            isLoading = false,
            selectedExtractOption = RadioItem(text = "APKS"),
            onItemSelected = {}
        )
    }
}

@Composable
@Preview
private fun OutputFormSingleOptionPreview() {
    AabToApkTheme {
        val universal = RadioItem(text = "Universal APK", isSelected = true)
        OutputForm(
            onFormDataChange = {},
            extractorFormData = ExtractorFormData(
                selectedExtractOption = universal,
                extractOptions = listOf(universal)
            ),
            isLoading = false,
            selectedExtractOption = universal,
            onItemSelected = {}
        )
    }
}

@Composable
@Preview
private fun KeystoreRemovalDialogPreview() {
    AabToApkTheme {
        KeystoreRemovalDialog(
            keystoreName = "Production",
            onPositiveButtonClick = {},
            onDismiss = {}
        )
    }
}
