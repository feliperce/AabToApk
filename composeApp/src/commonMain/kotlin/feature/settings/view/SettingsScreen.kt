package feature.settings.view

import aabtoapk.composeapp.generated.resources.Res
import aabtoapk.composeapp.generated.resources.aapt2_binary_missing
import aabtoapk.composeapp.generated.resources.adb_binary_missing
import aabtoapk.composeapp.generated.resources.adb_dir_path
import aabtoapk.composeapp.generated.resources.adb_directory
import aabtoapk.composeapp.generated.resources.android_no_settings_needed
import aabtoapk.composeapp.generated.resources.android_tools
import aabtoapk.composeapp.generated.resources.android_tools_subtitle
import aabtoapk.composeapp.generated.resources.build_tools_dir_path
import aabtoapk.composeapp.generated.resources.build_tools_directory
import aabtoapk.composeapp.generated.resources.configured
import aabtoapk.composeapp.generated.resources.detect_sdk
import aabtoapk.composeapp.generated.resources.not_configured
import aabtoapk.composeapp.generated.resources.output_dir_path
import aabtoapk.composeapp.generated.resources.output_directory
import aabtoapk.composeapp.generated.resources.output_section
import aabtoapk.composeapp.generated.resources.output_section_subtitle
import aabtoapk.composeapp.generated.resources.save_settings
import aabtoapk.composeapp.generated.resources.sdk_detected_success
import aabtoapk.composeapp.generated.resources.sdk_not_found
import aabtoapk.composeapp.generated.resources.settings_changed_success
import aabtoapk.composeapp.generated.resources.settings_subtitle
import aabtoapk.composeapp.generated.resources.settings_title
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import feature.settings.model.SettingsFormData
import feature.settings.model.SettingsFormDataCallback
import feature.settings.state.SdkDetectionStatus
import feature.settings.state.SettingsIntent
import feature.settings.viewmodel.SettingsViewModel
import io.github.feliperce.aabtoapk.utils.extractor.SuccessMsgType
import io.github.vinceglb.filekit.path
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import shared.platform.SettingsPathValidation
import ui.components.DirectoryPickerTextField
import ui.components.FormCard
import ui.components.PlatformVerticalScrollbar
import ui.theme.AabToApkTheme
import ui.theme.LocalSemanticColors

