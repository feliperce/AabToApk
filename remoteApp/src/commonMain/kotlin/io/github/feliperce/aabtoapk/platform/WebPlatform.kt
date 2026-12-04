package io.github.feliperce.aabtoapk.platform

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode {
            return entries.firstOrNull { it.key == key } ?: SYSTEM
        }
    }
}

expect fun loadThemeMode(): ThemeMode

expect fun saveThemeMode(mode: ThemeMode)

expect fun loadHistoryJson(): String?

expect fun saveHistoryJson(json: String)

expect fun clearHistoryStorage()

expect fun copyTextToClipboard(text: String)

expect fun currentEpochMillis(): Long

expect fun formatEpochTime(epochMillis: Long): String

expect fun registerWebFileDropListener(
    onDraggingChanged: (Boolean) -> Unit,
    onFileDropped: (fileName: String, bytes: ByteArray) -> Unit
): () -> Unit
