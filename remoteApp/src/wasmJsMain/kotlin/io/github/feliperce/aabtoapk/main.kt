package io.github.feliperce.aabtoapk

import aabtoapk.remoteapp.generated.resources.Res
import aabtoapk.remoteapp.generated.resources.ic_kotlin
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeViewport
import io.github.feliperce.aabtoapk.feature.extractor.data.di.dataModule
import io.github.feliperce.aabtoapk.feature.extractor.di.extractorModule
import io.github.feliperce.aabtoapk.feature.extractor.view.ExtractorScreen
import io.github.feliperce.aabtoapk.platform.ThemeMode
import io.github.feliperce.aabtoapk.platform.loadThemeMode
import io.github.feliperce.aabtoapk.platform.saveThemeMode
import kotlinx.browser.document
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.preloadImageBitmap
import org.koin.core.context.startKoin
import ui.theme.AabToApkTheme

fun main() {
    startKoin {
        modules(
            listOf(dataModule, extractorModule)
        )
    }

    ComposeViewport(document.body!!) {
        val kotlinLogo by preloadImageBitmap(Res.drawable.ic_kotlin)
        var themeMode by remember { mutableStateOf(loadThemeMode()) }

        LaunchedEffect(kotlinLogo != null) {
            if (kotlinLogo != null) {
                document.getElementById("loader")?.remove()
            }
        }

        LaunchedEffect(Unit) {
            delay(3000)
            document.getElementById("loader")?.remove()
        }

        val darkTheme = when (themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }

        AabToApkTheme(darkTheme = darkTheme) {
            ExtractorScreen(
                themeMode = themeMode,
                onThemeModeChange = { nextMode ->
                    themeMode = nextMode
                    saveThemeMode(nextMode)
                }
            )
        }
    }
}
