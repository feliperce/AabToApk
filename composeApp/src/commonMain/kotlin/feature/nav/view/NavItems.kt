package feature.nav.view

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val title: String, val route: String) {
    data object ExtractorScreen : Screen("AabToApk", "extractor")
    data object HistoryScreen : Screen("History", "history")
    data object SettingsScreen : Screen("Settings", "settings")
}

data class BottomNavigationItem(
    val route: String,
    val icon: ImageVector,
    val unselectedIcon: ImageVector,
    val iconContentDescription: String,
    val label: String
)

val bottomNavigationItems = if (shared.platform.isAndroid) {
    listOf(
        BottomNavigationItem(
            route = Screen.ExtractorScreen.route,
            icon = Icons.Rounded.Unarchive,
            unselectedIcon = Icons.Outlined.Unarchive,
            iconContentDescription = "Extractor",
            label = "Extractor"
        ),
        BottomNavigationItem(
            route = Screen.HistoryScreen.route,
            icon = Icons.Rounded.History,
            unselectedIcon = Icons.Outlined.History,
            iconContentDescription = "History",
            label = "History"
        )
    )
} else {
    listOf(
        BottomNavigationItem(
            route = Screen.ExtractorScreen.route,
            icon = Icons.Rounded.Unarchive,
            unselectedIcon = Icons.Outlined.Unarchive,
            iconContentDescription = "Extractor",
            label = "Extractor"
        ),
        BottomNavigationItem(
            route = Screen.HistoryScreen.route,
            icon = Icons.Rounded.History,
            unselectedIcon = Icons.Outlined.History,
            iconContentDescription = "History",
            label = "History"
        ),
        BottomNavigationItem(
            route = Screen.SettingsScreen.route,
            icon = Icons.Rounded.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            iconContentDescription = "Settings",
            label = "Settings"
        )
    )
}
