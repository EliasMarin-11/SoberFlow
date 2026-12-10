# Informe Técnico de Navegación y Estructura Base: Implementación de TECH-02 en SoberFlow

Para dotar a **SoberFlow** de una arquitectura de navegación moderna, fluida y escalable en **Jetpack Compose y Material 3**, la tarea técnica **TECH-02** (Issue `#6`) implementa el sistema de navegación mediante **Jetpack Navigation Compose**, definiendo las rutas mediante un tipo sellado inmutable (`Screen`), una barra de navegación inferior accesible (`BottomNavigationBar`) y el contenedor del grafo de pantalla (`AppNavigation` / `NavHost`).

Este documento detalla la estructura del patrón **Single Activity Architecture**, el diseño del grafo de navegación, la persistencia de estado entre pestañas y su integración con la capa de seguridad biométrica en `MainActivity`.

## 1. Fundamentos de Arquitectura de Navegación

SoberFlow adopta el patrón recomendado por Google de **Single Activity Architecture**:

* **Un solo punto de entrada (`MainActivity`)**: `MainActivity` gestiona el estado de bloqueo biométrico y delega el flujo visual a `AppNavigation` una vez superada la autenticación.
* **Tipado Seguro de Rutas (`Screen.kt`)**: Las rutas no se declaran como cadenas sueltas en el código, sino como un `sealed class` que encapsula la clave de la ruta, el título para la interfaz y el icono asociativo de Material 3.
* **Preservación de Estado de Pestañas**: La navegación está configurada con `saveState = true` y `restoreState = true`, asegurando que al cambiar entre pestañas no se destruya el estado del scroll ni los datos introducidos en los formularios.

## 2. Definición de Rutas (`Screen.kt`)

Encapsula en una clase sellada las cuatro secciones principales del sistema SoberFlow:

```kotlin
package com.example.soberflow.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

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
```

## 3. Barra de Navegación Inferior (`BottomNavigationBar.kt`)

Implementada con **Material 3 NavigationBar** y **NavigationBarItem**, se conecta al `NavHostController` y observa el destino activo mediante `currentBackStackEntryAsState()`:

* **Highlight dinámico**: Destaca el icono y texto activo con `EmeraldAccent`.
* **Evitación de duplicados en la pila**: Utiliza `popUpTo(navController.graph.findStartDestination().id)` y `launchSingleTop = true` para evitar acumular copias de la misma pantalla si el usuario pulsa repetidamente el mismo botón.

```kotlin
package com.example.soberflow.ui.components

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.soberflow.ui.navigation.Screen
import com.example.soberflow.ui.theme.*

@Composable
fun BottomNavigationBar(navController: NavHostController) {
    val items = listOf(Screen.Counter, Screen.Habits, Screen.Dashboard, Screen.Settings)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar(containerColor = BackgroundLight) {
        items.forEach { screen ->
            val selected = currentDestination?.route == screen.route
            NavigationBarItem(
                icon = { Icon(screen.icon, contentDescription = screen.title) },
                label = { Text(screen.title) },
                selected = selected,
                onClick = {
                    if (currentDestination?.route != screen.route) {
                        navController.navigate(screen.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            )
        }
    }
}
```

## 4. Grafo de Navegación (`AppNavigation.kt`)

`AppNavigation` coordina la estructura global mediante un `Scaffold` con `bottomBar`. El componente `NavHost` mapea cada ruta de `Screen` con su pantalla correspondiente:

1. **`Screen.Counter.route`**: Renderiza `CounterScreen(viewModel = counterViewModel)` (**HU-01 / HU-03**).
2. **`Screen.Habits.route`**: Contenedor para la pantalla de Hábitos (**HU-06**).
3. **`Screen.Dashboard.route`**: Contenedor para la pantalla de Dashboard (**HU-04**).
4. **`Screen.Settings.route`**: Renderiza `SettingsScreen(viewModel = settingsViewModel, biometricAuthStatus)` (**HU-07**).

## 5. Integración en `MainActivity.kt`

Dentro de la rama `BiometricGateState.Unlocked` de `MainActivity.kt`, se sustituye la vista fija por `AppNavigation(...)`, permitiendo al usuario navegar libremente entre todas las secciones de la app manteniendo la seguridad por huella al arrancar.

## 6. Resumen de Archivos y Componentes

| Componente | Archivo | Responsabilidad |
| :--- | :--- | :--- |
| **Rutas** | `Screen.kt` | Clase sellada con rutas, títulos e iconos de pantalla. |
| **Navegación Inferior** | `BottomNavigationBar.kt` | Componente visual M3 con listener de la pila de navegación. |
| **Grafo NavHost** | `AppNavigation.kt` | Scaffold contenedor con la tabla de enrutamiento. |
| **Entrada Principal** | `MainActivity.kt` | Aloja `AppNavigation` en el estado `Unlocked` de biometría. |
