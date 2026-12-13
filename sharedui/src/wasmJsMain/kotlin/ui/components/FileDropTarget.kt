package ui.components

import androidx.compose.ui.Modifier

actual fun Modifier.fileDropTarget(
    enabled: Boolean,
    acceptedExtensions: List<String>,
    onDraggingChanged: (Boolean) -> Unit,
    onFileDropped: (String) -> Unit,
): Modifier = this
