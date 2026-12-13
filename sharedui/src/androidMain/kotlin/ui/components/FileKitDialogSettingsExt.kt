package ui.components

import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings

actual fun createDialogSettings(title: String?): FileKitDialogSettings =
    FileKitDialogSettings.createDefault()
