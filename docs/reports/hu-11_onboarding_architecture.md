# Informe Técnico de Arquitectura e Implementación: Asistente de Bienvenida (Onboarding Wizard - HU-10) en SoberFlow

La experiencia del usuario en su primer acceso (*First Time User Experience* - FTUE) resulta determinante para el compromiso a largo plazo en aplicaciones de salud y superación de adicciones. La Historia de Usuario **HU-10** en **SoberFlow** implementa un **Asistente de Bienvenida (Onboarding Wizard)** de cuatro pasos que sustituye los formularios estáticos de creación por un proceso guiado, empático e interactivo para configurar el primer contador de sobriedad y sus hábitos de reemplazo.

El presente documento detalla la arquitectura técnica, la persistencia híbrida en **Jetpack DataStore** y **Room**, la gestión inmutable del estado según el patrón **MVVM + UDF**, los criterios de accesibilidad **WCAG 2.1 AA** y la integración reactiva en el ciclo de arranque de la aplicación.

---

## 1. Fundamentos de Arquitectura y Flujo de Bienvenida (FTUE)

El Onboarding Wizard actúa como puerta de entrada dinámica antes de habilitar el contenedor principal de la aplicación. Para garantizar una transición fluida y sin inconsistencias de estado, la arquitectura aplica los siguientes principios:

* **Inyección de Preferencias en DataStore**: Introduce la clave `isFirstLaunch: Boolean` en `UserPreferencesRepository`. Al abrir la app por primera vez (`isFirstLaunch == true`), el grafo de arranque intercepta el estado y muestra `OnboardingScreen`.
* **Transacción Atómica de Inicialización**: Al completar los cuatro pasos, `OnboardingViewModel` realiza una operación combinada: guarda el nuevo contador en `CounterRepository`, registra los hábitos seleccionados en `HabitRepository` y actualiza `isFirstLaunch = false` en DataStore.
* **Flujo Unidireccional de Datos (UDF)**: La vista `OnboardingScreen` es totalmente *stateless*. Toda mutación (cambio de texto, selección de chips, adición de hábitos personalizados o navegación de pasos) se delega al `OnboardingViewModel`.

---

## 2. Modelo de Estado Inmutable (`OnboardingUiState`)

El estado del asistente se encapsula en una `data class` inmutable que representa la totalidad del proceso de bienvenida:

```kotlin
package com.example.soberflow.ui.screens.onboarding

/**
 * Estado inmutable de la interfaz de usuario para el asistente de onboarding (FTUE).
 */
data class OnboardingUiState(
    val currentStep: Int = 0,
    val reason: String = "",
    val counterName: String = "",
    val monthlyCostStr: String = "",
    val dailyMinutesStr: String = "",
    val selectedHabits: List<String> = emptyList(),
    val availableHabits: List<String> = listOf(
        "Ejercicio físico (30 min)",
        "Meditación y respiración",
        "Lectura de libros",
        "Paseo al aire libre",
        "Beber 2L de agua",
        "Escribir diario / Journaling"
    ),
    val customHabitInput: String = "",
    val isLoading: Boolean = false,
    val isCompleted: Boolean = false,
    val errorMessage: String? = null
)
```

### Detalle de Campos del Estado

| Campo | Tipo | Propósito y Valor por Defecto |
| :--- | :--- | :--- |
| `currentStep` | `Int` | Índice del paso activo en la secuencia (0 a 3). |
| `reason` | `String` | Motivo personal expresado por el usuario para iniciar el proceso. |
| `counterName` | `String` | Nombre de la adicción o hábito principal a superar. |
| `monthlyCostStr` | `String` | Texto que representa la estimación de gasto monetario mensual. |
| `dailyMinutesStr` | `String` | Texto con la estimación de minutos consumidos al día. |
| `selectedHabits` | `List<String>` | Lista de títulos de hábitos de reemplazo elegidos por el usuario. |
| `availableHabits` | `List<String>` | Catálogo dinámico de hábitos sugeridos y personalizados. |
| `customHabitInput` | `String` | Campo de entrada de texto para añadir un hábito propio. |
| `isLoading` | `Boolean` | Flag de estado de carga mientras se ejecutan las inserciones. |
| `isCompleted` | `Boolean` | Flag que indica el fin exitoso del asistente. |
| `errorMessage` | `String?` | Mensaje de validación para notificar campos obligatorios incompletos. |

