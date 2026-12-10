# Informe Técnico de Arquitectura e Implementación: Pantalla Dashboard (HU-04) en SoberFlow

Para dotar a **SoberFlow** de un panel centralizado de métricas globales de sobriedad y ahorro económico acumulado, la Historia de Usuario **HU-04** implementa la pantalla **Dashboard**. Esta vista agrega de forma reactiva la información de múltiples repositorios locales en tiempo real, garantizando un flujo unidireccional de datos (UDF), consumo eficiente de recursos y pleno cumplimiento de los estándares de accesibilidad Android WCAG 2.1 AA.

El presente documento detalla el diseño técnico, la reactividad basada en Kotlin Coroutines y Flow, el modelado de estado inmutable y la integración de la vista en la arquitectura de navegación de la aplicación.

## 1. Fundamentos de Arquitectura e Integración de Datos

La pantalla Dashboard actúa como la vista analítica consolidada de SoberFlow. En lugar de almacenar totales agregados en la base de datos de manera redundante, el sistema aplica una estrategia de computación en memoria sobre los datos primarios:

* **Agregación Reactiva Multifuente**: Combina en tiempo real las emisiones de `CounterRepository` (contadores de hábitos activos), `RelapseRepository` (historial de recaídas) y `UserPreferencesRepository` (configuración de divisa y preferencias de usuario).
* **Actualización Temporal a 1 Hz**: Integra un flujo emisor periódico (`tickerFlow`) que emite señales cada segundo para actualizar los cálculos de tiempo transcurrido (días, horas y minutos) sin necesidad de reconsultar la base de datos Room.
* **Patrón UDF (Unidirectional Data Flow)**: El ViewModel expone un único `StateFlow<DashboardUiState>` inmutable que la vista `DashboardScreen` consume de manera puramente declarativa.

## 2. Modelo de Estado Inmutable (`DashboardUiState`)

El estado de la interfaz se define mediante una clase de datos inmutable que encapsula los cuatro indicadores principales requeridos por la especificación:

```kotlin
package com.example.soberflow.ui.screens.dashboard

data class DashboardUiState(
    val totalSobrietyDays: Int = 0,
    val totalSavingsFormatted: String = "€0,00",
    val totalRecoveredHours: Int = 0,
    val totalRelapses: Int = 0,
    val isLoading: Boolean = false
)
```

| Propiedad | Tipo | Descripción y Propósito |
| :--- | :--- | :--- |
| `totalSobrietyDays` | `Int` | Suma acumulada de días completos de sobriedad a través de todos los contadores activos. |
| `totalSavingsFormatted` | `String` | Monto acumulado de dinero ahorrado formateado con la divisa activa (`€`, `$`, `£`). |
| `totalRecoveredHours` | `Int` | Horas de vida recuperadas derivadas de los minutos ahorrados acumulados. |
| `totalRelapses` | `Int` | Cantidad total de eventos de recaída registrados en la aplicación. |
| `isLoading` | `Boolean` | Flag indicador del proceso de carga inicial desde Room y DataStore. |

## 3. Lógica de Negocio y Gestión de Recursos (`DashboardViewModel`)

El `DashboardViewModel` coordina la combinación de flujos mediante el operador `combine` de Kotlin Flow. La conversión de datos utiliza la clase de caso de uso `CalculateSobrietyStatsUseCase` para procesar la métrica de cada contador individual con respecto a la marca temporal actual:

