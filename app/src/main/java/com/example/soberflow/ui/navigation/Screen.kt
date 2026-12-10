package com.example.soberflow.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Rutas de navegación de la aplicación SoberFlow.
 */
sealed class Screen(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    object Counter : Screen("counter_screen", "Contadores", Icons.Default.CheckCircle)
    object Habits : Screen("habits_screen", "Hábitos", Icons.Default.DateRange)
    object Dashboard : Screen("dashboard_screen", "Dashboard", Icons.Default.BarChart)
    object Settings : Screen("settings_screen", "Ajustes", Icons.Default.Settings)
}
