package io.github.feliperce.aabtoapk.feature.extractor.view

import aabtoapk.remoteapp.generated.resources.Res
import aabtoapk.remoteapp.generated.resources.aab
import aabtoapk.remoteapp.generated.resources.alias
import aabtoapk.remoteapp.generated.resources.apks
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
import aabtoapk.remoteapp.generated.resources.file_dropped_aab
import aabtoapk.remoteapp.generated.resources.file_dropped_keystore
import aabtoapk.remoteapp.generated.resources.file_size_summary
import aabtoapk.remoteapp.generated.resources.file_too_large_inline
import aabtoapk.remoteapp.generated.resources.generic_error
import aabtoapk.remoteapp.generated.resources.hide_details
import aabtoapk.remoteapp.generated.resources.hide_password
import aabtoapk.remoteapp.generated.resources.hint_complete_keystore
import aabtoapk.remoteapp.generated.resources.hint_file_too_large
import aabtoapk.remoteapp.generated.resources.hint_select_aab
import aabtoapk.remoteapp.generated.resources.key_password
import aabtoapk.remoteapp.generated.resources.keystore
import aabtoapk.remoteapp.generated.resources.keystore_password
import aabtoapk.remoteapp.generated.resources.keystore_path
import aabtoapk.remoteapp.generated.resources.link_copied
import aabtoapk.remoteapp.generated.resources.max_file_size
import aabtoapk.remoteapp.generated.resources.output_format
import aabtoapk.remoteapp.generated.resources.ready_custom_hint
import aabtoapk.remoteapp.generated.resources.ready_debug_hint
import aabtoapk.remoteapp.generated.resources.show_details
import aabtoapk.remoteapp.generated.resources.show_password
import aabtoapk.remoteapp.generated.resources.signing_label
import aabtoapk.remoteapp.generated.resources.universal_apk
import aabtoapk.remoteapp.generated.resources.unsupported_dropped_file
import aabtoapk.remoteapp.generated.resources.upload_and_extract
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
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
import io.github.feliperce.aabtoapk.data.remote.ServerConstants
import io.github.feliperce.aabtoapk.feature.extractor.model.AabFileDto
import io.github.feliperce.aabtoapk.feature.extractor.model.ExtractorOption
import io.github.feliperce.aabtoapk.feature.extractor.model.ExtractorResponseDto
import io.github.feliperce.aabtoapk.feature.extractor.model.KeystoreDto
import io.github.feliperce.aabtoapk.feature.extractor.state.ExtractionStage
import io.github.feliperce.aabtoapk.feature.extractor.state.ExtractorIntent
import io.github.feliperce.aabtoapk.feature.extractor.state.UploadProgress
import io.github.feliperce.aabtoapk.feature.extractor.state.WebExtractionHistoryItem
import io.github.feliperce.aabtoapk.feature.extractor.util.formatFileSize
import io.github.feliperce.aabtoapk.feature.extractor.viewmodel.ExtractorViewModel
import io.github.feliperce.aabtoapk.platform.ThemeMode
import io.github.feliperce.aabtoapk.platform.copyTextToClipboard
import io.github.feliperce.aabtoapk.platform.registerWebFileDropListener
import io.github.feliperce.aabtoapk.utils.format.convertMegaByteToBytesLong
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ui.components.ErrorDialog
import ui.components.PlatformVerticalScrollbar
import ui.components.RadioGroup
import ui.components.RadioItem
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
    var qrTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val apksLabel = stringResource(Res.string.apks)
    val universalApkLabel = stringResource(Res.string.universal_apk)
    val extractOptions = remember(apksLabel, universalApkLabel) {
        listOf(
            RadioItem(
                id = ExtractorOption.APKS.id,
                text = apksLabel,
                data = ExtractorOption.APKS,
                isSelected = true
            ),
            RadioItem(
                id = ExtractorOption.APK.id,
                text = universalApkLabel,
                data = ExtractorOption.APK
            )
        )
    }

    val selectedOption = extractOptions.firstOrNull {
        it.data == uiState.aabFileDto.extractorOption
    } ?: extractOptions[0]

    val linkCopiedMsg = stringResource(Res.string.link_copied)
    val aabDroppedTemplate = stringResource(Res.string.file_dropped_aab, "%s")
    val keystoreDroppedTemplate = stringResource(Res.string.file_dropped_keystore, "%s")
    val unsupportedDroppedMsg = stringResource(Res.string.unsupported_dropped_file)

    DisposableEffect(Unit) {
        val cleanup = registerWebFileDropListener(
            onDraggingChanged = { dragging -> isWindowDragging = dragging },
            onFileDropped = { fileName, bytes ->
                val lower = fileName.lowercase()
                when {
                    lower.endsWith(".aab") -> {
                        extractorViewModel.sendIntent(
                            ExtractorIntent.UpdateAabFileBytes(fileName, bytes)
                        )
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = aabDroppedTemplate.replace("%s", fileName),
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                    lower.endsWith(".keystore") || lower.endsWith(".jks") -> {
                        extractorViewModel.sendIntent(
                            ExtractorIntent.UpdateKeystoreDebug(isDebugKeystore = false)
                        )
                        extractorViewModel.sendIntent(
                            ExtractorIntent.UpdateKeystoreFileBytes(fileName, bytes)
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
        DefaultErrorType.MAX_FILE_SIZE -> stringResource(Res.string.max_file_size, ServerConstants.MAX_AAB_UPLOAD_MB)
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

    qrTarget?.let { (fileName, url) ->
        QrDownloadDialog(
            fileName = fileName,
            downloadUrl = url,
            onCopyLink = {
                copyTextToClipboard(url)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = linkCopiedMsg,
                        duration = SnackbarDuration.Short
                    )
                }
            },
            onDismiss = { qrTarget = null }
        )
    }

    val copyDownloadLink: (String) -> Unit = { url ->
        copyTextToClipboard(url)
        scope.launch {
            snackbarHostState.showSnackbar(
                message = linkCopiedMsg,
                duration = SnackbarDuration.Short
            )
        }
    }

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
                    uploadProgress = uiState.uploadProgress,
                    aabFileDto = uiState.aabFileDto,
                    keystoreDto = uiState.keystore,
                    extractOptions = extractOptions,
                    selectedOption = selectedOption,
                    extractorResponseDto = uiState.extractorResponseDto,
                    history = uiState.history,
                    onDebugKeystoreChecked = { checked ->
                        extractorViewModel.sendIntent(
                            ExtractorIntent.UpdateKeystoreDebug(isDebugKeystore = checked)
                        )
                    },
                    onItemSelected = { item ->
                        extractorViewModel.sendIntent(
                            ExtractorIntent.UpdateExtractorOption(item.data as ExtractorOption)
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
                    onUploadButtonClick = {
                        extractorViewModel.sendIntent(
                            ExtractorIntent.UploadAndExtract(
                                keystoreDto = uiState.keystore,
                                aabFileDto = uiState.aabFileDto
                            )
                        )
                    },
                    onCancelClick = {
                        extractorViewModel.sendIntent(ExtractorIntent.CancelExtraction)
                    },
                    onDownloadUrl = { url -> uriHandler.openUri(url) },
                    onCopyLink = copyDownloadLink,
                    onShowQr = { fileName, url -> qrTarget = fileName to url },
                    onDismissResult = {
                        extractorViewModel.sendIntent(ExtractorIntent.ResetExtractorResponse)
                    },
                    onRemoveHistoryItem = { id ->
                        extractorViewModel.sendIntent(ExtractorIntent.RemoveHistoryItem(id))
                    },
                    onClearHistory = {
                        extractorViewModel.sendIntent(ExtractorIntent.ClearHistory)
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
    uploadProgress: UploadProgress = UploadProgress(),
    aabFileDto: AabFileDto = AabFileDto(),
    keystoreDto: KeystoreDto = KeystoreDto(),
    extractOptions: List<RadioItem>,
    selectedOption: RadioItem,
    extractorResponseDto: ExtractorResponseDto? = null,
    history: List<WebExtractionHistoryItem> = emptyList(),
    onDebugKeystoreChecked: (Boolean) -> Unit,
    onItemSelected: (RadioItem) -> Unit,
    onAabFileResult: (PlatformFile) -> Unit,
    onClearAabFile: () -> Unit = {},
    onKeystoreFileResult: (PlatformFile) -> Unit,
    onClearKeystoreFile: () -> Unit = {},
    onPasswordFieldChange: (String) -> Unit,
    onAliasFieldChange: (String) -> Unit,
    onKeyPasswordFieldChange: (String) -> Unit,
    onUploadButtonClick: () -> Unit,
    onCancelClick: () -> Unit = {},
    onDownloadUrl: (String) -> Unit = {},
    onCopyLink: (String) -> Unit = {},
    onShowQr: (fileName: String, url: String) -> Unit = { _, _ -> },
    onDismissResult: () -> Unit = {},
    onRemoveHistoryItem: (String) -> Unit = {},
    onClearHistory: () -> Unit = {},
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
                    visible = extractorResponseDto != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    extractorResponseDto?.let { response ->
                        WebResultCard(
                            modifier = Modifier.widthIn(max = 760.dp),
                            response = response,
                            onDownloadClick = { onDownloadUrl(response.downloadUrl) },
                            onCopyLinkClick = { onCopyLink(response.downloadUrl) },
                            onShowQrClick = { onShowQr(response.fileName, response.downloadUrl) },
                            onDismissClick = onDismissResult
                        )
                    }
                }

                WebWorkbenchCard(
                    modifier = Modifier.widthIn(max = 760.dp),
                    isLoading = isLoading,
                    stage = stage,
                    uploadProgress = uploadProgress,
                    aabFileDto = aabFileDto,
                    keystoreDto = keystoreDto,
                    extractOptions = extractOptions,
                    selectedOption = selectedOption,
                    onDebugKeystoreChecked = onDebugKeystoreChecked,
                    onItemSelected = onItemSelected,
                    onAabFileResult = onAabFileResult,
                    onClearAabFile = onClearAabFile,
                    onKeystoreFileResult = onKeystoreFileResult,
                    onClearKeystoreFile = onClearKeystoreFile,
                    onPasswordFieldChange = onPasswordFieldChange,
                    onAliasFieldChange = onAliasFieldChange,
                    onKeyPasswordFieldChange = onKeyPasswordFieldChange,
                    onUploadButtonClick = onUploadButtonClick,
                    onCancelClick = onCancelClick
                )

                AnimatedVisibility(
                    visible = history.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    WebHistoryCard(
                        modifier = Modifier.widthIn(max = 760.dp),
                        items = history,
                        onDownloadItem = { item -> onDownloadUrl(item.downloadUrl) },
                        onCopyItemLink = { item -> onCopyLink(item.downloadUrl) },
                        onShowItemQr = { item -> onShowQr(item.fileName, item.downloadUrl) },
                        onRemoveItem = onRemoveHistoryItem,
                        onClearHistory = onClearHistory
                    )
                }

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
    uploadProgress: UploadProgress = UploadProgress(),
    aabFileDto: AabFileDto,
    keystoreDto: KeystoreDto,
    extractOptions: List<RadioItem>,
    selectedOption: RadioItem,
    onDebugKeystoreChecked: (Boolean) -> Unit,
    onItemSelected: (RadioItem) -> Unit,
    onAabFileResult: (PlatformFile) -> Unit,
    onClearAabFile: () -> Unit,
    onKeystoreFileResult: (PlatformFile) -> Unit,
    onClearKeystoreFile: () -> Unit,
    onPasswordFieldChange: (String) -> Unit,
    onAliasFieldChange: (String) -> Unit,
    onKeyPasswordFieldChange: (String) -> Unit,
    onUploadButtonClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val maxBytes = ServerConstants.MAX_AAB_UPLOAD_MB.convertMegaByteToBytesLong()
    val hasAab = aabFileDto.fileName.isNotBlank() && aabFileDto.aabByteArray.isNotEmpty()
    val isTooLarge = aabFileDto.fileSize > maxBytes
    val isKeystoreIncomplete = !keystoreDto.isDebugKeystore && (
        keystoreDto.keystoreFileName.isBlank() ||
            keystoreDto.keystoreByteArray.isEmpty() ||
            keystoreDto.alias.isBlank() ||
            keystoreDto.password.isBlank() ||
            keystoreDto.keyPassword.isBlank()
        )

    val validationHint = when {
        !hasAab -> stringResource(Res.string.hint_select_aab)
        isTooLarge -> stringResource(Res.string.hint_file_too_large, ServerConstants.MAX_AAB_UPLOAD_MB)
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

    val dropBorderColor = when {
        isTooLarge -> MaterialTheme.colorScheme.error
        hasAab -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outline
    }
    val dropContainerColor = when {
        isTooLarge -> semantic.errorContainer.copy(alpha = 0.5f)
        hasAab -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.surfaceContainer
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
                            color = when {
                                isTooLarge -> semantic.errorContainer
                                hasAab -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when {
                                        isTooLarge -> Icons.Rounded.ErrorOutline
                                        hasAab -> Icons.Rounded.CheckCircle
                                        else -> Icons.Rounded.UploadFile
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        isTooLarge -> MaterialTheme.colorScheme.error
                                        hasAab -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Text(
                            text = if (hasAab) {
                                aabFileDto.fileName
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
                                color = if (isTooLarge) {
                                    semantic.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ) {
                                Text(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    text = stringResource(
                                        Res.string.file_size_summary,
                                        formatFileSize(aabFileDto.fileSize),
                                        ServerConstants.MAX_AAB_UPLOAD_MB
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isTooLarge) {
                                        semantic.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                )
                            }
                            if (isTooLarge) {
                                Text(
                                    text = stringResource(
                                        Res.string.file_too_large_inline,
                                        ServerConstants.MAX_AAB_UPLOAD_MB
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(Res.string.drop_aab_subtitle, ServerConstants.MAX_AAB_UPLOAD_MB),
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
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.output_format),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            RadioGroup(
                                radioOptions = extractOptions,
                                isEnabled = !isLoading,
                                onItemSelected = onItemSelected,
                                selectedOption = selectedOption
                            )
                        }

                        Column(
                            modifier = Modifier.weight(0.9f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.signing_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            DebugKeystoreCompactToggle(
                                checked = keystoreDto.isDebugKeystore,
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
                            RadioGroup(
                                radioOptions = extractOptions,
                                isEnabled = !isLoading,
                                onItemSelected = onItemSelected,
                                selectedOption = selectedOption
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(Res.string.signing_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            DebugKeystoreCompactToggle(
                                checked = keystoreDto.isDebugKeystore,
                                enabled = !isLoading,
                                onCheckedChange = onDebugKeystoreChecked
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !keystoreDto.isDebugKeystore,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    OutlinedTextField(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isLoading) { keystorePicker.launch() },
                        value = keystoreDto.keystoreFileName,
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
                                if (keystoreDto.keystoreFileName.isNotEmpty()) {
                                    IconButton(
                                        onClick = onClearKeystoreFile,
                                        enabled = !isLoading
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(Res.string.clear_file),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { keystorePicker.launch() },
                                    enabled = !isLoading
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FolderOpen,
                                        contentDescription = stringResource(Res.string.keystore_path)
                                    )
                                }
                            }
                        }
                    )

                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = keystoreDto.alias,
                        enabled = !isLoading,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        onValueChange = onAliasFieldChange,
                        label = { Text(stringResource(Res.string.alias)) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            modifier = Modifier.weight(1f),
                            value = keystoreDto.password,
                            enabled = !isLoading,
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            onValueChange = onPasswordFieldChange,
                            label = {
                                Text(
                                    text = stringResource(Res.string.keystore_password),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            visualTransformation = if (passwordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { passwordVisible = !passwordVisible },
                                    enabled = !isLoading
                                ) {
                                    Icon(
                                        imageVector = if (passwordVisible) {
                                            Icons.Filled.Visibility
                                        } else {
                                            Icons.Filled.VisibilityOff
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
                            value = keystoreDto.keyPassword,
                            enabled = !isLoading,
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            onValueChange = onKeyPasswordFieldChange,
                            label = {
                                Text(
                                    text = stringResource(Res.string.key_password),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            visualTransformation = if (keyPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { keyPasswordVisible = !keyPasswordVisible },
                                    enabled = !isLoading
                                ) {
                                    Icon(
                                        imageVector = if (keyPasswordVisible) {
                                            Icons.Filled.Visibility
                                        } else {
                                            Icons.Filled.VisibilityOff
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
                    uploadProgress = uploadProgress,
                    onCancelClick = onCancelClick
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val statusText = validationHint ?: if (keystoreDto.isDebugKeystore) {
                        stringResource(Res.string.ready_debug_hint)
                    } else {
                        stringResource(Res.string.ready_custom_hint)
                    }
                    val statusTint = when {
                        isTooLarge -> MaterialTheme.colorScheme.error
                        validationHint == null -> semantic.successAccent
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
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
                            color = if (isTooLarge) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        modifier = Modifier.height(46.dp),
                        onClick = onUploadButtonClick,
                        enabled = canSubmit,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(Res.string.upload_and_extract),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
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
                    imageVector = Icons.Rounded.CloudUpload,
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

private val fakeExtractOptions = listOf(
    RadioItem(
        id = ExtractorOption.APKS.id,
        text = "APKS",
        data = ExtractorOption.APKS,
        isSelected = true
    ),
    RadioItem(
        id = ExtractorOption.APK.id,
        text = "Universal APK",
        data = ExtractorOption.APK
    )
)

@Preview
@Composable
private fun ExtractorContentPreview() {
    AabToApkTheme {
        ExtractorContent(
            isLoading = false,
            extractOptions = fakeExtractOptions,
            selectedOption = fakeExtractOptions[0],
            onDebugKeystoreChecked = {},
            onItemSelected = {},
            onAabFileResult = {},
            onKeystoreFileResult = {},
            onPasswordFieldChange = {},
            onAliasFieldChange = {},
            onKeyPasswordFieldChange = {},
            onUploadButtonClick = {}
        )
    }
}

@Preview
@Composable
private fun WebWorkbenchCardDebugPreview() {
    AabToApkTheme {
        WebWorkbenchCard(
            isLoading = false,
            aabFileDto = AabFileDto(
                aabByteArray = byteArrayOf(1),
                fileName = "app-release.aab",
                fileSize = 24_500_000L
            ),
            keystoreDto = KeystoreDto(isDebugKeystore = true),
            extractOptions = fakeExtractOptions,
            selectedOption = fakeExtractOptions[0],
            onDebugKeystoreChecked = {},
            onItemSelected = {},
            onAabFileResult = {},
            onClearAabFile = {},
            onKeystoreFileResult = {},
            onClearKeystoreFile = {},
            onPasswordFieldChange = {},
            onAliasFieldChange = {},
            onKeyPasswordFieldChange = {},
            onUploadButtonClick = {},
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
            aabFileDto = AabFileDto(),
            keystoreDto = KeystoreDto(isDebugKeystore = false),
            extractOptions = fakeExtractOptions,
            selectedOption = fakeExtractOptions[0],
            onDebugKeystoreChecked = {},
            onItemSelected = {},
            onAabFileResult = {},
            onClearAabFile = {},
            onKeystoreFileResult = {},
            onClearKeystoreFile = {},
            onPasswordFieldChange = {},
            onAliasFieldChange = {},
            onKeyPasswordFieldChange = {},
            onUploadButtonClick = {},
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
