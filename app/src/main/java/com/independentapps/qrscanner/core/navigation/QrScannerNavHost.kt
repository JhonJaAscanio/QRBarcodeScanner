package com.independentapps.qrscanner.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.independentapps.qrscanner.feature.favorites.FavoritesScreen
import com.independentapps.qrscanner.feature.generator.GeneratorScreen
import com.independentapps.qrscanner.feature.history.HistoryScreen
import com.independentapps.qrscanner.feature.result.ResultScreen
import com.independentapps.qrscanner.feature.scanner.ScannerScreen
import com.independentapps.qrscanner.feature.settings.SettingsScreen

enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    SCANNER("scanner", "Escanear", Icons.Outlined.QrCodeScanner),
    GENERATOR("generator", "Crear QR", Icons.Outlined.QrCode2),
    HISTORY("history", "Historial", Icons.Outlined.History),
    FAVORITES("favorites", "Favoritos", Icons.Outlined.StarOutline),
    SETTINGS("settings", "Ajustes", Icons.Outlined.Settings)
}

private object AppRoutes {
    const val RESULT_PATTERN = "result/{recordId}"
    fun resultRoute(recordId: Long): String = "result/$recordId"
}

@Composable
fun QrScannerAppRoot() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = TopLevelDestination.entries.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }

    fun navigateToTab(destination: TopLevelDestination) {
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { dest ->
                        val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(dest) },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label, maxLines = 1) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.SCANNER.route,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            composable(TopLevelDestination.SCANNER.route) {
                ScannerScreen(
                    onOpenSavedResult = { id ->
                        navController.navigate(AppRoutes.resultRoute(id))
                    },
                    onOpenTransientResult = {
                        navController.navigate(AppRoutes.resultRoute(-1L))
                    },
                    onNavigateToGenerator = {
                        navigateToTab(TopLevelDestination.GENERATOR)
                    }
                )
            }

            composable(TopLevelDestination.GENERATOR.route) {
                GeneratorScreen()
            }

            composable(TopLevelDestination.HISTORY.route) {
                HistoryScreen(
                    onOpenRecord = { id ->
                        navController.navigate(AppRoutes.resultRoute(id))
                    },
                    onNavigateToScanner = {
                        navigateToTab(TopLevelDestination.SCANNER)
                    }
                )
            }

            composable(TopLevelDestination.FAVORITES.route) {
                FavoritesScreen(
                    onOpenRecord = { id ->
                        navController.navigate(AppRoutes.resultRoute(id))
                    }
                )
            }

            composable(TopLevelDestination.SETTINGS.route) {
                SettingsScreen()
            }

            composable(
                route = AppRoutes.RESULT_PATTERN,
                arguments = listOf(
                    navArgument("recordId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) {
                ResultScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
