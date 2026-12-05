package io.github.feliperce.aabtoapk.feature.extractor.view

import aabtoapk.remoteapp.generated.resources.Res
import aabtoapk.remoteapp.generated.resources.cancel
import aabtoapk.remoteapp.generated.resources.debug_badge
import aabtoapk.remoteapp.generated.resources.dismiss
import aabtoapk.remoteapp.generated.resources.download
import aabtoapk.remoteapp.generated.resources.extraction_ready
import aabtoapk.remoteapp.generated.resources.file_extracted_success
import aabtoapk.remoteapp.generated.resources.offline_badge
import aabtoapk.remoteapp.generated.resources.result_stats
import aabtoapk.remoteapp.generated.resources.signed_badge
import aabtoapk.remoteapp.generated.resources.stage_converting
import aabtoapk.remoteapp.generated.resources.stage_packaging
import aabtoapk.remoteapp.generated.resources.stage_preparing
import aabtoapk.remoteapp.generated.resources.stage_reading
import aabtoapk.remoteapp.generated.resources.stage_signing
import aabtoapk.remoteapp.generated.resources.universal_apk
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.feliperce.aabtoapk.feature.extractor.state.ExtractionResult
import io.github.feliperce.aabtoapk.feature.extractor.state.ExtractionStage
import io.github.feliperce.aabtoapk.feature.extractor.util.formatFileSize
import org.jetbrains.compose.resources.stringResource
import ui.theme.AabToApkTheme
import ui.theme.LocalSemanticColors

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WebProgressCard(
    stage: ExtractionStage,
    progress: Float,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    val percent = (clamped * 100).toInt()
    val label = when (stage) {
        ExtractionStage.PREPARING_RESOURCES -> stringResource(Res.string.stage_preparing, percent)
        ExtractionStage.CONVERTING_FILES -> stringResource(Res.string.stage_converting, percent)
        ExtractionStage.PACKAGING -> stringResource(Res.string.stage_packaging, percent)
        ExtractionStage.SIGNING -> stringResource(Res.string.stage_signing, percent)
        else -> stringResource(Res.string.stage_reading, percent)
    }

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
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                LinearProgressIndicator(
                    progress = { clamped },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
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
    result: ExtractionResult,
    onDownloadClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    val durationLabel = remember(result.durationMs) {
        if (result.durationMs < 1000L) {
            "${result.durationMs} ms"
        } else {
            val tenths = result.durationMs / 100L
            "${tenths / 10}.${tenths % 10}s"
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = semantic.successContainer,
        border = BorderStroke(1.dp, semantic.successAccent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.file_extracted_success, result.fileName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = semantic.onSuccessContainer.copy(alpha = 0.92f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = semantic.successAccent.copy(alpha = 0.22f)
                    ) {
                        Text(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            text = stringResource(Res.string.offline_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = semantic.onSuccessContainer
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = semantic.onSuccessContainer.copy(alpha = 0.12f)
                    ) {
                        Text(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            text = stringResource(Res.string.universal_apk),
                            style = MaterialTheme.typography.labelMedium,
                            color = semantic.onSuccessContainer
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = semantic.onSuccessContainer.copy(alpha = 0.12f)
                    ) {
                        Text(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            text = if (result.debugKeystore) {
                                stringResource(Res.string.debug_badge)
                            } else {
                                stringResource(Res.string.signed_badge)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = semantic.onSuccessContainer
                        )
                    }
                    Text(
                        modifier = Modifier.align(Alignment.CenterVertically),
                        text = stringResource(
                            Res.string.result_stats,
                            formatFileSize(result.sizeBytes),
                            durationLabel
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = semantic.onSuccessContainer.copy(alpha = 0.8f)
                    )
                }
            }

            Button(
                modifier = Modifier.height(42.dp),
                onClick = onDownloadClick,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.download),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Preview
@Composable
private fun WebProgressCardPreview() {
    AabToApkTheme {
        WebProgressCard(
            stage = ExtractionStage.CONVERTING_FILES,
            progress = 0.56f,
            onCancelClick = {}
        )
    }
}

@Preview
@Composable
private fun WebResultCardPreview() {
    AabToApkTheme {
        WebResultCard(
            result = ExtractionResult(
                fileName = "app-release-(universal).apk",
                blobUrl = "blob:http://localhost:8090/demo",
                sizeBytes = 34_000_000L,
                durationMs = 720L,
                debugKeystore = true
            ),
            onDownloadClick = {},
            onDismissClick = {}
        )
    }
}
