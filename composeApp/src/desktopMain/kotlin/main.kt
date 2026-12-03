import aabtoapk.composeapp.generated.resources.Res
import aabtoapk.composeapp.generated.resources.ic_aabtoapk
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import di.initKoin
import feature.nav.view.NavScreen
import org.jetbrains.compose.resources.painterResource
import shared.di.DesktopDispatcher
import shared.di.PlatformModule
import ui.theme.AabToApkTheme
import java.awt.Dimension

fun main() = application {
    DesktopDispatcher.initialize()
    initKoin(
        actualModules = listOf(PlatformModule().module)
    )

    val state = rememberWindowState(
        size = DpSize(1120.dp, 740.dp),
        position = WindowPosition.Aligned(Alignment.Center)
    )

    Window(
        onCloseRequest = ::exitApplication,
        title = "AabToApk",
        state = state,
        icon = painterResource(Res.drawable.ic_aabtoapk)
    ) {
        window.minimumSize = Dimension(880, 640)
        AabToApkTheme {
            NavScreen()
        }
    }
}
