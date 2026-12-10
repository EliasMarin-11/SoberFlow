package com.example.soberflow.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.soberflow.security.BiometricAuthStatus
import com.example.soberflow.ui.components.BottomNavigationBar
import com.example.soberflow.ui.screens.counter.CounterScreen
import com.example.soberflow.ui.screens.counter.CounterViewModel
import com.example.soberflow.ui.screens.dashboard.DashboardScreen
import com.example.soberflow.ui.screens.dashboard.DashboardViewModel
import com.example.soberflow.ui.screens.settings.SettingsScreen
import com.example.soberflow.ui.screens.settings.SettingsViewModel

/**
 * Contenedor principal de navegación de SoberFlow con BottomNavigationBar y NavHost.
 * Ajustado a la firma stateless de SettingsScreen (HU-07).
 */
@Composable
fun AppNavigation(
    counterViewModel: CounterViewModel,
    dashboardViewModel: DashboardViewModel,
    settingsViewModel: SettingsViewModel,
    biometricAuthStatus: BiometricAuthStatus,
    navController: NavHostController = rememberNavController()
) {
    Scaffold(
        bottomBar = {
            BottomNavigationBar(navController = navController)
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Counter.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Counter.route) {
                CounterScreen(
                    viewModel = counterViewModel,
                    onNavigateToSettings = {
                        navController.navigate(Screen.Settings.route)
                    }
                )
            }

            composable(Screen.Habits.route) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Pantalla de Hábitos (HU-06)")
                }
            }

            composable(Screen.Dashboard.route) {
                // Observa el estado reactivo del ViewModel de Dashboard (HU-04)
                val dashboardUiState by dashboardViewModel.uiState.collectAsState()

                // Conecta el componente stateless DashboardScreen con el uiState
                DashboardScreen(uiState = dashboardUiState)
            }

            composable(Screen.Settings.route) {
                // Observa el estado reactivo del ViewModel de Ajustes
                val settingsUiState by settingsViewModel.uiState.collectAsState()

                // Conecta el componente stateless SettingsScreen con sus callbacks
                SettingsScreen(
                    uiState = settingsUiState,
                    biometricStatus = biometricAuthStatus,
                    onCurrencySelected = { currency ->
                        settingsViewModel.onCurrencySelected(currency)
                    },
                    onBiometricToggled = { enabled, status -> settingsViewModel.onBiometricToggled(enabled, status) },
                    onNotificationTimeSelected = { hour, minute ->
                        settingsViewModel.onNotificationTimeSelected(hour, minute)
                    },
                    onStatusMessageShown = {
                        settingsViewModel.onStatusMessageShown()
                    }
                )
            }
        }
    }
}