@Composable
fun SettingsScreen(
    snackbarHostState: SnackbarHostState
) {
    val settingsViewModel = koinViewModel<SettingsViewModel>()

    val settingsUiState by settingsViewModel.settingsState.collectAsState()

    val settingsFormData = settingsUiState.settingsFormData

    val onFormDataChange: (SettingsFormData) -> Unit = { newFormData ->
        settingsViewModel.sendIntent(
            SettingsIntent.UpdateFormData(newFormData)
        )
        settingsViewModel.sendIntent(
            SettingsIntent.ValidateForm(newFormData)
        )
    }

    LaunchedEffect(Unit) {
        settingsViewModel.sendIntent(
            SettingsIntent.GetSettings
        )
        settingsViewModel.sendIntent(
            SettingsIntent.GetIsFirstAccess
        )
    }

    LaunchedEffect(settingsUiState.settingsData) {
        settingsUiState.settingsData?.let {
            val newFormData = settingsFormData.copy(
                adbPath = it.adbPath,
                outputApksPath = it.outputPath,
                buildToolsPath = it.buildToolsPath
            )
            settingsViewModel.sendIntent(SettingsIntent.UpdateFormData(newFormData))
            settingsViewModel.sendIntent(SettingsIntent.ValidateForm(newFormData))
        }
    }

    val successMsg = getSuccessMessage(
        successType = settingsUiState.successMsg.type
    )

    LaunchedEffect(settingsUiState.successMsg.id) {
        if (successMsg.isNotEmpty()) {
            snackbarHostState.showSnackbar(
                message = successMsg,
                duration = SnackbarDuration.Short
            )
        }
    }

    val sdkDetectedMsg = stringResource(Res.string.sdk_detected_success)
    val sdkNotFoundMsg = stringResource(Res.string.sdk_not_found)

    LaunchedEffect(settingsUiState.sdkDetectionEventId) {
        if (settingsUiState.sdkDetectionEventId > 0) {
            val message = when (settingsUiState.sdkDetectionStatus) {
                SdkDetectionStatus.FOUND -> sdkDetectedMsg
                SdkDetectionStatus.NOT_FOUND -> sdkNotFoundMsg
                SdkDetectionStatus.NONE -> ""
            }
            if (message.isNotEmpty()) {
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    val settingsFormDataCallback = SettingsFormDataCallback(
        onSaveButtonClick = {
            settingsViewModel.sendIntent(
                SettingsIntent.SaveSettings(settingsFormData)
            )
            settingsViewModel.sendIntent(
                SettingsIntent.SaveIsFirstAccess(false)
            )
        },
        onDetectSdkClick = {
            settingsViewModel.sendIntent(SettingsIntent.DetectAndroidSdk)
        }
    )

    val scrollState = rememberScrollState()

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
            contentAlignment = Alignment.TopStart
        ) {
            SettingsContent(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (shared.platform.isDesktop) 32.dp else 16.dp,
                        vertical = if (shared.platform.isDesktop) 24.dp else 16.dp
                    ),
                settingsFormData = settingsFormData,
                pathValidation = settingsUiState.pathValidation,
                settingsFormDataCallback = settingsFormDataCallback,
                isFormValid = settingsUiState.isFormValid,
                onSettingsFormChange = onFormDataChange
            )
        }

        PlatformVerticalScrollbar(
            scrollState = scrollState,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(vertical = 6.dp, horizontal = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsContent(
    modifier: Modifier = Modifier,
    isFormValid: Boolean,
    settingsFormData: SettingsFormData,
    pathValidation: SettingsPathValidation = SettingsPathValidation(),
    settingsFormDataCallback: SettingsFormDataCallback,
    onSettingsFormChange: (settingsFormData: SettingsFormData) -> Unit
) {
    val sdkReady = pathValidation.isAdbValid && pathValidation.isBuildToolsValid
    val outputReady = pathValidation.isOutputValid
    val adbBinaryMissing = settingsFormData.adbPath.isNotEmpty() && !pathValidation.isAdbValid
    val aapt2BinaryMissing = settingsFormData.buildToolsPath.isNotEmpty() && !pathValidation.isBuildToolsValid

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
                        text = stringResource(Res.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(Res.string.settings_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                FilledTonalButton(
                    onClick = settingsFormDataCallback.onDetectSdkClick,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(Res.string.detect_sdk),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        if (shared.platform.isDesktop) {
            FormCard(
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(Res.string.android_tools),
                subtitle = stringResource(Res.string.android_tools_subtitle),
                leadingIcon = Icons.Rounded.Build,
                headerTrailing = { StatusBadge(isConfigured = sdkReady) }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    DirectoryPickerTextField(
                        modifier = Modifier.fillMaxWidth(),
                        initialText = settingsFormData.adbPath,
                        onDirectoryResult = {
                            onSettingsFormChange(settingsFormData.copy(adbPath = it.path))
                        },
                        label = stringResource(Res.string.adb_dir_path),
                        isError = adbBinaryMissing,
                        supportingText = if (adbBinaryMissing) {
                            stringResource(Res.string.adb_binary_missing)
                        } else {
                            null
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = if (adbBinaryMissing) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        pickerTitle = stringResource(Res.string.adb_directory)
                    )

                    DirectoryPickerTextField(
                        modifier = Modifier.fillMaxWidth(),
                        initialText = settingsFormData.buildToolsPath,
                        onDirectoryResult = {
                            onSettingsFormChange(settingsFormData.copy(buildToolsPath = it.path))
                        },
                        label = stringResource(Res.string.build_tools_dir_path),
                        isError = aapt2BinaryMissing,
                        supportingText = if (aapt2BinaryMissing) {
                            stringResource(Res.string.aapt2_binary_missing)
                        } else {
                            null
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Build,
                                contentDescription = null,
                                tint = if (aapt2BinaryMissing) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        pickerTitle = stringResource(Res.string.build_tools_directory)
                    )
                }
            }

            FormCard(
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(Res.string.output_section),
                subtitle = stringResource(Res.string.output_section_subtitle),
                leadingIcon = Icons.Rounded.FolderCopy,
                headerTrailing = { StatusBadge(isConfigured = outputReady) }
            ) {
                DirectoryPickerTextField(
                    modifier = Modifier.fillMaxWidth(),
                    initialText = settingsFormData.outputApksPath,
                    onDirectoryResult = {
                        onSettingsFormChange(settingsFormData.copy(outputApksPath = it.path))
                    },
                    label = stringResource(Res.string.output_dir_path),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    pickerTitle = stringResource(Res.string.output_directory)
                )
            }
        } else {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.android_no_settings_needed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                modifier = Modifier.height(44.dp),
                onClick = settingsFormDataCallback.onSaveButtonClick,
                enabled = isFormValid,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 24.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.save_settings),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun StatusBadge(isConfigured: Boolean) {
    val semantic = LocalSemanticColors.current
    val containerColor = if (isConfigured) semantic.successContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val contentColor = if (isConfigured) semantic.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            text = stringResource(if (isConfigured) Res.string.configured else Res.string.not_configured),
            style = MaterialTheme.typography.labelMedium,
            color = contentColor
        )
    }
}

@Composable
fun getSuccessMessage(successType: SuccessMsgType): String {
    return when (successType) {
        SuccessMsgType.SETTINGS_CHANGED -> stringResource(Res.string.settings_changed_success)
        else -> ""
    }
}

@Preview
@Composable
private fun SettingsContentPreview() {
    AabToApkTheme {
        SettingsContent(
            settingsFormData = SettingsFormData(),
            settingsFormDataCallback = SettingsFormDataCallback(onSaveButtonClick = {}),
            isFormValid = true,
            onSettingsFormChange = {}
        )
    }
}

@Preview
@Composable
private fun StatusBadgePreview() {
    AabToApkTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusBadge(isConfigured = true)
            StatusBadge(isConfigured = false)
        }
    }
}
