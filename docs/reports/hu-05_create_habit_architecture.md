# Informe Técnico de Arquitectura de UI y Persistencia: Implementación de Diálogo Modal de Creación y Listado Diario de Hábitos (HU-05) en SoberFlow

La evolución de las interfaces móviles en aplicaciones Android modernas requiere soluciones elegantes para la captura de datos, la gestión reactiva del estado y el almacenamiento persistente sin bloquear el hilo de interfaz de usuario (*UI Thread*). En la Historia de Usuario 5 (**HU-05**), se ha diseñado e implementado el módulo de **Creación y Listado Diario de Hábitos Saludables** para la aplicación **SoberFlow**.

Este módulo expande la arquitectura existente basada en **Jetpack Compose**, **MVVM (Model-View-ViewModel)**, **StateFlow** y **Room**, incorporando un formulario modal responsivo con validación de entradas, un Botón de Acción Flotante (FAB) integrado en el contenedor `Scaffold`, y un algoritmo de filtrado dinámico según el día actual de la semana.

En este informe técnico se analiza en profundidad la arquitectura de código, la sintaxis en Kotlin, los componentes visuales interactivos y los patrones de reactividad aplicados en la HU-05.

---

## 1. Fundamentos Tecnológicos y Flujo de Creación de Datos

### 1.1. Arquitectura UDF Aplicada a Formularios Modales

El patrón **UDF (Unidirectional Data Flow)** garantiza que la pantalla principal no gestione el almacenamiento ni manipule la base de datos directamente. En la HU-05, el flujo de creación de un hábito sigue un ciclo cerrado y predecible:

1. **Disparo del Evento Visual**: El usuario pulsa el `FloatingActionButton` (FAB) en la pantalla `HabitsScreen`, cambiando el estado local `showAddDialog` a `true`.
2. **Despliegue del Diálogo Modal**: Compose renderiza el componente `AddHabitDialog`. El usuario introduce el título y la descripción opcional del hábito.
3. **Validación y Confirmación**: Al pulsar "Save Habit", el diálogo valida que el campo de título no esté vacío. Si es válido, emite una función de retorno (*lambda callback*) `onConfirm(title, description)` hacia la pantalla principal.
4. **Mutación Asíncrona de Estado**: `HabitsScreen` delega la ejecución al ViewModel mediante `viewModelScope.launch { habitRepository.insertHabit(newHabit) }`.
5. **Propagación Reactiva Automática**: Room detecta la inserción en la tabla `habits` y emite una nueva lista a través del `Flow` de `getAllHabits()`. El `HabitsViewModel` filtra y ordena la lista reactivamente, actualizando el `HabitsUiState` y recomponiendo la UI automáticamente sin necesidad de recargar la pantalla.

---

## 2. Capa de Gestión de Estado: Filtrado Diario y Modificación de Datos

La clase `HabitsViewModel` centraliza la lógica de negocio, incluyendo la inserción de nuevas entidades y la transformación del flujo de datos.

### 2.1. Código Completo de `HabitsViewModel.kt`