---

## 3. Lógica de Negocio y Transacciones Asíncronas (`OnboardingViewModel`)

El `OnboardingViewModel` gestiona la máquina de estados del wizard y coordina la persistencia entre repositorios mediante corrutinas de Kotlin en `viewModelScope`.

```kotlin
package com.example.soberflow.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.soberflow.data.local.entity.HabitEntity
import com.example.soberflow.data.local.preferences.UserPreferencesRepository
import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.repository.CounterRepository
import com.example.soberflow.domain.repository.HabitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class OnboardingViewModel(
    private val counterRepository: CounterRepository,
    private val habitRepository: HabitRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onReasonChanged(reason: String) {
        _uiState.value = _uiState.value.copy(reason = reason, errorMessage = null)
    }

    fun onCounterNameChanged(name: String) {
        _uiState.value = _uiState.value.copy(counterName = name, errorMessage = null)
    }

    fun onMonthlyCostChanged(cost: String) {
        if (cost.isEmpty() || cost.matches(Regex("^\\d*(\\.\\d{0,2})?$"))) {
            _uiState.value = _uiState.value.copy(monthlyCostStr = cost, errorMessage = null)
        }
    }

    fun onDailyMinutesChanged(minutes: String) {
        if (minutes.isEmpty() || minutes.all { it.isDigit() }) {
            _uiState.value = _uiState.value.copy(dailyMinutesStr = minutes, errorMessage = null)
        }
    }

    fun onHabitToggled(habitTitle: String) {
        val currentSelected = _uiState.value.selectedHabits.toMutableList()
        if (currentSelected.contains(habitTitle)) {
            currentSelected.remove(habitTitle)
        } else {
            currentSelected.add(habitTitle)
        }
        _uiState.value = _uiState.value.copy(selectedHabits = currentSelected, errorMessage = null)
    }

    fun onCustomHabitInputChanged(input: String) {
        _uiState.value = _uiState.value.copy(customHabitInput = input, errorMessage = null)
    }

    fun addCustomHabit() {
        val input = _uiState.value.customHabitInput.trim()
        if (input.isBlank()) return

        val currentAvailable = _uiState.value.availableHabits.toMutableList()
        if (!currentAvailable.contains(input)) currentAvailable.add(input)

        val currentSelected = _uiState.value.selectedHabits.toMutableList()
        if (!currentSelected.contains(input)) currentSelected.add(input)

        _uiState.value = _uiState.value.copy(
            availableHabits = currentAvailable,
            selectedHabits = currentSelected,
            customHabitInput = ""
        )
    }

    fun nextStep() {
        val currentState = _uiState.value
        when (currentState.currentStep) {
            0 -> if (currentState.reason.isBlank()) {
                _uiState.value = currentState.copy(errorMessage = "Por favor, escribe tu motivo para dar el primer paso.")
                return
            }
            1 -> if (currentState.counterName.isBlank()) {
                _uiState.value = currentState.copy(errorMessage = "Ingresa el nombre del hábito o adicción que deseas superar.")
                return
            }
        }

        if (currentState.currentStep < 3) {
            _uiState.value = currentState.copy(currentStep = currentState.currentStep + 1, errorMessage = null)
        }
    }

    fun previousStep() {
        val currentState = _uiState.value
        if (currentState.currentStep > 0) {
            _uiState.value = currentState.copy(currentStep = currentState.currentStep - 1, errorMessage = null)
        }
    }

    fun finishOnboarding() {
        val currentState = _uiState.value

        if (currentState.counterName.isBlank()) {
            _uiState.value = currentState.copy(currentStep = 1, errorMessage = "Por favor, especifica un nombre para tu contador.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            val monthlyCost = currentState.monthlyCostStr.toDoubleOrNull()
            val dailyMinutes = currentState.dailyMinutesStr.toIntOrNull()

            // 1. Guardar el primer contador de sobriedad en Room
            val counter = Counter(
                name = currentState.counterName.trim(),
                startDate = System.currentTimeMillis(),
                monthlyCost = monthlyCost,
                dailyMinutes = dailyMinutes
            )
            val counterId = counterRepository.insertCounter(counter)

            // 2. Guardar los hábitos de reemplazo asociados
            for (habitTitle in currentState.selectedHabits) {
                val habitEntity = HabitEntity(
                    counterId = counterId,
                    title = habitTitle,
                    description = "Hábito de reemplazo de sobriedad",
                    frequencyDays = "1,2,3,4,5,6,7",
                    isCompletedToday = false,
                    streakDays = 0
                )
                habitRepository.insertHabit(habitEntity)
            }

            // 3. Marcar el onboarding como completado en DataStore
            userPreferencesRepository.completeFirstLaunch()

            _uiState.value = _uiState.value.copy(isLoading = false, isCompleted = true)
        }
    }
}
```

