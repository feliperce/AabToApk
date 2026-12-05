package feature.extractor.view

import aabtoapk.composeapp.generated.resources.Res
import aabtoapk.composeapp.generated.resources.apks
import aabtoapk.composeapp.generated.resources.clear_history
import aabtoapk.composeapp.generated.resources.debug_badge
import aabtoapk.composeapp.generated.resources.extracting
import aabtoapk.composeapp.generated.resources.file_missing
import aabtoapk.composeapp.generated.resources.hide_details
import aabtoapk.composeapp.generated.resources.history_empty_subtitle
import aabtoapk.composeapp.generated.resources.history_empty_title
import aabtoapk.composeapp.generated.resources.history_title
import aabtoapk.composeapp.generated.resources.install
import aabtoapk.composeapp.generated.resources.open_folder
import aabtoapk.composeapp.generated.resources.recent_extractions_subtitle
import aabtoapk.composeapp.generated.resources.remove_from_history
import aabtoapk.composeapp.generated.resources.show_details
import aabtoapk.composeapp.generated.resources.universal_apk
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import feature.extractor.model.ExtractionHistoryItem
import feature.extractor.state.ExtractorIntent
import feature.extractor.viewmodel.ExtractorViewModel
import io.github.feliperce.aabtoapk.utils.extractor.AdbDevice
import io.github.feliperce.aabtoapk.utils.extractor.AdbDeviceState
import io.github.feliperce.aabtoapk.utils.extractor.ExtractorOption
import io.github.feliperce.aabtoapk.utils.extractor.SuccessMsgType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import shared.platform.fileExists
import shared.platform.formatHistoryTimestamp
import shared.platform.openDirectoryInFileManager
import ui.components.ErrorDialog
import ui.components.PlatformVerticalScrollbar
import ui.theme.AabToApkTheme
import ui.theme.LocalSemanticColors

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HistoryScreen(
    snackbarHostState: SnackbarHostState,
    extractorViewModel: ExtractorViewModel = koinViewModel()
) {
    val extractorUiState by extractorViewModel.extractorState.collectAsState()
    var lastHandledSuccessId by remember { mutableStateOf(extractorUiState.successMsg.id) }

    LaunchedEffect(Unit) {
        extractorViewModel.sendIntent(ExtractorIntent.GetSettingsData)
        extractorViewModel.sendIntent(ExtractorIntent.GetExtractionHistory)
    }

    val successMsg = getSuccessMessage(
        successType = extractorUiState.successMsg.type,
        extractedPath = extractorUiState.extractedApksPath,
        isApks = extractorUiState.lastInstalledIsApks
    )

    LaunchedEffect(extractorUiState.successMsg.id) {
        if (extractorUiState.successMsg.id != lastHandledSuccessId) {
            lastHandledSuccessId = extractorUiState.successMsg.id
            if (extractorUiState.successMsg.type == SuccessMsgType.INSTALL_APKS && successMsg.isNotEmpty()) {
                snackbarHostState.showSnackbar(
                    message = successMsg,
                    duration = SnackbarDuration.Long
                )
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

    val needsSettingsConfig = shared.platform.isDesktop && extractorUiState.settingsValidation?.isAllValid == false

    Box(modifier = Modifier.fillMaxSize()) {
        HistoryContent(
            modifier = Modifier
                .widthIn(max = 1080.dp)
                .fillMaxSize()
                .padding(
                    horizontal = if (shared.platform.isDesktop) 32.dp else 16.dp,
                    vertical = if (shared.platform.isDesktop) 24.dp else 16.dp
                ),
            items = extractorUiState.extractionHistory,
            adbDevices = extractorUiState.adbDevices,
            selectedDeviceId = extractorUiState.selectedDeviceId,
            isRefreshingDevices = extractorUiState.isRefreshingDevices,
            needsSettingsConfig = needsSettingsConfig,
            isLoading = extractorUiState.loading,
            onSelectAdbDevice = { deviceId ->
                extractorViewModel.sendIntent(ExtractorIntent.SelectAdbDevice(deviceId))
            },
            onRefreshAdbDevices = {
                extractorViewModel.sendIntent(ExtractorIntent.RefreshAdbDevices)
            },
            onInstallItem = { item ->
                extractorViewModel.sendIntent(ExtractorIntent.InstallHistoryItem(item))
            },
            onOpenFolder = { item ->
                openDirectoryInFileManager(item.outputPath)
            },
            onDeleteItem = { id ->
                extractorViewModel.sendIntent(ExtractorIntent.DeleteExtractionHistoryItem(id))
            },
            onClearHistory = {
                extractorViewModel.sendIntent(ExtractorIntent.ClearExtractionHistory)
            }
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
fun HistoryContent(
    modifier: Modifier = Modifier,
    items: List<ExtractionHistoryItem>,
    adbDevices: List<AdbDevice> = emptyList(),
    selectedDeviceId: String? = null,
    isRefreshingDevices: Boolean = false,
    needsSettingsConfig: Boolean = false,
    isLoading: Boolean = false,
    onSelectAdbDevice: (String) -> Unit = {},
    onRefreshAdbDevices: () -> Unit = {},
    onInstallItem: (ExtractionHistoryItem) -> Unit = {},
    onOpenFolder: (ExtractionHistoryItem) -> Unit = {},
    onDeleteItem: (Long) -> Unit = {},
    onClearHistory: () -> Unit = {}
) {
    val listState = rememberLazyListState()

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
                        text = stringResource(Res.string.history_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(Res.string.recent_extractions_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!needsSettingsConfig) {
                        AdbDeviceSelector(
                            devices = adbDevices,
                            selectedDeviceId = selectedDeviceId,
                            isRefreshing = isRefreshingDevices,
                            enabled = !isLoading,
                            onSelectDevice = onSelectAdbDevice,
                            onRefreshDevices = onRefreshAdbDevices
                        )
                    }

                    if (items.isNotEmpty()) {
                        OutlinedButton(
                            modifier = Modifier.height(40.dp),
                            onClick = onClearHistory,
                            enabled = !isLoading,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(Res.string.clear_history),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        } else if (items.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onClearHistory,
                    enabled = !isLoading,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.clear_history),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .padding(horizontal = 32.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = stringResource(Res.string.history_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(Res.string.history_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 2.dp,
                        bottom = 16.dp,
                        end = if (shared.platform.isDesktop) 14.dp else 0.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = items,
                        key = { it.id }
                    ) { item ->
                        HistoryItemRow(
                            item = item,
                            isLoading = isLoading,
                            onInstallClick = { onInstallItem(item) },
                            onOpenFolderClick = { onOpenFolder(item) },
                            onDeleteClick = { onDeleteItem(item.id) }
                        )
                    }
                }

                PlatformVerticalScrollbar(
                    lazyListState = listState,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .padding(vertical = 2.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HistoryItemRow(
    item: ExtractionHistoryItem,
    isLoading: Boolean,
    onInstallClick: () -> Unit,
    onOpenFolderClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val exists by produceState(initialValue = true, key1 = item.outputPath) {
        value = withContext(Dispatchers.IO) {
            fileExists(item.outputPath)
        }
    }
    val formattedDate = remember(item.createdAt) {
        formatHistoryTimestamp(item.createdAt)
    }
    val formatLabel = if (item.format == ExtractorOption.APKS) {
        stringResource(Res.string.apks)
    } else {
        stringResource(Res.string.universal_apk)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (shared.platform.isDesktop) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            modifier = Modifier.weight(1f, fill = false),
                            text = item.aabName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                text = formatLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        if (item.usedDebugKeystore) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    text = stringResource(Res.string.debug_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!exists) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = semantic.errorContainer
                            ) {
                                Text(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    text = stringResource(Res.string.file_missing),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantic.onErrorContainer
                                )
                            }
                        }

                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    Text(
                        text = item.outputPath,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = item.aabName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                text = formatLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        if (item.usedDebugKeystore) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    text = stringResource(Res.string.debug_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!exists) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = semantic.errorContainer
                            ) {
                                Text(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    text = stringResource(Res.string.file_missing),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantic.onErrorContainer
                                )
                            }
                        }
                    }

                    Text(
                        text = "${item.outputPath.substringAfterLast('/')} · $formattedDate",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (shared.platform.isDesktop) {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            positioning = TooltipAnchorPosition.Above,
                            spacingBetweenTooltipAndAnchor = 6.dp
                        ),
                        tooltip = {
                            PlainTooltip {
                                Text(stringResource(Res.string.open_folder))
                            }
                        },
                        state = rememberTooltipState()
                    ) {
                        IconButton(
                            modifier = Modifier.size(36.dp),
                            enabled = exists,
                            onClick = onOpenFolderClick
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = stringResource(Res.string.open_folder),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                FilledTonalButton(
                    modifier = Modifier.height(36.dp),
                    onClick = onInstallClick,
                    enabled = exists && !isLoading,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.InstallMobile,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.install),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = TooltipAnchorPosition.Above,
                        spacingBetweenTooltipAndAnchor = 6.dp
                    ),
                    tooltip = {
                        PlainTooltip {
                            Text(stringResource(Res.string.remove_from_history))
                        }
                    },
                    state = rememberTooltipState()
                ) {
                    IconButton(
                        modifier = Modifier.size(36.dp),
                        enabled = !isLoading,
                        onClick = onDeleteClick
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(Res.string.remove_from_history),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun HistoryContentPreview() {
    AabToApkTheme {
        HistoryContent(
            items = listOf(
                ExtractionHistoryItem(
                    id = 1L,
                    aabName = "app-release.aab",
                    outputPath = "/home/user/Downloads/AabToApk/app-release.apks",
                    format = ExtractorOption.APKS,
                    usedDebugKeystore = true,
                    createdAt = 1_764_700_000_000L
                ),
                ExtractionHistoryItem(
                    id = 2L,
                    aabName = "app-prod.aab",
                    outputPath = "/home/user/Downloads/AabToApk/app-prod-(universal).apk",
                    format = ExtractorOption.UNIVERSAL_APK,
                    usedDebugKeystore = false,
                    createdAt = 1_764_650_000_000L
                )
            ),
            adbDevices = listOf(
                AdbDevice(
                    serial = "emulator-5554",
                    state = AdbDeviceState.DEVICE,
                    model = "Pixel_8_API_35"
                )
            ),
            selectedDeviceId = "emulator-5554"
        )
    }
}

@Preview
@Composable
private fun HistoryContentEmptyPreview() {
    AabToApkTheme {
        HistoryContent(items = emptyList())
    }
}

@Preview
@Composable
private fun HistoryItemRowPreview() {
    AabToApkTheme {
        HistoryItemRow(
            item = ExtractionHistoryItem(
                id = 1L,
                aabName = "app-release.aab",
                outputPath = "/home/user/Downloads/AabToApk/app-release.apks",
                format = ExtractorOption.APKS,
                usedDebugKeystore = true,
                createdAt = 1_764_700_000_000L
            ),
            isLoading = false,
            onInstallClick = {},
            onOpenFolderClick = {},
            onDeleteClick = {}
        )
    }
}
