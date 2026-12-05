package io.github.feliperce.aabtoapk.feature.extractor.view

import aabtoapk.remoteapp.generated.resources.Res
import aabtoapk.remoteapp.generated.resources.aab
import aabtoapk.remoteapp.generated.resources.alias
import aabtoapk.remoteapp.generated.resources.clear_file
import aabtoapk.remoteapp.generated.resources.drop_aab_subtitle
import aabtoapk.remoteapp.generated.resources.drop_aab_title
import aabtoapk.remoteapp.generated.resources.drop_overlay_subtitle
import aabtoapk.remoteapp.generated.resources.drop_overlay_title
import aabtoapk.remoteapp.generated.resources.enter_aab_file
import aabtoapk.remoteapp.generated.resources.enter_keystore_file
import aabtoapk.remoteapp.generated.resources.enter_keystore_key_alias
import aabtoapk.remoteapp.generated.resources.enter_keystore_key_password
import aabtoapk.remoteapp.generated.resources.enter_keystore_password
import aabtoapk.remoteapp.generated.resources.error_title
import aabtoapk.remoteapp.generated.resources.extract_apk
import aabtoapk.remoteapp.generated.resources.file_dropped_aab
import aabtoapk.remoteapp.generated.resources.file_dropped_keystore
import aabtoapk.remoteapp.generated.resources.generic_error
import aabtoapk.remoteapp.generated.resources.hide_details
import aabtoapk.remoteapp.generated.resources.hide_password
import aabtoapk.remoteapp.generated.resources.hint_complete_keystore
import aabtoapk.remoteapp.generated.resources.hint_select_aab
import aabtoapk.remoteapp.generated.resources.key_password
import aabtoapk.remoteapp.generated.resources.keystore
import aabtoapk.remoteapp.generated.resources.keystore_password
import aabtoapk.remoteapp.generated.resources.keystore_path
import aabtoapk.remoteapp.generated.resources.output_format
import aabtoapk.remoteapp.generated.resources.output_format_info
import aabtoapk.remoteapp.generated.resources.ready_custom_hint
import aabtoapk.remoteapp.generated.resources.ready_debug_hint
import aabtoapk.remoteapp.generated.resources.show_details
import aabtoapk.remoteapp.generated.resources.show_password
import aabtoapk.remoteapp.generated.resources.signing_label
import aabtoapk.remoteapp.generated.resources.unsupported_dropped_file
import aabtoapk.remoteapp.generated.resources.use_debug_keystore
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.feliperce.aabtoapk.feature.extractor.state.ExtractionResult
import io.github.feliperce.aabtoapk.feature.extractor.state.ExtractionStage
import io.github.feliperce.aabtoapk.feature.extractor.state.ExtractorIntent
import io.github.feliperce.aabtoapk.feature.extractor.state.KeystoreConfig
import io.github.feliperce.aabtoapk.feature.extractor.state.SelectedAabFile
import io.github.feliperce.aabtoapk.feature.extractor.util.formatFileSize
import io.github.feliperce.aabtoapk.feature.extractor.viewmodel.ExtractorViewModel
import io.github.feliperce.aabtoapk.platform.ThemeMode
import io.github.feliperce.aabtoapk.platform.registerWebFileDropListener
import io.github.feliperce.aabtoapk.platform.triggerBlobDownload
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ui.components.ErrorDialog
import ui.components.PlatformVerticalScrollbar
import ui.components.aabInputType
import ui.components.createDialogSettings
import ui.components.keystoreInputType
import ui.handler.DefaultErrorType
import ui.theme.AabToApkTheme
import ui.theme.LocalSemanticColors