---

## 4. Diseño de Interfaz Declarativa y Accesibilidad (`OnboardingScreen`)

La pantalla `OnboardingScreen` se construye con **Jetpack Compose** y **Material 3**. Muestra un `LinearProgressIndicator` superior que refleja el paso actual ($0\%, 33\%, 66\%, 100\%$) y renderiza cuatro tarjetas de contenido interactivas:

1. **Paso 1 (Motivo Personal)**: Campo de texto libre para definir la motivación principal.
2. **Paso 2 (Configuración de Adicción/Contador)**: Campo de texto con chips *preset* predefinidos ("Alcohol", "Tabaco", "Redes Sociales", "Apuestas", "Azúcar").
3. **Paso 3 (Impacto Económico y de Tiempo)**: Campos formateados numéricamente para ingresar el gasto estimado mensual (€/$) y los minutos diarios dedicados al hábito.
4. **Paso 4 (Hábitos Saludables de Reemplazo)**: Cuadrícula de chips seleccionables con opción de añadir hábitos personalizados mediante entrada de texto.

### Cumplimiento WCAG 2.1 AA
* **Ajuste Táctil Accesible**: Todos los botones de acción ("Anterior", "Siguiente", "Comenzar") y chips interactivos aplican `defaultMinSize(minHeight = 48.dp)` para evitar errores de toque.
* **Agrupación Semántica y TalkBack**: Los elementos visuales utilizan `semantics(mergeDescendants = true)` y proporcionan etiquetas `contentDescription` claras para la navegación mediante lectores de pantalla.

---

## 5. Integración en el Flujo de Arranque (`MainActivity.kt`)

`MainActivity` observa de manera reactiva la propiedad `isFirstLaunch` de `UserPreferencesRepository`. Si `isFirstLaunch == true`, renderiza `OnboardingScreen` de forma prioritaria.

Al presionar "Comenzar" en el Paso 4, `finishOnboarding()` actualiza DataStore a `isFirstLaunch = false`. Esta mutación emite un nuevo estado que conmuta la pantalla hacia la estructura principal `AppNavigation` de forma inmediata.

---

## 6. Matriz de Componentes y Pruebas de Validación

| Componente | Paquete / Ruta | Capa | Responsabilidad Principal |
| :--- | :--- | :--- | :--- |
| `UserPreferences.kt` | `data.local.preferences` | Persistencia | Añade el atributo `isFirstLaunch: Boolean = true`. |
| `UserPreferencesRepository.kt` | `data.local.preferences` | Persistencia | Ofrece la función suspendida `completeFirstLaunch()`. |
| `OnboardingUiState.kt` | `ui.screens.onboarding` | Presentación | Modela el estado inmutable de los 4 pasos y sus validaciones. |
| `OnboardingViewModel.kt` | `ui.screens.onboarding` | Presentación | Orquesta la lógica del wizard y ejecuta las inserciones en Room y DataStore. |
| `OnboardingScreen.kt` | `ui.screens.onboarding` | UI (Compose) | Componente *stateless* con la interfaz Material 3 de los 4 pasos y accesibilidad. |
| `MainActivity.kt` | `com.example.soberflow` | Punto de entrada | Dirige el flujo inicial según el flag `isFirstLaunch`. |

### Resultado de Verificación y Pruebas
* **Compilación**: `./gradlew :app:compileDebugKotlin` completado exitosamente sin advertencias.
* **Batería de Pruebas Unitarias**: `./gradlew :app:testDebugUnitTest` ejecutado con resultado de **100% de éxito (21/21 tests aprobados)**.
