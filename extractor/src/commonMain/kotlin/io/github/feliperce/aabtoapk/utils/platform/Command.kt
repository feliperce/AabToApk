package io.github.feliperce.aabtoapk.utils.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class CommandResult(
    val exitCode: Int,
    val output: String
)

suspend fun execAndWait(command: List<String>, dir: File? = null): Int {
    return withContext(Dispatchers.IO) {
        ProcessBuilder(command)
            .redirectErrorStream(true)
            .inheritIO()
            .directory(dir)
            .start()
            .waitFor()
    }
}

suspend fun execAndCapture(command: List<String>, dir: File? = null): CommandResult {
    return withContext(Dispatchers.IO) {
        val process = ProcessBuilder(command)
            .redirectErrorStream(true)
            .directory(dir)
            .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val exitCode = process.waitFor()
        CommandResult(
            exitCode = exitCode,
            output = output.trim()
        )
    }
}
