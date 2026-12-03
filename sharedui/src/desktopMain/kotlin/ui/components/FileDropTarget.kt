package ui.components

import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragData
import androidx.compose.ui.draganddrop.dragData
import java.io.File
import java.net.URI

@OptIn(ExperimentalComposeUiApi::class)
actual fun Modifier.fileDropTarget(
    enabled: Boolean,
    acceptedExtensions: List<String>,
    onDraggingChanged: (Boolean) -> Unit,
    onFileDropped: (String) -> Unit,
): Modifier {
    if (!enabled) return this

    val normalizedExtensions = acceptedExtensions.map { it.lowercase().trimStart('.') }

    fun resolveDroppedPath(event: DragAndDropEvent): String? {
        val data = event.dragData() as? DragData.FilesList ?: return null
        val files = data.readFiles()
        for (rawUri in files) {
            val file = runCatching { File(URI(rawUri)) }.getOrElse { File(rawUri) }
            if (!file.isFile) continue
            if (normalizedExtensions.isEmpty() || file.extension.lowercase() in normalizedExtensions) {
                return file.absolutePath
            }
        }
        return null
    }

    return dragAndDropTarget(
        shouldStartDragAndDrop = { event ->
            event.dragData() is DragData.FilesList
        },
        target = object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) {
                onDraggingChanged(true)
            }

            override fun onExited(event: DragAndDropEvent) {
                onDraggingChanged(false)
            }

            override fun onEnded(event: DragAndDropEvent) {
                onDraggingChanged(false)
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                onDraggingChanged(false)
                val path = resolveDroppedPath(event) ?: return false
                onFileDropped(path)
                return true
            }
        }
    )
}
