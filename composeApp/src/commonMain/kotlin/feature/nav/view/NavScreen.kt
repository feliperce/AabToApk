package feature.nav.view

import aabtoapk.composeapp.generated.resources.Res
import aabtoapk.composeapp.generated.resources.app_name
import aabtoapk.composeapp.generated.resources.extractor_label
import aabtoapk.composeapp.generated.resources.extractor_title
import aabtoapk.composeapp.generated.resources.history_label
import aabtoapk.composeapp.generated.resources.history_title
import aabtoapk.composeapp.generated.resources.ic_aabtoapk
import aabtoapk.composeapp.generated.resources.settings_label
import aabtoapk.composeapp.generated.resources.settings_title
import aabtoapk.composeapp.generated.resources.toggle_navigation
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuOpen
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import feature.extractor.view.ExtractorScreen
import feature.extractor.view.HistoryScreen
import feature.extractor.viewmodel.ExtractorViewModel
import feature.nav.state.NavIntent
import feature.nav.viewmodel.NavViewModel
import feature.settings.view.SettingsScreen
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ui.theme.AabToApkTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavScreen() {
    val navController = rememberNavController()
    val navViewModel: NavViewModel = koinViewModel()
    val extractorViewModel: ExtractorViewModel = koinViewModel()
    val navUiState by navViewModel.navState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val navigateToRoute: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.startDestinationId) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (shared.platform.isDesktop) {
        var sidebarExpanded by remember { mutableStateOf(true) }
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: Screen.ExtractorScreen.route

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                DesktopSidebar(
                    currentRoute = currentRoute,
                    expanded = sidebarExpanded,
                    onExpandedChange = { sidebarExpanded = it },
                    onNavigateToRoute = navigateToRoute
                )

                VerticalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Scaffold(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surface,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { paddingValues ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                    ) {
                        AppNavHost(
                            navController = navController,
                            navViewModel = navViewModel,
                            extractorViewModel = extractorViewModel,
                            snackbarHostState = snackbarHostState,
                            onNavigateToSettings = { navigateToRoute(Screen.SettingsScreen.route) }
                        )
                    }
                }
            }
        }
    } else {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                navUiState.currentScreen?.let {
                    val title = when (it) {
                        Screen.ExtractorScreen -> stringResource(Res.string.extractor_title)
                        Screen.HistoryScreen -> stringResource(Res.string.history_title)
                        Screen.SettingsScreen -> stringResource(Res.string.settings_title)
                    }
                    TopAppBar(
                        title = { Text(text = title) },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            },
            bottomBar = {
                if (bottomNavigationItems.size > 1) {
                    DefaultBottomNavigation(navController)
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                AppNavHost(
                    navController = navController,
                    navViewModel = navViewModel,
                    extractorViewModel = extractorViewModel,
                    snackbarHostState = snackbarHostState,
                    onNavigateToSettings = { navigateToRoute(Screen.SettingsScreen.route) }
                )
            }
        }
    }
}

