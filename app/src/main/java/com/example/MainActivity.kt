package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.TradifyViewModel
import com.example.ui.components.AppBottomNavigation
import com.example.ui.components.NavTabItem
import com.example.ui.motion.TradifyMotion
import com.example.ui.navigation.TradifyRoutes
import com.example.ui.screens.AddEditTradeScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ScreenshotGalleryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StrategyManagerScreen
import com.example.ui.screens.TradeDetailsScreen
import com.example.ui.theme.TRADIFYTheme
import com.example.ui.theme.TradifyTheme

private val mainTabs = listOf(
    NavTabItem(TradifyRoutes.DASHBOARD, "Dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    NavTabItem(TradifyRoutes.ADD, "Add", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, "nav_add"),
    NavTabItem(TradifyRoutes.CALENDAR, "Calendar", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
    NavTabItem(TradifyRoutes.ANALYTICS, "Analytics", Icons.Filled.Analytics, Icons.Outlined.Analytics, "nav_analytics"),
    NavTabItem(TradifyRoutes.HISTORY, "History", Icons.Filled.History, Icons.Outlined.History, "nav_history")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as TradifyApplication).container
        setContent {
            val viewModel: TradifyViewModel = viewModel(factory = TradifyViewModel.Factory(container))
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()

            TRADIFYTheme(darkTheme = prefs.darkMode) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    TradifyAppShell(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun TradifyAppShell(viewModel: TradifyViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: TradifyRoutes.DASHBOARD
    val baseRoute = currentRoute.substringBefore("?")

    val snackbarHostState = remember { SnackbarHostState() }
    val banner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val ext = TradifyTheme.colors

    LaunchedEffect(banner) {
        val current = banner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(current.second)
        viewModel.clearStatusBanner()
    }

    val showTopLevelNav = baseRoute in setOf(
        TradifyRoutes.DASHBOARD,
        TradifyRoutes.ADD,
        TradifyRoutes.CALENDAR,
        TradifyRoutes.ANALYTICS,
        TradifyRoutes.HISTORY
    )

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = route != TradifyRoutes.ADD
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    val isError = banner?.first == true
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(10.dp),
                        containerColor = if (isError) ext.lossContainer else ext.cardElevated,
                        contentColor = if (isError) ext.loss else MaterialTheme.colorScheme.onBackground
                    )
                }
            },
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    AppBottomNavigation(
                        tabs = mainTabs,
                        selectedRoute = baseRoute,
                        onSelect = ::navigateToTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = baseRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ext.profit,
                                    selectedTextColor = ext.profit,
                                    indicatorColor = ext.profitContainer,
                                    unselectedIconColor = ext.mutedText,
                                    unselectedTextColor = ext.mutedText
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    TradifyNavHost(
                        navController = navController,
                        viewModel = viewModel,
                        onNavigateTab = ::navigateToTab,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 960.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TradifyNavHost(
    navController: NavHostController,
    viewModel: TradifyViewModel,
    onNavigateTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val reduced = TradifyTheme.reducedMotion

    NavHost(
        navController = navController,
        startDestination = TradifyRoutes.DASHBOARD,
        enterTransition = { TradifyMotion.screenEnter(reduced) },
        exitTransition = { TradifyMotion.screenExit(reduced) },
        popEnterTransition = { TradifyMotion.screenPopEnter(reduced) },
        popExitTransition = { TradifyMotion.screenPopExit(reduced) },
        modifier = modifier
    ) {
        composable(TradifyRoutes.DASHBOARD) {
            DashboardScreen(
                viewModel = viewModel,
                onAddTrade = { navController.navigate(TradifyRoutes.addRoute()) },
                onOpenTradeDetails = { id -> navController.navigate(TradifyRoutes.tradeDetailsRoute(id)) },
                onOpenStrategies = { navController.navigate(TradifyRoutes.STRATEGIES) },
                onOpenGallery = { navController.navigate(TradifyRoutes.GALLERY) },
                onOpenSettings = { navController.navigate(TradifyRoutes.SETTINGS) }
            )
        }

        composable(
            route = TradifyRoutes.ADD_PATTERN,
            arguments = listOf(
                navArgument("tradeId") { type = NavType.LongType; defaultValue = -1L },
                navArgument("presetDate") { type = NavType.LongType; defaultValue = -1L }
            )
        ) { entry ->
            val tradeIdArg = entry.arguments?.getLong("tradeId") ?: -1L
            val presetDateArg = entry.arguments?.getLong("presetDate") ?: -1L
            AddEditTradeScreen(
                viewModel = viewModel,
                editingTradeId = tradeIdArg.takeIf { it > 0L },
                presetDateEpochDay = presetDateArg.takeIf { it > 0L },
                onSaved = {
                    if (tradeIdArg > 0L) navController.popBackStack()
                    else onNavigateTab(TradifyRoutes.DASHBOARD)
                },
                onBack = if (navController.previousBackStackEntry != null) {
                    { navController.popBackStack() }
                } else null
            )
        }

        composable(TradifyRoutes.CALENDAR) {
            CalendarScreen(
                viewModel = viewModel,
                onOpenTradeDetails = { id -> navController.navigate(TradifyRoutes.tradeDetailsRoute(id)) },
                onAddTradeForDate = { epoch -> navController.navigate(TradifyRoutes.addRoute(presetDate = epoch)) }
            )
        }

        composable(TradifyRoutes.ANALYTICS) {
            AnalyticsScreen(viewModel = viewModel)
        }

        composable(TradifyRoutes.HISTORY) {
            HistoryScreen(
                viewModel = viewModel,
                onOpenTradeDetails = { id -> navController.navigate(TradifyRoutes.tradeDetailsRoute(id)) }
            )
        }

        composable(TradifyRoutes.STRATEGIES) {
            StrategyManagerScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(TradifyRoutes.GALLERY) {
            ScreenshotGalleryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenTradeDetails = { id -> navController.navigate(TradifyRoutes.tradeDetailsRoute(id)) }
            )
        }

        composable(TradifyRoutes.SETTINGS) {
            SettingsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenStrategies = { navController.navigate(TradifyRoutes.STRATEGIES) },
                onOpenGallery = { navController.navigate(TradifyRoutes.GALLERY) },
                onOpenBackup = { navController.navigate(TradifyRoutes.BACKUP) }
            )
        }

        composable(TradifyRoutes.BACKUP) {
            BackupRestoreScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = TradifyRoutes.TRADE_DETAILS_PATTERN,
            arguments = listOf(navArgument("tradeId") { type = NavType.LongType })
        ) { entry ->
            val tradeId = entry.arguments?.getLong("tradeId") ?: return@composable
            TradeDetailsScreen(
                tradeId = tradeId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onEdit = { id -> navController.navigate(TradifyRoutes.addRoute(tradeId = id)) }
            )
        }
    }
}
