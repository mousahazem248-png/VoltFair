package com.voltfair.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.voltfair.app.data.repository.VoltFairRepository
import com.voltfair.app.ui.localization.LocalAppStrings
import com.voltfair.app.ui.screens.calculator.CalculatorScreen
import com.voltfair.app.ui.screens.calculator.CalculatorViewModel
import com.voltfair.app.ui.screens.calibration.CalibrationScreen
import com.voltfair.app.ui.screens.calibration.CalibrationViewModel
import com.voltfair.app.ui.screens.history.HistorySettingsScreen
import com.voltfair.app.ui.screens.history.HistorySettingsViewModel
import com.voltfair.app.ui.screens.splitter.SplitterScreen
import com.voltfair.app.ui.screens.splitter.SplitterViewModel
import com.voltfair.app.ui.theme.Cyan500
import com.voltfair.app.ui.theme.Cyan900
import com.voltfair.app.ui.theme.Slate100
import com.voltfair.app.ui.theme.Slate400
import com.voltfair.app.ui.theme.Slate900
import com.voltfair.app.ui.theme.Slate950
import com.voltfair.app.ui.theme.VoltFairTheme

private enum class VoltFairRoute(val route: String, val icon: ImageVector) {
    CALCULATOR("calculator", Icons.Default.Calculate),
    SPLITTER("splitter", Icons.Default.Group),
    CALIBRATION("calibration", Icons.Default.Speed),
    HISTORY("history", Icons.Default.History)
}

@Composable
fun VoltFairApp(repository: VoltFairRepository) {
    val prefs by repository.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = com.voltfair.app.data.preferences.UserPreferences()
    )

    VoltFairTheme(languageCode = prefs.languageCode) {
        val navController = rememberNavController()
        val strings = LocalAppStrings.current
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        val factory = VoltFairViewModelFactory(repository)
        val calcVm: CalculatorViewModel = viewModel(factory = factory)
        val splitVm: SplitterViewModel = viewModel(factory = factory)
        val calibVm: CalibrationViewModel = viewModel(factory = factory)
        val historyVm: HistorySettingsViewModel = viewModel(factory = factory)

        Scaffold(
            containerColor = Slate950,
            bottomBar = {
                NavigationBar(containerColor = Slate900) {
                    VoltFairRoute.entries.forEach { tab ->
                        val label = when (tab) {
                            VoltFairRoute.CALCULATOR -> strings.tabCalculator
                            VoltFairRoute.SPLITTER -> strings.tabSplitter
                            VoltFairRoute.CALIBRATION -> strings.tabCalibration
                            VoltFairRoute.HISTORY -> strings.tabHistorySettings
                        }
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Cyan500,
                                selectedTextColor = Cyan500,
                                indicatorColor = Cyan900.copy(alpha = 0.45f),
                                unselectedIconColor = Slate400,
                                unselectedTextColor = Slate400
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = VoltFairRoute.CALCULATOR.route
            ) {
                composable(VoltFairRoute.CALCULATOR.route) {
                    CalculatorScreen(viewModel = calcVm, contentPadding = innerPadding)
                }
                composable(VoltFairRoute.SPLITTER.route) {
                    SplitterScreen(viewModel = splitVm, contentPadding = innerPadding)
                }
                composable(VoltFairRoute.CALIBRATION.route) {
                    CalibrationScreen(viewModel = calibVm, contentPadding = innerPadding)
                }
                composable(VoltFairRoute.HISTORY.route) {
                    HistorySettingsScreen(viewModel = historyVm, contentPadding = innerPadding)
                }
            }
        }
    }
}

private class VoltFairViewModelFactory(
    private val repository: VoltFairRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(CalculatorViewModel::class.java) -> CalculatorViewModel(repository) as T
            modelClass.isAssignableFrom(SplitterViewModel::class.java) -> SplitterViewModel(repository) as T
            modelClass.isAssignableFrom(CalibrationViewModel::class.java) -> CalibrationViewModel(repository) as T
            modelClass.isAssignableFrom(HistorySettingsViewModel::class.java) -> HistorySettingsViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