@Composable
fun ExtractorScreen(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {}
) {
    val extractorViewModel: ExtractorViewModel = koinViewModel()
    val uiState by extractorViewModel.extractorState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    val showErrorDialog = remember { mutableStateOf(false) }
    var isWindowDragging by remember { mutableStateOf(false) }

    val aabDroppedTemplate = stringResource(Res.string.file_dropped_aab, "%s")
    val keystoreDroppedTemplate = stringResource(Res.string.file_dropped_keystore, "%s")
    val unsupportedDroppedMsg = stringResource(Res.string.unsupported_dropped_file)

    DisposableEffect(Unit) {
        val cleanup = registerWebFileDropListener(
            onDraggingChanged = { dragging -> isWindowDragging = dragging },
            onFileDropped = { fileName, fileSize, handle ->
                val lower = fileName.lowercase()
                when {
                    lower.endsWith(".aab") -> {
                        extractorViewModel.sendIntent(
                            ExtractorIntent.UpdateAabFileHandle(fileName, fileSize, handle)
                        )
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = aabDroppedTemplate.replace("%s", fileName),
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                    lower.endsWith(".keystore") ||
                        lower.endsWith(".jks") ||
                        lower.endsWith(".p12") ||
                        lower.endsWith(".pfx") -> {
                        extractorViewModel.sendIntent(
                            ExtractorIntent.UpdateKeystoreDebug(isDebugKeystore = false)
                        )
                        extractorViewModel.sendIntent(
                            ExtractorIntent.UpdateKeystoreFileHandle(fileName, handle)
                        )
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = keystoreDroppedTemplate.replace("%s", fileName),
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                    else -> {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = unsupportedDroppedMsg,
                                duration = SnackbarDuration.Long
                            )
                        }
                    }
                }
            }
        )
        onDispose { cleanup() }
    }

    LaunchedEffect(uiState.errorMsg?.id) {
        uiState.errorMsg?.let { error ->
            if (error.type != DefaultErrorType.NONE) {
                showErrorDialog.value = true
            }
        }
    }

    val errorMessage = when (uiState.errorMsg?.type) {
        DefaultErrorType.GENERIC -> stringResource(Res.string.generic_error)
        DefaultErrorType.KEYSTORE_PASSWORD -> stringResource(Res.string.enter_keystore_password)
        DefaultErrorType.KEYSTORE_KEY_ALIAS -> stringResource(Res.string.enter_keystore_key_alias)
        DefaultErrorType.KEYSTORE_KEY_PASSWORD -> stringResource(Res.string.enter_keystore_key_password)
        DefaultErrorType.KEYSTORE_FILE -> stringResource(Res.string.enter_keystore_file)
        DefaultErrorType.AAB_FILE -> stringResource(Res.string.enter_aab_file)
        else -> ""
    }

    ErrorDialog(
        showDialog = showErrorDialog,
        title = stringResource(Res.string.error_title),
        msg = errorMessage,
        detail = uiState.errorMsg?.detail,
        showDetailsLabel = stringResource(Res.string.show_details),
        hideDetailsLabel = stringResource(Res.string.hide_details)
    )

    val openDesktopReleases: () -> Unit = {
        uriHandler.openUri(desktopReleasesUrl())
    }

    val scrollState = rememberScrollState()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.surface,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                WebTopBar(
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    onDesktopAppClick = openDesktopReleases
                )
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                ExtractorContent(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState),
                    isLoading = uiState.loading,
                    stage = uiState.stage,
                    progress = uiState.progress,
                    result = uiState.result,
                    aabFile = uiState.aabFile,
                    hasAabHandle = uiState.aabFileHandle != null,
                    keystore = uiState.keystore,
                    hasKeystoreHandle = uiState.keystoreFileHandle != null,
                    onDebugKeystoreChecked = { checked ->
                        extractorViewModel.sendIntent(
                            ExtractorIntent.UpdateKeystoreDebug(isDebugKeystore = checked)
                        )
                    },
                    onAabFileResult = { file ->
                        extractorViewModel.sendIntent(ExtractorIntent.UpdateAabFile(file))
                    },
                    onClearAabFile = {
                        extractorViewModel.sendIntent(ExtractorIntent.ClearAabFile)
                    },
                    onKeystoreFileResult = { file ->
                        extractorViewModel.sendIntent(ExtractorIntent.UpdateKeystoreFile(file))
                    },
                    onClearKeystoreFile = {
                        extractorViewModel.sendIntent(ExtractorIntent.ClearKeystoreFile)
                    },
                    onPasswordFieldChange = { value ->
                        extractorViewModel.sendIntent(ExtractorIntent.UpdateKeystorePassword(value))
                    },
                    onAliasFieldChange = { value ->
                        extractorViewModel.sendIntent(ExtractorIntent.UpdateKeystoreAlias(value))
                    },
                    onKeyPasswordFieldChange = { value ->
                        extractorViewModel.sendIntent(ExtractorIntent.UpdateKeystoreKeyPassword(value))
                    },
                    onExtractClick = {
                        extractorViewModel.sendIntent(ExtractorIntent.ExtractApk)
                    },
                    onCancelClick = {
                        extractorViewModel.sendIntent(ExtractorIntent.CancelExtraction)
                    },
                    onDownloadResult = { result ->
                        triggerBlobDownload(result.blobUrl, result.fileName)
                    },
                    onDismissResult = {
                        extractorViewModel.sendIntent(ExtractorIntent.DismissResult)
                    },
                    onDesktopAppClick = openDesktopReleases
                )

                PlatformVerticalScrollbar(
                    scrollState = scrollState,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = isWindowDragging && !uiState.loading,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            WebDropOverlay()
        }
    }
}

