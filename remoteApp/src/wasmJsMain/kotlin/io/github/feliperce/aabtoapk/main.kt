package io.github.feliperce.aabtoapk

import aabtoapk.remoteapp.generated.resources.Res
import aabtoapk.remoteapp.generated.resources.ic_kotlin
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.window.ComposeViewport
import io.github.feliperce.aabtoapk.feature.extractor.data.di.dataModule
import io.github.feliperce.aabtoapk.feature.extractor.di.extractorModule
import io.github.feliperce.aabtoapk.feature.extractor.view.ExtractorScreen
import kotlinx.browser.document
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.preloadImageBitmap
import org.koin.core.context.startKoin

fun main() {
    startKoin {
        modules(
            listOf(dataModule, extractorModule)
        )
    }

    ComposeViewport(document.body!!) {
        val kotlinLogo by preloadImageBitmap(Res.drawable.ic_kotlin)

        LaunchedEffect(kotlinLogo != null) {
            if (kotlinLogo != null) {
                document.getElementById("loader")?.remove()
            }
        }

        LaunchedEffect(Unit) {
            delay(3000)
            document.getElementById("loader")?.remove()
        }

        MaterialTheme {
            ExtractorScreen()
        }
    }
}
