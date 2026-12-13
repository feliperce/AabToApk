package io.github.feliperce.aabtoapk.feature.extractor.state

import io.github.feliperce.aabtoapk.platform.LocalFileHandle
import io.github.vinceglb.filekit.PlatformFile

sealed class ExtractorIntent {
    data object ExtractApk : ExtractorIntent()
    class UpdateKeystoreDebug(val isDebugKeystore: Boolean) : ExtractorIntent()
    class UpdateAabFile(val file: PlatformFile) : ExtractorIntent()
    class UpdateAabFileHandle(val fileName: String, val fileSize: Long, val handle: LocalFileHandle) : ExtractorIntent()
    data object ClearAabFile : ExtractorIntent()
    class UpdateKeystoreFile(val file: PlatformFile) : ExtractorIntent()
    class UpdateKeystoreFileHandle(val fileName: String, val handle: LocalFileHandle) : ExtractorIntent()
    data object ClearKeystoreFile : ExtractorIntent()
    class UpdateKeystorePassword(val password: String) : ExtractorIntent()
    class UpdateKeystoreAlias(val alias: String) : ExtractorIntent()
    class UpdateKeystoreKeyPassword(val keyPassword: String) : ExtractorIntent()
    data object CancelExtraction : ExtractorIntent()
    data object DismissResult : ExtractorIntent()
    data object DismissError : ExtractorIntent()
}
