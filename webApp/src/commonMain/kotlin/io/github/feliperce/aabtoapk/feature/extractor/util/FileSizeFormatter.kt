package io.github.feliperce.aabtoapk.feature.extractor.util

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    return when {
        bytes >= mb -> {
            val tenths = ((bytes / mb) * 10.0).toLong()
            "${tenths / 10}.${tenths % 10} MB"
        }
        bytes >= kb -> {
            val tenths = ((bytes / kb) * 10.0).toLong()
            "${tenths / 10}.${tenths % 10} KB"
        }
        else -> "$bytes B"
    }
}
