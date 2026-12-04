package io.github.feliperce.aabtoapk.feature.extractor.view

import aabtoapk.remoteapp.generated.resources.Res
import aabtoapk.remoteapp.generated.resources.apks
import aabtoapk.remoteapp.generated.resources.cancel
import aabtoapk.remoteapp.generated.resources.clear_history
import aabtoapk.remoteapp.generated.resources.copy_link
import aabtoapk.remoteapp.generated.resources.debug_badge
import aabtoapk.remoteapp.generated.resources.dismiss
import aabtoapk.remoteapp.generated.resources.download
import aabtoapk.remoteapp.generated.resources.extracting_stage
import aabtoapk.remoteapp.generated.resources.extraction_ready
import aabtoapk.remoteapp.generated.resources.file_extracted_success
import aabtoapk.remoteapp.generated.resources.qr_code
import aabtoapk.remoteapp.generated.resources.recent_extractions
import aabtoapk.remoteapp.generated.resources.recent_extractions_subtitle
import aabtoapk.remoteapp.generated.resources.remove_from_history
import aabtoapk.remoteapp.generated.resources.universal_apk
import aabtoapk.remoteapp.generated.resources.uploading_progress
import aabtoapk.remoteapp.generated.resources.uploading_stage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.feliperce.aabtoapk.feature.extractor.model.ExtractorResponseDto
import io.github.feliperce.aabtoapk.feature.extractor.state.ExtractionStage
import io.github.feliperce.aabtoapk.feature.extractor.state.UploadProgress
import io.github.feliperce.aabtoapk.feature.extractor.state.WebExtractionHistoryItem
import io.github.feliperce.aabtoapk.feature.extractor.util.formatFileSize
import io.github.feliperce.aabtoapk.platform.formatEpochTime
import org.jetbrains.compose.resources.stringResource
import ui.components.FormCard
import ui.theme.AabToApkTheme
import ui.theme.LocalSemanticColors

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WebProgressCard(
    stage: ExtractionStage,
    uploadProgress: UploadProgress,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (stage == ExtractionStage.EXTRACTING) {
                ContainedLoadingIndicator(modifier = Modifier.size(38.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val fraction = uploadProgress.fraction
                val label = when {
                    stage == ExtractionStage.EXTRACTING -> stringResource(Res.string.extracting_stage)
                    fraction != null && uploadProgress.totalBytes > 0L -> stringResource(
                        Res.string.uploading_progress,
                        (fraction * 100).toInt(),
                        formatFileSize(uploadProgress.bytesSent),
                        formatFileSize(uploadProgress.totalBytes)
                    )
                    else -> stringResource(Res.string.uploading_stage)
                }

                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (stage == ExtractionStage.UPLOADING) {
                    if (fraction != null) {
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }

            OutlinedButton(
                modifier = Modifier.height(38.dp),
                onClick = onCancelClick,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = stringResource(Res.string.cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WebResultCard(
    response: ExtractorResponseDto,
    onDownloadClick: () -> Unit,
    onCopyLinkClick: () -> Unit,
    onShowQrClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    val formatLabel = if (response.fileType.equals("apk", ignoreCase = true)) {
        stringResource(Res.string.universal_apk)
    } else {
        stringResource(Res.string.apks)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = semantic.successContainer,
        border = BorderStroke(1.dp, semantic.successAccent.copy(alpha = 0.4f))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            val showInlineQr = maxWidth >= 600.dp

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = semantic.successAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            modifier = Modifier.weight(1f),
                            text = stringResource(Res.string.extraction_ready),
                            style = MaterialTheme.typography.titleMedium,
                            color = semantic.onSuccessContainer
                        )
                        IconButton(
                            modifier = Modifier.size(32.dp),
                            onClick = onDismissClick
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(Res.string.dismiss),
                                tint = semantic.onSuccessContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            modifier = Modifier.weight(1f, fill = false),
                            text = stringResource(Res.string.file_extracted_success, response.fileName),
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.onSuccessContainer.copy(alpha = 0.9f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = semantic.successAccent.copy(alpha = 0.2f)
                        ) {
                            Text(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                text = formatLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = semantic.onSuccessContainer
                            )
                        }
                        if (response.debugKeystore) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = semantic.onSuccessContainer.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    text = stringResource(Res.string.debug_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = semantic.onSuccessContainer
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            modifier = Modifier.height(40.dp),
                            onClick = onDownloadClick,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(Res.string.download),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        FilledTonalButton(
                            modifier = Modifier.height(40.dp),
                            onClick = onCopyLinkClick,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(Res.string.copy_link),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            modifier = Modifier.height(40.dp),
                            onClick = onShowQrClick,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(Res.string.qr_code),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                if (showInlineQr) {
                    QrCodeCanvas(
                        content = response.downloadUrl,
                        size = 112.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onShowQrClick)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WebHistoryCard(
    items: List<WebExtractionHistoryItem>,
    onDownloadItem: (WebExtractionHistoryItem) -> Unit,
    onCopyItemLink: (WebExtractionHistoryItem) -> Unit,
    onShowItemQr: (WebExtractionHistoryItem) -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    FormCard(
        modifier = modifier.fillMaxWidth(),
        title = stringResource(Res.string.recent_extractions),
        subtitle = stringResource(Res.string.recent_extractions_subtitle),
        leadingIcon = Icons.Rounded.History,
        headerTrailing = {
            TextButton(
                onClick = onClearHistory,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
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
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { item ->
                WebHistoryRow(
                    item = item,
                    onDownloadClick = { onDownloadItem(item) },
                    onCopyClick = { onCopyItemLink(item) },
                    onQrClick = { onShowItemQr(item) },
                    onRemoveClick = { onRemoveItem(item.id) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WebHistoryRow(
    item: WebExtractionHistoryItem,
    onDownloadClick: () -> Unit,
    onCopyClick: () -> Unit,
    onQrClick: () -> Unit,
    onRemoveClick: () -> Unit
) {
    val formatLabel = if (item.fileType.equals("apk", ignoreCase = true)) {
        stringResource(Res.string.universal_apk)
    } else {
        stringResource(Res.string.apks)
    }
    val timeLabel = remember(item.createdAtMillis) {
        formatEpochTime(item.createdAtMillis)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        modifier = Modifier.weight(1f, fill = false),
                        text = item.fileName,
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
                    if (item.debugKeystore) {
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
                    if (timeLabel.isNotEmpty()) {
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Text(
                    text = item.downloadUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    modifier = Modifier.size(34.dp),
                    onClick = onQrClick
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = stringResource(Res.string.qr_code),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    modifier = Modifier.size(34.dp),
                    onClick = onCopyClick
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(Res.string.copy_link),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }

                FilledTonalButton(
                    modifier = Modifier.height(34.dp),
                    onClick = onDownloadClick,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.download),
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                IconButton(
                    modifier = Modifier.size(34.dp),
                    onClick = onRemoveClick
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

@Preview
@Composable
private fun WebProgressCardUploadingPreview() {
    AabToApkTheme {
        WebProgressCard(
            stage = ExtractionStage.UPLOADING,
            uploadProgress = UploadProgress(bytesSent = 15_400_000L, totalBytes = 24_100_000L),
            onCancelClick = {}
        )
    }
}

@Preview
@Composable
private fun WebProgressCardExtractingPreview() {
    AabToApkTheme {
        WebProgressCard(
            stage = ExtractionStage.EXTRACTING,
            uploadProgress = UploadProgress(),
            onCancelClick = {}
        )
    }
}

@Preview
@Composable
private fun WebResultCardPreview() {
    AabToApkTheme {
        WebResultCard(
            response = ExtractorResponseDto(
                fileName = "app-release-(universal).apk",
                fileType = "apk",
                downloadUrl = "https://aabtoapk.io/download/abc12345",
                debugKeystore = true
            ),
            onDownloadClick = {},
            onCopyLinkClick = {},
            onShowQrClick = {},
            onDismissClick = {}
        )
    }
}

@Preview
@Composable
private fun WebHistoryCardPreview() {
    AabToApkTheme {
        WebHistoryCard(
            items = listOf(
                WebExtractionHistoryItem(
                    id = "1",
                    fileName = "app-release-(universal).apk",
                    fileType = "apk",
                    downloadUrl = "https://aabtoapk.io/download/abc12345",
                    debugKeystore = true,
                    createdAtMillis = 1_764_700_000_000L
                )
            ),
            onDownloadItem = {},
            onCopyItemLink = {},
            onShowItemQr = {},
            onRemoveItem = {},
            onClearHistory = {}
        )
    }
}