```kotlin
package com.example.soberflow.ui.screens.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.soberflow.data.local.entity.HabitEntity
import com.example.soberflow.domain.model.Habit
import com.example.soberflow.domain.model.toDomain
import com.example.soberflow.domain.repository.HabitRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Estado reactivo e inmutable de la pantalla de Hábitos.
 */
data class HabitsUiState(
    val habits: List<Habit> = emptyList(),
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val progressFraction: Float = 0f,
    val isLoading: Boolean = false
)

/**
 * ViewModel que gestiona la lógica de seguimiento y creación de hábitos mediante UDF (StateFlow).
 * Aplica filtrado automático por el día actual de la semana y ordenación de tareas pendientes.
 */
class HabitsViewModel(
    private val habitRepository: HabitRepository
) : ViewModel() {

    val uiState: StateFlow<HabitsUiState> = habitRepository.getAllHabits()
        .map { entities ->
            // Obtención del día de la semana actual (1 = Lunes, 2 = Martes, ..., 7 = Domingo)
            val calendar = Calendar.getInstance()
            val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
            val todayDayNumber = if (dayOfWeek == Calendar.SUNDAY) "7" else (dayOfWeek - 1).toString()

            val habitsList = entities
                .map { it.toDomain() }
                .filter { habit ->
                    // Filtrar hábitos programados para el día actual según su cadena de frecuencia ("1,2,3,4,5,6,7")
                    habit.frequencyDays.split(",").map { it.trim() }.contains(todayDayNumber)
                }
                .sortedWith(compareBy<Habit> { it.isCompletedToday }.thenBy { it.id })

            val completed = habitsList.count { it.isCompletedToday }
            val total = habitsList.size
            val fraction = if (total > 0) completed.toFloat() / total.toFloat() else 0f

            HabitsUiState(
                habits = habitsList,
                completedCount = completed,
                totalCount = total,
                progressFraction = fraction,
                isLoading = false
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = HabitsUiState(isLoading = true)
        )

    /**
     * Cambia el estado de cumplimiento diario de un hábito.
     */
    fun onHabitCheckedChange(habitId: Long, currentStatus: Boolean) {
        viewModelScope.launch {
            habitRepository.toggleHabitCompletion(habitId, currentStatus)
        }
    }

    /**
     * Inserta un nuevo hábito en la base de datos local de Room.
     */
    fun addHabit(title: String, description: String, frequencyDays: String = "1,2,3,4,5,6,7") {
        viewModelScope.launch {
            val newHabit = HabitEntity(
                counterId = 1L,
                title = title.trim(),
                description = description.trim(),
                frequencyDays = frequencyDays,
                name = title.trim(),
                isCompletedToday = false,
                streakDays = 0
            )
            habitRepository.insertHabit(newHabit)
        }
    }
}

/**
 * Factory para la instanciación manual del ViewModel con inyección de repositorio.
 */
class HabitsViewModelFactory(
    private val habitRepository: HabitRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HabitsViewModel::class.java)) {
            return HabitsViewModel(habitRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
```

### 2.2. Análisis Técnico de la Lógica de Negocio

#### Compatibilidad Multiversión en Filtrado Temporal (`Calendar` vs `LocalDate`)
Para evitar la anotación `@RequiresApi(Build.VERSION_CODES.O)` y garantizar compatibilidad retroactiva con versiones de Android inferiores a la API 26 (Android 8.0), la determinación del día actual de la semana se realiza mediante `java.util.Calendar`. Se convierte la escala nativa de Java (`Calendar.SUNDAY = 1`, `Calendar.MONDAY = 2`) al formato estandarizado ISO-8601 de SoberFlow (`1` para Lunes a `7` para Domingo).

#### Filtrado y Ordenación Multicriterio
La cadena `frequencyDays` almacena los días de ejecución separados por comas (por defecto `"1,2,3,4,5,6,7"`). El operador de filtrado verifica la pertenencia mediante:

$$\text{ScheduledToday} = \text{todayDayNumber} \in \text{split}(\text{frequencyDays})$$

Posteriormente, la lista ordenada sitúa los hábitos no completados (`isCompletedToday == false`) en la parte superior mediante `sortedWith(compareBy<Habit> { it.isCompletedToday }.thenBy { it.id })`, reduciendo la fricción visual y priorizando las tareas pendientes.

---

## 3. Componentes de Interfaz de Usuario: Formulario Modal con Validación

La captura de información se realiza mediante el componente `AddHabitDialog`, diseñado para ofrecer una experiencia limpia y con gestión de errores en tiempo real.

### 3.1. Código Completo de `AddHabitDialog.kt`

```kotlin
package com.example.soberflow.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soberflow.ui.theme.EmeraldAccent
import com.example.soberflow.ui.theme.TextPrimary
import com.example.soberflow.ui.theme.TextSecondary

/**
 * Diálogo modal para la creación de un nuevo hábito diario.
 * Ofrece campos de entrada para título y descripción con validación de errores.
 */
@Composable
fun AddHabitDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, description: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Create New Habit",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Define a new healthy habit to track daily.",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (isError && it.isNotBlank()) isError = false
                    },
                    label = { Text("Habit Title *") },
                    placeholder = { Text("e.g., Drink 2L of water") },
                    isError = isError,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldAccent,
                        focusedLabelColor = EmeraldAccent
                    )
                )
                if (isError) {
                    Text(
                        text = "Title cannot be empty",
                        color = Color.Red,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    placeholder = { Text("e.g., Daily hydration goal") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldAccent,
                        focusedLabelColor = EmeraldAccent
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(title.trim(), description.trim())
                    } else {
                        isError = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Habit", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        modifier = modifier
    )
}
```