@Composable
private fun DesktopSidebar(
    currentRoute: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onNavigateToRoute: (String) -> Unit
) {
    val sidebarWidth by animateDpAsState(
        targetValue = if (expanded) 220.dp else 72.dp
    )
    val extractorLabel = stringResource(Res.string.extractor_label)
    val historyLabel = stringResource(Res.string.history_label)
    val settingsLabel = stringResource(Res.string.settings_label)

    Surface(
        modifier = Modifier
            .width(sidebarWidth)
            .fillMaxHeight(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (expanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(start = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(Res.drawable.ic_aabtoapk),
                            contentDescription = stringResource(Res.string.app_name),
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(7.dp))
                        )
                        Text(
                            text = stringResource(Res.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { onExpandedChange(false) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuOpen,
                            contentDescription = stringResource(Res.string.toggle_navigation),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = { onExpandedChange(true) },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = stringResource(Res.string.toggle_navigation),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            bottomNavigationItems.forEach { item ->
                val selected = currentRoute == item.route
                val label = when (item.route) {
                    Screen.ExtractorScreen.route -> extractorLabel
                    Screen.HistoryScreen.route -> historyLabel
                    Screen.SettingsScreen.route -> settingsLabel
                    else -> item.label
                }

                DesktopSidebarItem(
                    label = label,
                    icon = if (selected) item.icon else item.unselectedIcon,
                    selected = selected,
                    expanded = expanded,
                    onClick = { onNavigateToRoute(item.route) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DesktopSidebarItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        }
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    )

    val itemContent: @Composable () -> Unit = {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(12.dp),
            color = containerColor
        ) {
            if (expanded) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (expanded) {
        itemContent()
    } else {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                positioning = TooltipAnchorPosition.End,
                spacingBetweenTooltipAndAnchor = 8.dp
            ),
            tooltip = {
                PlainTooltip {
                    Text(label)
                }
            },
            state = rememberTooltipState()
        ) {
            itemContent()
        }
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    navViewModel: NavViewModel,
    extractorViewModel: ExtractorViewModel,
    snackbarHostState: SnackbarHostState,
    onNavigateToSettings: () -> Unit
) {
    NavHost(navController, startDestination = Screen.ExtractorScreen.route) {
        composable(route = Screen.SettingsScreen.route) {
            LaunchedEffect(Unit) {
                navViewModel.sendIntent(NavIntent.SetCurrentScreen(Screen.SettingsScreen))
            }
            SettingsScreen(
                snackbarHostState = snackbarHostState
            )
        }
        composable(route = Screen.HistoryScreen.route) {
            LaunchedEffect(Unit) {
                navViewModel.sendIntent(NavIntent.SetCurrentScreen(Screen.HistoryScreen))
            }
            HistoryScreen(
                snackbarHostState = snackbarHostState,
                extractorViewModel = extractorViewModel
            )
        }
        composable(route = Screen.ExtractorScreen.route) {
            LaunchedEffect(Unit) {
                navViewModel.sendIntent(NavIntent.SetCurrentScreen(Screen.ExtractorScreen))
            }
            ExtractorScreen(
                snackbarHostState = snackbarHostState,
                extractorViewModel = extractorViewModel,
                onNavigateToSettings = onNavigateToSettings
            )
        }
    }
}

@Composable
fun DefaultBottomNavigation(navController: NavHostController) {
    NavigationBar {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        val extractorLabel = stringResource(Res.string.extractor_label)
        val historyLabel = stringResource(Res.string.history_label)
        val settingsLabel = stringResource(Res.string.settings_label)

        bottomNavigationItems.forEach { bottomNavigationItem ->
            val selected = currentRoute == bottomNavigationItem.route
            val label = when (bottomNavigationItem.route) {
                Screen.ExtractorScreen.route -> extractorLabel
                Screen.HistoryScreen.route -> historyLabel
                Screen.SettingsScreen.route -> settingsLabel
                else -> bottomNavigationItem.label
            }

            NavigationBarItem(
                label = { Text(text = label) },
                icon = {
                    Icon(
                        imageVector = if (selected) bottomNavigationItem.icon else bottomNavigationItem.unselectedIcon,
                        contentDescription = label
                    )
                },
                selected = selected,
                onClick = {
                    navController.navigate(bottomNavigationItem.route) {
                        popUpTo(navController.graph.startDestinationId) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}

@Preview
@Composable
private fun DesktopSidebarExpandedPreview() {
    AabToApkTheme {
        DesktopSidebar(
            currentRoute = Screen.ExtractorScreen.route,
            expanded = true,
            onExpandedChange = {},
            onNavigateToRoute = {}
        )
    }
}

@Preview
@Composable
private fun DesktopSidebarCollapsedPreview() {
    AabToApkTheme {
        DesktopSidebar(
            currentRoute = Screen.HistoryScreen.route,
            expanded = false,
            onExpandedChange = {},
            onNavigateToRoute = {}
        )
    }
}

@Preview
@Composable
private fun DesktopSidebarItemPreview() {
    AabToApkTheme {
        DesktopSidebarItem(
            label = "Extractor",
            icon = Icons.Rounded.Unarchive,
            selected = true,
            expanded = true,
            onClick = {}
        )
    }
}
