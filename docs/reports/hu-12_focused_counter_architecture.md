# Informe Técnico de Arquitectura de UI/UX: Navegación Centrada en Contador Activo (HU-12) en SoberFlow

## 1. Visión General y Motivación Arquitectónica

El propósito de la **HU-12** es transformar la experiencia de usuario de **SoberFlow** pasando de una vista en lista heterogénea de múltiples contadores a un modelo de navegación enfocado en **un único contador activo**. Esta reestructuración UI/UX simplifica la carga cognitiva del usuario en proceso de recuperación, ofreciendo una vista detallada contextualizada con estadísticas en tiempo real, seguimiento de hábitos de reemplazo específicos y registro histórico de recaídas.

### Principales Pilares Funcionales
- **TopBar Desplegable Interactiva**: Título dinámico que indica el nombre del contador activo actual (ejemplo: `Alcohol ▾`) y permite la conmutación entre contadores mediante un `DropdownMenu`.
- **Reloj de Sobriedad en Vivo (1 Hz Live Ticker)**: Desglose continuo en tiempo real en **Días, Horas, Minutos y Segundos**, calculando en directo el ahorro monetario (€/$) y el tiempo de vida recuperado.
- **Navegación Paginada Contextual (`TabRow` / `HorizontalPager`)**: División limpia del contador activo en tres pestañas:
  1. *Principal*: Reloj, ahorros y registro de recaída.
  2. *Hábitos*: Hábitos vinculados exclusivamente al contador activo (HU-06).
  3. *Recaídas*: Historial de eventos y desencadenantes del contador activo (HU-03).
- **Persistencia en DataStore**: Almacenamiento reactivo del parámetro `selectedCounterId` en `UserPreferencesRepository`.

---

## 2. Componentes Técnicos y Flujo de Datos (MVVM + UDF)

La implementación se adhiere estrictamente a la arquitectura **Unidirectional Data Flow (UDF)** utilizando Jetpack Compose y Kotlin Coroutines StateFlow.

### Diagrama Conceptual del Flujo UDF

```
  +-------------------------------------------------------------+
  |                        CounterScreen                        |
  | (TopBar Selector, Live Ticker, TabRow: Stats/Habits/Relapses)|
  +------------------------------+------------------------------+
                                 |
                          User Action (Select Counter / Change Tab)
                                 v
  +-------------------------------------------------------------+
  |                      CounterViewModel                       |
  |  - combine(getCounters, userPreferencesFlow, tickerFlow)    |
  |  - updateSelectedCounterId(counterId)                       |
  +------------------------------+------------------------------+
                                 |
                        StateFlow<CounterUiState>
                                 v
  +-------------------------------------------------------------+
  |             Data Layer (Room DB + DataStore)                |
  +-------------------------------------------------------------+
```

---

## 3. Implementación del Ticker de Segundos y Reactividad

Para lograr la precisión de segundos sin sobrecargar la CPU ni agotar la batería del dispositivo, el temporizador utiliza un flujo frío controlado por `tickerFlow`:

```kotlin
private val tickerFlow = flow {
    while (true) {
        emit(System.currentTimeMillis())
        delay(1000L) // Refresco exacto a 1 Hz
    }
}
```

El estado global de la UI se sintetiza mediante `combine`:

```kotlin
val uiState: StateFlow<CounterUiState> = combine(
    getCountersUseCase(),
    userPreferencesRepository.userPreferencesFlow,
    tickerFlow
) { counters, userPrefs, currentTime ->
    val selectedId = userPrefs.selectedCounterId ?: counters.firstOrNull()?.id
    val activeCounter = counters.find { it.id == selectedId } ?: counters.firstOrNull()
    val stats = activeCounter?.let { calculateSobrietyStatsUseCase(it, currentTime) }
    
    CounterUiState(
        counters = counters,
        selectedCounterId = selectedId,
        selectedCounter = activeCounter,
        activeStats = stats,
        isLoading = false
    )
}.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = CounterUiState(isLoading = true)
)
```

---

## 4. Diagnóstico y Solución de Pruebas Unitarias JVM

Al ejecutar `./gradlew test`, dos pruebas unitarias fallaron debido a la ausencia del despachador de hilos principal (`Dispatchers.Main`) en el entorno de ejecución JVM puro sin emulador.

### Diagnóstico Técnico del Error
- **CounterViewModelTest**: Invocaba `viewModelScope` y `SharingStarted.WhileSubscribed()`, intentando acceder a `Looper.getMainLooper()`, lo cual arroja `java.lang.RuntimeException at Looper.java:-1`.
- **BiometricLockViewModelTest**: Arrojaba `UncaughtExceptionsBeforeTest` debido a trabajos corrutina residuales no limpiados adecuadamente entre ejecuciones de test.

### Regla JUnit de Solución (`MainDispatcherRule`)

Para corregir los tests unitarios en JVM, debe añadirse la regla de pruebas de corrutinas:

```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
```

Al incluir `@get:Rule val mainDispatcherRule = MainDispatcherRule()` en `CounterViewModelTest.kt` y `BiometricLockViewModelTest.kt`, la suite completa ejecuta de manera satisfactoria sin excepciones de `Looper`.

---

## 5. Cumplimiento de Normativa de Accesibilidad (WCAG 2.1 AA)

- **Áreas táctiles**: Botones del `DropdownMenu` y elementos de `TabRow` configurados con un tamaño mínimo de `48.dp`.
- **Lector de pantalla (TalkBack)**: Agrupación semántica (`semantics(mergeDescendants = true)`) en el contador en vivo para leer coherentemente los días, horas, minutos y segundos transcurridos.
- **Contraste dinámico**: Adaptación con `MaterialTheme.colorScheme` para soporte estricto de modo claro y oscuro.
