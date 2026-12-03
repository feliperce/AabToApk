package io.github.feliperce.aabtoapk.utils.extractor

import java.util.UUID

enum class ErrorType {
    NONE,
    SIGN_FAILURE,
    AAB_EXTRACT_FAILURE,
    INSTALL_APK_ERROR,
    INVALID_SETTINGS
}

data class ErrorMsg(
    val type: ErrorType = ErrorType.NONE,
    val detail: String? = null,
    val id: String = UUID.randomUUID().toString()
)

internal fun Throwable.toErrorDetail(): String {
    val root = generateSequence(this) { it.cause }.last()
    val primary = message?.trim().orEmpty()
    val rootMsg = root.message?.trim().orEmpty()
    return when {
        rootMsg.isNotEmpty() && rootMsg != primary && primary.isNotEmpty() -> "$primary\n$rootMsg"
        primary.isNotEmpty() -> primary
        rootMsg.isNotEmpty() -> rootMsg
        else -> this::class.simpleName ?: toString()
    }
}

enum class SuccessMsgType {
    NONE,
    EXTRACT_AAB,
    INSTALL_APKS,
    SETTINGS_CHANGED
}

data class SuccessMsg(
    val type: SuccessMsgType = SuccessMsgType.NONE,
    val id: String = UUID.randomUUID().toString()
)
