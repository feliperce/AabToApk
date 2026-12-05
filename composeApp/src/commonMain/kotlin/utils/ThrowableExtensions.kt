package utils

fun Throwable.toReadableDetail(): String {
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