### 3.2. Aspectos Destacados de Implementación en Compose

* **Gestión de Estado Local (`remember` & `mutableStateOf`)**: Las variables `title`, `description` e `isError` se encapsulan en el ámbito de composición del diálogo. Esto evita la contaminación del estado global en el ViewModel durante la fase de edición previa a la confirmación.
* **Retroalimentación Visual Inmediata**: Si el usuario intenta confirmar el formulario dejando el título en blanco, la propiedad `isError = true` resalta el borde de `OutlinedTextField` en rojo y muestra un mensaje de advertencia. Al escribir cualquier carácter no vacío, el estado de error se disipa automáticamente.

---

## 4. Integración de Pantalla Ensamblada con FAB (`HabitsScreen.kt`)

La pantalla `HabitsScreen` actúa como vista principal, coordinando el flujo de UI, la visibilidad del modal y el Botón de Acción Flotante.

### 4.1. Código Completo de `HabitsScreen.kt`

```kotlin
package com.example.soberflow.ui.screens.habits

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soberflow.ui.components.AddHabitDialog
import com.example.soberflow.ui.components.HabitItem
import com.example.soberflow.ui.components.HabitProgressBar
import com.example.soberflow.ui.theme.BackgroundLight
import com.example.soberflow.ui.theme.EmeraldAccent
import com.example.soberflow.ui.theme.TextPrimary
import com.example.soberflow.ui.theme.TextSecondary

/**
 * Pantalla principal para el seguimiento diario y la creación de hábitos.
 * Integra observabilidad de estado, tarjeta hero de progreso, lista de hábitos, FAB y diálogo de creación.
 */
@Composable
fun HabitsScreen(
    viewModel: HabitsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundLight,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = EmeraldAccent,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add new habit"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Cabecera de Sección
            Text(
                text = "HEALTHY HABITS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
                letterSpacing = 1.2.sp
            )
            Text(
                text = "Your Daily Routine",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            // Tarjeta hero de progreso
            HabitProgressBar(
                completedCount = state.completedCount,
                totalCount = state.totalCount,
                progressFraction = state.progressFraction
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Estados de Contenido en la UI
            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = EmeraldAccent)
                    }
                }
                state.habits.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No habits registered today.",
                            color = TextSecondary,
                            fontSize = 15.sp
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        items(
                            items = state.habits,
                            key = { habit -> habit.id }
                        ) { habit ->
                            HabitItem(
                                habit = habit,
                                onToggleCompletion = { habitId, currentStatus ->
                                    viewModel.onHabitCheckedChange(habitId, currentStatus)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Renderizado condicional del diálogo modal
        if (showAddDialog) {
            AddHabitDialog(
                onDismiss = { showAddDialog = false },
                onConfirm = { title, description ->
                    viewModel.addHabit(title = title, description = description)
                    showAddDialog = false
                }
            )
        }
    }
}
```

---

## 5. Matriz de Arquitectura y Responsabilidad de Componentes

La siguiente tabla resume la estructura y responsabilidades de los archivos integrados en la Historia de Usuario **`HU-05`**:

| Componente | Archivo / Ruta | Capa | Responsabilidad Principal |
| :--- | :--- | :--- | :--- |
| **Gestor de Estado** | `ui/screens/habits/HabitsViewModel.kt` | Presentación (MVVM) | Implementa `addHabit()`, realiza filtrado dinámico por día (`Calendar`) y ordena tareas pendientes. |
| **Formulario Modal** | `ui/components/AddHabitDialog.kt` | UI (Componente) | Representa el diálogo `AlertDialog` interactivo con inputs validados para título y descripción. |
| **Pantalla Ensamblada** | `ui/screens/habits/HabitsScreen.kt` | UI (Pantalla) | Integra el contenedor `Scaffold`, el botón flotante `FloatingActionButton` y el estado modal `showAddDialog`. |

---

## Conclusión

La implementación de la Historia de Usuario **`[HU-05]`** consolida el ciclo de vida completo de creación y visualización diaria de hábitos saludables en **SoberFlow**. El uso del patrón **UDF**, combinado con la reactividad de **StateFlow** y la mutación asíncrona mediante **Room Coroutines**, garantiza que la interfaz responda con máxima fluidez (60 FPS) sin incurrir en bloqueos del hilo principal ni en desincronización de estado.
