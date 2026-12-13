package ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot.Companion.withMutableSnapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.path
import ui.theme.AabToApkTheme
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpinnerTextInput(
    modifier: Modifier = Modifier,
    title: String,
    initialText: String = "",
    placeholder: String? = null,
    supportingText: String? = null,
    isEnabled: Boolean = false,
    items: List<SpinnerItem>,
    onItemChanged: (item: SpinnerItem) -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }
    var selectedOptionText by remember { mutableStateOf(initialText) }

    var selectedItem by remember(items) {
        mutableStateOf(SpinnerItem(selectedOptionText, null))
    }

    LaunchedEffect(initialText) {
        if (initialText != selectedOptionText) {
            selectedOptionText = initialText
        }
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (isEnabled) expanded = !expanded },
    ) {
        OutlinedTextField(
            modifier = modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, isEnabled),
            value = selectedOptionText,
            onValueChange = {
                selectedItem = if (it.isBlank()) {
                    SpinnerItem("", null)
                } else {
                    selectedItem.copy(name = it)
                }
                selectedOptionText = it
                onItemChanged(selectedItem)
            },
            label = { Text(title) },
            placeholder = placeholder?.let {
                {
                    Text(
                        text = it,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            supportingText = supportingText?.let {
                { Text(it) }
            },
            enabled = isEnabled
        )

        if (items.isNotEmpty()) {
            DropdownMenu(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .exposedDropdownSize(true),
                properties = PopupProperties(focusable = false),
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                items.forEach { selectionOption ->
                    DropdownMenuItem(
                        enabled = isEnabled,
                        text = {
                            Text(
                                text = selectionOption.name,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        },
                        onClick = {
                            selectedItem = selectionOption
                            selectedOptionText = selectionOption.name
                            onItemChanged(selectedItem.copy(name = selectedOptionText))
                            expanded = false
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }
    }
}

@Composable
fun RadioGroup(
    radioOptions: List<RadioItem>,
    selectedOption: RadioItem,
    isEnabled: Boolean = true,
    onItemSelected: (radioItem: RadioItem) -> Unit
) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier.fillMaxWidth()
    ) {
        radioOptions.forEachIndexed { index, item ->
            val isSelected = item == selectedOption
            SegmentedButton(
                selected = isSelected,
                onClick = {
                    if (isEnabled && item.enabled) {
                        onItemSelected(item)
                    }
                },
                enabled = isEnabled && item.enabled,
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = radioOptions.size,
                    baseShape = RoundedCornerShape(12.dp)
                ),
                border = SegmentedButtonDefaults.borderStroke(
                    color = MaterialTheme.colorScheme.outlineVariant
                ),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    activeBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                label = {
                    Text(
                        text = item.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

@Composable
fun FilePickerTextField(
    modifier: Modifier = Modifier,
    initialText: String = "",
    displayText: String? = null,
    label: String? = null,
    enabled: Boolean = true,
    supportingText: String? = null,
    onFileResult: (fileResult: PlatformFile) -> Unit = {},
    fileType: FileKitType = FileKitType.File(),
    pickerTitle: String? = null,
    enableDragAndDrop: Boolean = false,
    useDropZoneStyle: Boolean = false,
    acceptedExtensions: List<String> = emptyList(),
    dropHint: String? = null,
    dropActiveText: String? = null,
    onFilePathDropped: ((String) -> Unit)? = null,
    onClear: (() -> Unit)? = null,
    clearContentDescription: String? = null
) {
    var text by remember { mutableStateOf(initialText) }
    var isDraggingOver by remember { mutableStateOf(false) }

    LaunchedEffect(initialText) {
        withMutableSnapshot {
            text = initialText
        }
    }

    val dialogSettings = remember(pickerTitle) {
        createDialogSettings(pickerTitle)
    }

    val pickerLauncher = rememberFilePickerLauncher(
        type = fileType,
        dialogSettings = dialogSettings
    ) { file ->
        file?.let {
            onFileResult(it)
            text = it.path.ifEmpty { it.name }
        }
    }

    val clickAction = {
        if (enabled) {
            pickerLauncher.launch()
        }
    }

    val dropModifier = if (enableDragAndDrop && onFilePathDropped != null) {
        Modifier.fileDropTarget(
            enabled = enabled,
            acceptedExtensions = acceptedExtensions,
            onDraggingChanged = { isDraggingOver = it },
            onFileDropped = { droppedPath ->
                text = droppedPath
                onFilePathDropped(droppedPath)
            }
        )
    } else {
        Modifier
    }

    if (useDropZoneStyle && enableDragAndDrop && onFilePathDropped != null) {
        val borderColor by animateColorAsState(
            targetValue = when {
                isDraggingOver -> MaterialTheme.colorScheme.primary
                text.isNotEmpty() -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outline
            }
        )
        val containerColor by animateColorAsState(
            targetValue = when {
                isDraggingOver -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                else -> MaterialTheme.colorScheme.surfaceContainer
            }
        )

        Surface(
            modifier = modifier
                .then(dropModifier)
                .clickable(enabled = enabled, onClick = clickAction),
            shape = RoundedCornerShape(14.dp),
            color = containerColor,
            border = BorderStroke(
                width = if (isDraggingOver) 1.5.dp else 1.dp,
                color = borderColor
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 36.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isDraggingOver || text.isEmpty()) {
                            Icons.Rounded.UploadFile
                        } else {
                            Icons.Rounded.FolderOpen
                        },
                        contentDescription = null,
                        tint = if (isDraggingOver || text.isNotEmpty()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = when {
                            isDraggingOver && !dropActiveText.isNullOrEmpty() -> dropActiveText
                            text.isNotEmpty() -> text.substringAfterLast('/').substringAfterLast('\\')
                            !dropHint.isNullOrEmpty() -> dropHint
                            else -> label.orEmpty()
                        },
                        style = if (text.isNotEmpty() || isDraggingOver) {
                            MaterialTheme.typography.titleSmall
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                        color = if (text.isNotEmpty() || isDraggingOver) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (text.isNotEmpty() && !isDraggingOver) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (!supportingText.isNullOrEmpty()) {
                        Text(
                            text = supportingText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (text.isNotEmpty() && !isDraggingOver && onClear != null) {
                    IconButton(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(32.dp),
                        enabled = enabled,
                        onClick = {
                            text = ""
                            onClear()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = clearContentDescription,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    } else {
        val visibleText = if (text.isNotEmpty() && !displayText.isNullOrBlank()) displayText else text
        PickerOutlineTextField(
            modifier = modifier.then(dropModifier),
            text = if (isDraggingOver && !dropActiveText.isNullOrEmpty()) dropActiveText else visibleText,
            label = label,
            placeholder = dropHint,
            supportingText = supportingText,
            enabled = enabled,
            highlighted = isDraggingOver,
            clickAction = clickAction
        )
    }
}

@Composable
fun DirectoryPickerTextField(
    modifier: Modifier = Modifier,
    initialText: String = "",
    label: String? = null,
    placeholder: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    onDirectoryResult: (fileResult: PlatformFile) -> Unit = {},
    pickerTitle: String? = null
) {
    var text by remember { mutableStateOf(initialText) }

    LaunchedEffect(initialText) {
        withMutableSnapshot {
            text = initialText
        }
    }

    val dialogSettings = remember(pickerTitle) {
        createDialogSettings(pickerTitle)
    }

    val pickerLauncher = rememberDirectoryPickerLauncher(
        dialogSettings = dialogSettings
    ) { directory ->
        directory?.let {
            onDirectoryResult(it)
            text = it.path
        }
    }

    val clickAction = {
        if (enabled) {
            pickerLauncher.launch()
        }
    }

    PickerOutlineTextField(
        modifier = modifier,
        text = text,
        label = label,
        placeholder = placeholder,
        supportingText = supportingText,
        isError = isError,
        enabled = enabled,
        leadingIcon = leadingIcon,
        clickAction = clickAction
    )
}

@Composable
private fun PickerOutlineTextField(
    modifier: Modifier,
    text: String,
    label: String?,
    placeholder: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean,
    highlighted: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    clickAction: () -> Unit
) {
    OutlinedTextField(
        modifier = modifier,
        value = text,
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let {
            {
                Text(
                    text = it,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        onValueChange = {},
        maxLines = 1,
        singleLine = true,
        enabled = enabled,
        readOnly = true,
        isError = isError,
        shape = RoundedCornerShape(12.dp),
        leadingIcon = leadingIcon,
        supportingText = supportingText?.let { { Text(it) } },
        trailingIcon = {
            IconButton(
                onClick = clickAction,
                enabled = enabled
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = label,
                    tint = when {
                        isError -> MaterialTheme.colorScheme.error
                        highlighted -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        },
        interactionSource = remember { MutableInteractionSource() }
            .also { interactionSource ->
                LaunchedEffect(interactionSource) {
                    interactionSource.interactions.collect {
                        if (it is PressInteraction.Release) {
                            clickAction()
                        }
                    }
                }
            }
    )
}

data class SpinnerItem(
    val name: String,
    val data: Any?
)

@OptIn(ExperimentalUuidApi::class)
data class RadioItem(
    val id: String = Uuid.random().toHexString(),
    val text: String,
    val data: Any? = null,
    var isSelected: Boolean = false,
    val enabled: Boolean = true
)

val aabInputType: FileKitType = FileKitType.File(
    extensions = listOf("aab")
)

val keystoreInputType: FileKitType = FileKitType.File(
    extensions = listOf("keystore", "jks", "p12", "pfx")
)

@Preview
@Composable
private fun SpinnerTextInputPreview() {
    AabToApkTheme {
        SpinnerTextInput(
            title = "title",
            items = listOf(SpinnerItem("aaaa", null), SpinnerItem("bbbb", null))
        )
    }
}

@Preview
@Composable
private fun RadioGroupPreview() {
    AabToApkTheme {
        RadioGroup(
            radioOptions = listOf(
                RadioItem(text = "APKS"),
                RadioItem(text = "Universal APK")
            ),
            onItemSelected = {},
            selectedOption = RadioItem(text = "APKS")
        )
    }
}

@Preview
@Composable
private fun RadioGroupDisabledOptionPreview() {
    AabToApkTheme {
        val universal = RadioItem(text = "Universal APK", isSelected = true)
        RadioGroup(
            radioOptions = listOf(
                RadioItem(text = "APKS", enabled = false),
                universal
            ),
            onItemSelected = {},
            selectedOption = universal
        )
    }
}

@Preview
@Composable
private fun FilePickerTextFieldPreview() {
    AabToApkTheme {
        FilePickerTextField(
            onFileResult = {}
        )
    }
}

@Preview
@Composable
private fun DirectoryPickerTextFieldPreview() {
    AabToApkTheme {
        DirectoryPickerTextField(
            initialText = "/home/user/Android/Sdk/platform-tools",
            label = "ADB Dir Path",
            onDirectoryResult = {}
        )
    }
}
