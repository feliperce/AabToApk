package ui.components

import androidx.compose.ui.Modifier

expect fun Modifier.fileDropTarget(
    enabled: Boolean,
    acceptedExtensions: List<String>,
    onDraggingChanged: (Boolean) -> Unit,
    onFileDropped: (String) -> Unit,
): Modifier