@Composable
fun ExtractorContent(
    modifier: Modifier = Modifier,
    isLoading: Boolean,
    stage: ExtractionStage = ExtractionStage.IDLE,
    progress: Float = 0f,
    result: ExtractionResult? = null,
    aabFile: SelectedAabFile = SelectedAabFile(),
    hasAabHandle: Boolean = false,
    keystore: KeystoreConfig = KeystoreConfig(),
    hasKeystoreHandle: Boolean = false,
    onDebugKeystoreChecked: (Boolean) -> Unit,
    onAabFileResult: (PlatformFile) -> Unit,
    onClearAabFile: () -> Unit = {},
    onKeystoreFileResult: (PlatformFile) -> Unit,
    onClearKeystoreFile: () -> Unit = {},
    onPasswordFieldChange: (String) -> Unit,
    onAliasFieldChange: (String) -> Unit,
    onKeyPasswordFieldChange: (String) -> Unit,
    onExtractClick: () -> Unit,
    onCancelClick: () -> Unit = {},
    onDownloadResult: (ExtractionResult) -> Unit = {},
    onDismissResult: () -> Unit = {},
    onDesktopAppClick: () -> Unit = {}
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val glowColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.11f else 0.08f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(680.dp)
            ) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        center = Offset(size.width / 2f, size.height * 0.25f),
                        radius = minOf(size.width * 0.48f, size.height * 0.65f)
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                WebHeroSection(
                    modifier = Modifier.widthIn(max = 760.dp)
                )

                AnimatedVisibility(
                    visible = result != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    result?.let { readyResult ->
                        WebResultCard(
                            modifier = Modifier.widthIn(max = 760.dp),
                            result = readyResult,
                            onDownloadClick = { onDownloadResult(readyResult) },
                            onDismissClick = onDismissResult
                        )
                    }
                }

                WebWorkbenchCard(
                    modifier = Modifier.widthIn(max = 760.dp),
                    isLoading = isLoading,
                    stage = stage,
                    progress = progress,
                    aabFile = aabFile,
                    hasAabHandle = hasAabHandle,
                    keystore = keystore,
                    hasKeystoreHandle = hasKeystoreHandle,
                    onDebugKeystoreChecked = onDebugKeystoreChecked,
                    onAabFileResult = onAabFileResult,
                    onClearAabFile = onClearAabFile,
                    onKeystoreFileResult = onKeystoreFileResult,
                    onClearKeystoreFile = onClearKeystoreFile,
                    onPasswordFieldChange = onPasswordFieldChange,
                    onAliasFieldChange = onAliasFieldChange,
                    onKeyPasswordFieldChange = onKeyPasswordFieldChange,
                    onExtractClick = onExtractClick,
                    onCancelClick = onCancelClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                WebHowItWorksSection(
                    modifier = Modifier.widthIn(max = 980.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                WebDesktopPromoCard(
                    modifier = Modifier.widthIn(max = 980.dp),
                    onDownloadDesktopClick = onDesktopAppClick
                )

                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        WebFooter(onDesktopAppClick = onDesktopAppClick)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WebWorkbenchCard(
    modifier: Modifier = Modifier,
    isLoading: Boolean,
    stage: ExtractionStage = ExtractionStage.IDLE,
    progress: Float = 0f,
    aabFile: SelectedAabFile,
    hasAabHandle: Boolean = false,
    keystore: KeystoreConfig,
    hasKeystoreHandle: Boolean = false,
    onDebugKeystoreChecked: (Boolean) -> Unit,
    onAabFileResult: (PlatformFile) -> Unit,
    onClearAabFile: () -> Unit,
    onKeystoreFileResult: (PlatformFile) -> Unit,
    onClearKeystoreFile: () -> Unit,
    onPasswordFieldChange: (String) -> Unit,
    onAliasFieldChange: (String) -> Unit,
    onKeyPasswordFieldChange: (String) -> Unit,
    onExtractClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val hasAab = aabFile.fileName.isNotBlank() && hasAabHandle
    val isKeystoreIncomplete = !keystore.isDebugKeystore && (
        keystore.fileName.isBlank() ||
            !hasKeystoreHandle ||
            keystore.alias.isBlank() ||
            keystore.password.isBlank() ||
            keystore.keyPassword.isBlank()
        )

    val validationHint = when {
        !hasAab -> stringResource(Res.string.hint_select_aab)
        isKeystoreIncomplete -> stringResource(Res.string.hint_complete_keystore)
        else -> null
    }
    val canSubmit = validationHint == null && !isLoading

    val aabTitle = stringResource(Res.string.aab)
    val aabDialogSettings = remember(aabTitle) { createDialogSettings(aabTitle) }
    val aabPicker = rememberFilePickerLauncher(
        type = aabInputType,
        dialogSettings = aabDialogSettings
    ) { file ->
        file?.let(onAabFileResult)
    }

    val keystoreTitle = stringResource(Res.string.keystore)
    val keystoreDialogSettings = remember(keystoreTitle) { createDialogSettings(keystoreTitle) }
    val keystorePicker = rememberFilePickerLauncher(
        type = keystoreInputType,
        dialogSettings = keystoreDialogSettings
    ) { file ->
        file?.let(onKeystoreFileResult)
    }

    var passwordVisible by remember { mutableStateOf(false) }
    var keyPasswordVisible by remember { mutableStateOf(false) }

    val dropBorderColor = if (hasAab) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outline
    }
    val dropContainerColor = if (hasAab) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = !isLoading) { aabPicker.launch() },
                shape = RoundedCornerShape(16.dp),
                color = dropContainerColor,
                border = BorderStroke(1.dp, dropBorderColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 36.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(52.dp),
                            shape = CircleShape,
                            color = if (hasAab) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (hasAab) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Rounded.UploadFile
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Text(
                            text = if (hasAab) {
                                aabFile.fileName
                            } else {
                                stringResource(Res.string.drop_aab_title)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (hasAab) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    text = formatFileSize(aabFile.fileSize),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(Res.string.drop_aab_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (hasAab) {
                        IconButton(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(34.dp),
                            enabled = !isLoading,
                            onClick = onClearAabFile
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(Res.string.clear_file),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val sideBySide = maxWidth >= 560.dp
                if (sideBySide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(
                            modifier = Modifier.weight(1.05f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.output_format),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutputFormatBadge()
                        }

                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.signing_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            DebugKeystoreCompactToggle(
                                checked = keystore.isDebugKeystore,
                                enabled = !isLoading,
                                onCheckedChange = onDebugKeystoreChecked
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(Res.string.output_format),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutputFormatBadge()
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(Res.string.signing_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            DebugKeystoreCompactToggle(
                                checked = keystore.isDebugKeystore,
                                enabled = !isLoading,
                                onCheckedChange = onDebugKeystoreChecked
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !keystore.isDebugKeystore,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    OutlinedTextField(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isLoading) { keystorePicker.launch() },
                        value = keystore.fileName,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        label = {
                            Text(
                                text = stringResource(Res.string.keystore_path),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (keystore.fileName.isNotBlank()) {
                                    IconButton(
                                        enabled = !isLoading,
                                        onClick = onClearKeystoreFile
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(Res.string.clear_file),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    enabled = !isLoading,
                                    onClick = { keystorePicker.launch() }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FolderOpen,
                                        contentDescription = stringResource(Res.string.keystore)
                                    )
                                }
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            modifier = Modifier.weight(1f),
                            value = keystore.alias,
                            onValueChange = onAliasFieldChange,
                            singleLine = true,
                            enabled = !isLoading,
                            shape = RoundedCornerShape(12.dp),
                            label = {
                                Text(
                                    text = stringResource(Res.string.alias),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )

                        OutlinedTextField(
                            modifier = Modifier.weight(1f),
                            value = keystore.password,
                            onValueChange = onPasswordFieldChange,
                            singleLine = true,
                            enabled = !isLoading,
                            shape = RoundedCornerShape(12.dp),
                            label = {
                                Text(
                                    text = stringResource(Res.string.keystore_password),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            visualTransformation = if (passwordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) {
                                            Icons.Filled.VisibilityOff
                                        } else {
                                            Icons.Filled.Visibility
                                        },
                                        contentDescription = if (passwordVisible) {
                                            stringResource(Res.string.hide_password)
                                        } else {
                                            stringResource(Res.string.show_password)
                                        }
                                    )
                                }
                            }
                        )

                        OutlinedTextField(
                            modifier = Modifier.weight(1f),
                            value = keystore.keyPassword,
                            onValueChange = onKeyPasswordFieldChange,
                            singleLine = true,
                            enabled = !isLoading,
                            shape = RoundedCornerShape(12.dp),
                            label = {
                                Text(
                                    text = stringResource(Res.string.key_password),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            visualTransformation = if (keyPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(onClick = { keyPasswordVisible = !keyPasswordVisible }) {
                                    Icon(
                                        imageVector = if (keyPasswordVisible) {
                                            Icons.Filled.VisibilityOff
                                        } else {
                                            Icons.Filled.Visibility
                                        },
                                        contentDescription = if (keyPasswordVisible) {
                                            stringResource(Res.string.hide_password)
                                        } else {
                                            stringResource(Res.string.show_password)
                                        }
                                    )
                                }
                            }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (isLoading) {
                WebProgressCard(
                    stage = stage,
                    progress = progress,
                    onCancelClick = onCancelClick
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val statusText = validationHint ?: if (keystore.isDebugKeystore) {
                        stringResource(Res.string.ready_debug_hint)
                    } else {
                        stringResource(Res.string.ready_custom_hint)
                    }
                    val statusTint = if (validationHint == null) {
                        semantic.successAccent
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (validationHint == null) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.Info
                            },
                            contentDescription = null,
                            tint = statusTint,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        modifier = Modifier.height(46.dp),
                        onClick = onExtractClick,
                        enabled = canSubmit,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(Res.string.extract_apk),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OutputFormatBadge() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = stringResource(Res.string.output_format_info),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DebugKeystoreCompactToggle(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Key,
                contentDescription = null,
                tint = if (checked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(17.dp)
            )
            Text(
                modifier = Modifier.weight(1f),
                text = stringResource(Res.string.use_debug_keystore),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled
            )
        }
    }
}

@Composable
fun WebDropOverlay(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 40.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.UploadFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = stringResource(Res.string.drop_overlay_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(Res.string.drop_overlay_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Preview
@Composable
private fun ExtractorContentPreview() {
    AabToApkTheme {
        ExtractorContent(
            isLoading = false,
            onDebugKeystoreChecked = {},
            onAabFileResult = {},
            onKeystoreFileResult = {},
            onPasswordFieldChange = {},
            onAliasFieldChange = {},
            onKeyPasswordFieldChange = {},
            onExtractClick = {}
        )
    }
}

@Preview
@Composable
private fun WebWorkbenchCardDebugPreview() {
    AabToApkTheme {
        WebWorkbenchCard(
            isLoading = false,
            aabFile = SelectedAabFile(
                fileName = "app-release.aab",
                fileSize = 24_500_000L
            ),
            hasAabHandle = true,
            keystore = KeystoreConfig(isDebugKeystore = true),
            onDebugKeystoreChecked = {},
            onAabFileResult = {},
            onClearAabFile = {},
            onKeystoreFileResult = {},
            onClearKeystoreFile = {},
            onPasswordFieldChange = {},
            onAliasFieldChange = {},
            onKeyPasswordFieldChange = {},
            onExtractClick = {},
            onCancelClick = {}
        )
    }
}

@Preview
@Composable
private fun WebWorkbenchCardCustomKeystorePreview() {
    AabToApkTheme {
        WebWorkbenchCard(
            isLoading = false,
            aabFile = SelectedAabFile(),
            keystore = KeystoreConfig(isDebugKeystore = false),
            onDebugKeystoreChecked = {},
            onAabFileResult = {},
            onClearAabFile = {},
            onKeystoreFileResult = {},
            onClearKeystoreFile = {},
            onPasswordFieldChange = {},
            onAliasFieldChange = {},
            onKeyPasswordFieldChange = {},
            onExtractClick = {},
            onCancelClick = {}
        )
    }
}

@Preview
@Composable
private fun WebDropOverlayPreview() {
    AabToApkTheme {
        WebDropOverlay()
    }
}
