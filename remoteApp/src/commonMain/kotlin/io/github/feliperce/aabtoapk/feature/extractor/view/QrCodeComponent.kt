package io.github.feliperce.aabtoapk.feature.extractor.view

import aabtoapk.remoteapp.generated.resources.Res
import aabtoapk.remoteapp.generated.resources.close
import aabtoapk.remoteapp.generated.resources.copy_link
import aabtoapk.remoteapp.generated.resources.qr_dialog_subtitle
import aabtoapk.remoteapp.generated.resources.qr_dialog_title
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.feliperce.aabtoapk.feature.extractor.util.QrCodeEncoder
import org.jetbrains.compose.resources.stringResource
import ui.theme.AabToApkTheme

@Composable
fun QrCodeCanvas(
    content: String,
    size: Dp = 180.dp,
    modifier: Modifier = Modifier
) {
    val matrix = remember(content) { QrCodeEncoder.encode(content) }

    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(16.dp),
        color = Color.White
    ) {
        if (matrix != null) {
            Canvas(
                modifier = Modifier
                    .size(size)
                    .padding(14.dp)
            ) {
                val cellSize = this.size.minDimension / matrix.size
                val offsetX = (this.size.width - cellSize * matrix.size) / 2f
                val offsetY = (this.size.height - cellSize * matrix.size) / 2f

                for (row in 0 until matrix.size) {
                    for (col in 0 until matrix.size) {
                        if (matrix.get(row, col)) {
                            drawRect(
                                color = Color(0xFF111315),
                                topLeft = Offset(
                                    x = offsetX + col * cellSize,
                                    y = offsetY + row * cellSize
                                ),
                                size = Size(cellSize + 0.5f, cellSize + 0.5f)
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
fun QrDownloadDialog(
    fileName: String,
    downloadUrl: String,
    onCopyLink: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.QrCode2,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(Res.string.qr_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(Res.string.qr_dialog_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                QrCodeCanvas(
                    content = downloadUrl,
                    size = 216.dp
                )
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCopyLink,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(Res.string.copy_link))
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes()
            ) {
                Text(stringResource(Res.string.close))
            }
        }
    )
}

@Preview
@Composable
private fun QrCodeCanvasPreview() {
    AabToApkTheme {
        QrCodeCanvas(
            content = "https://aabtoapk.io/download/sample-hash-12345"
        )
    }
}

@Preview
@Composable
private fun QrDownloadDialogPreview() {
    AabToApkTheme {
        QrDownloadDialog(
            fileName = "app-release-(universal).apk",
            downloadUrl = "https://aabtoapk.io/download/sample-hash-12345",
            onCopyLink = {},
            onDismiss = {}
        )
    }
}