```kotlin
class DashboardViewModel(
    counterRepository: CounterRepository,
    relapseRepository: RelapseRepository,
    userPreferencesRepository: UserPreferencesRepository,
    private val calculateSobrietyStatsUseCase: CalculateSobrietyStatsUseCase = CalculateSobrietyStatsUseCase()
) : ViewModel() {

    private val tickerFlow = flow {
        emit(System.currentTimeMillis())
        while (currentCoroutineContext().isActive) {
            delay(1000)
            emit(System.currentTimeMillis())
        }
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        counterRepository.getAllCounters(),
        relapseRepository.getAllRelapses(),
        userPreferencesRepository.userPreferencesFlow,
        tickerFlow
    ) { counters, relapses, userPreferences, currentTimeMillis ->
        var totalDays = 0L
        var totalMoneySaved = 0.0
        var totalMinutesSaved = 0L

        for (counter in counters) {
            val stats = calculateSobrietyStatsUseCase(counter, currentTimeMillis)
            totalDays += stats.timeElapsed.days
            totalMoneySaved += stats.totalMoneySaved
            totalMinutesSaved += stats.totalMinutesSaved
        }

        val currencySymbol = userPreferences.currency.symbol
        val formattedSavings = String.format(Locale.getDefault(), "%s%.2f", currencySymbol, totalMoneySaved)
        val totalHours = (totalMinutesSaved / 60).toInt()

        DashboardUiState(
            totalSobrietyDays = totalDays.toInt(),
            totalSavingsFormatted = formattedSavings,
            totalRecoveredHours = totalHours,
            totalRelapses = relapses.size,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState(isLoading = true)
    )
}
```

### Optimización de Recursos
Gracias al uso de `SharingStarted.WhileSubscribed(5000)`, el flujo se detiene automáticamente transcurridos 5 segundos de inactividad cuando la pantalla pasa a segundo plano o el usuario navega a otra sección, conservando ciclos de CPU y batería.

## 4. Diseño de Interfaz y Accesibilidad (`DashboardScreen`)

La interfaz está implementada con componentes de **Material 3** organizados en un `LazyColumn` adaptable. El diseño jerárquico destaca la métrica principal mediante una tarjeta tipo *Hero* y agrupa los indicadores secundarios en un sistema de rejilla equilibrado.

```kotlin
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    modifier: Modifier = Modifier
) {
    if (uiState.isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = EmeraldAccent)
        }
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Dashboard de Sobriedad",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                HeroSobrietyDaysCard(days = uiState.totalSobrietyDays)
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Ahorro Total",
                        value = uiState.totalSavingsFormatted,
                        icon = Icons.Default.AttachMoney,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Tiempo Ganado",
                        value = "${uiState.totalRecoveredHours}h",
                        icon = Icons.Default.AccessTime,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                MetricCard(
                    title = "Historial de Recaídas",
                    value = "${uiState.totalRelapses} registradas",
                    icon = Icons.Default.History,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
```

### Accesibilidad (WCAG 2.1 AA)
1. **Agrupación Semántica**: Cada tarjeta utiliza `Modifier.semantics(mergeDescendants = true)` para que los lectores de pantalla (TalkBack) lean el título y el valor como una única unidad coherente.
2. **Descripciones Explícitas**: Los iconos incorporan `contentDescription` explicativos.
3. **Áreas de Foco Adecuadas**: Todas las tarjetas cumplen el tamaño mínimo de interacción de 48dp.

## 5. Integración en el Grafo de Navegación (`AppNavigation.kt`)

`AppNavigation` conecta la ruta `Screen.Dashboard.route` recolectando el estado con `collectAsState()` y pasándolo a la pantalla *stateless*:

```kotlin
composable(Screen.Dashboard.route) {
    val dashboardUiState by dashboardViewModel.uiState.collectAsState()
    DashboardScreen(uiState = dashboardUiState)
}
```

## 6. Resumen de Componentes Creados y Modificados

| Componente | Capa / Paquete | Responsabilidad |
| :--- | :--- | :--- |
| `DashboardUiState.kt` | `ui.screens.dashboard` | Data class inmutable con los datos analíticos del Dashboard. |
| `DashboardViewModel.kt` | `ui.screens.dashboard` | ViewModel reactivo que combina los repositorios y expone el estado. |
| `DashboardScreen.kt` | `ui.screens.dashboard` | Composable stateless con diseño Material 3 y reglas de accesibilidad. |
| `RelapseRepository.kt` | `domain.repository` | Añade el método `getAllRelapses(): Flow<List<Relapse>>`. |
| `RelapseDao.kt` | `data.local.dao` | Consulta SQL para recuperar la totalidad de las recaídas. |
| `AppNavigation.kt` | `ui.navigation` | Enrutamiento de la pantalla dentro del grafo de navegación. |
