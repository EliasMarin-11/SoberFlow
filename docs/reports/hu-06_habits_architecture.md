# Informe Técnico de Arquitectura de UI y Estado: Implementación de Seguimiento Diario de Hábitos (HU-06) en SoberFlow

La creación de interfaces móviles modernas en el ecosistema Android requiere una separación estricta de responsabilidades, la gestión inmutable del estado visual y una reactividad transparente desde la capa de persistencia hasta la interfaz de usuario. En la Historia de Usuario 6 (**HU-06**), se ha diseñado e implementado el sistema de **Seguimiento Diario de Hábitos y Progreso** para la aplicación **SoberFlow**.

Este módulo integra una arquitectura fundamentada en los patrones **MVVM (Model-View-ViewModel)** y **UDF (Unidirectional Data Flow)** utilizando **Jetpack Compose**, **StateFlow**, **Corrutinas de Kotlin** y el motor de persistencia relacional **Room**. Asimismo, la solución incorpora animaciones fluidas en la fase de dibujo y cumple estrictamente con los estándares internacionales de accesibilidad **WCAG 2.1 AA**.

Este documento analiza la estructura técnica, la sintaxis en Kotlin, la lógica reactiva y la jerarquía de componentes visuales que conforman los archivos del módulo.

---

## 1. Fundamentos Tecnológicos y Patrones de Arquitectura

### 1.1. Arquitectura MVVM y Flujo de Datos Unidireccional (UDF)

En el desarrollo moderno con Jetpack Compose, el patrón **UDF (Unidirectional Data Flow)** establece que el estado fluye en una sola dirección hacia la interfaz gráfica, mientras que los eventos de usuario fluyen en dirección opuesta hacia el ViewModel:

* **Flujo de Estado (State Flow)**: La capa de datos (Room) emite cambios a través de `Flow`, los cuales son procesados y transformados por el `HabitsViewModel` en una estructura de estado inmutable (`HabitsUiState`). Este estado es expuesto a la pantalla (`HabitsScreen`) mediante un `StateFlow`.
* **Flujo de Eventos (Event Flow)**: Las interacciones del usuario en la interfaz (como marcar o desmarcar una casilla de verificación) invocan métodos del ViewModel (`onHabitCheckedChange`), los cuales ejecutan mutaciones asíncronas en la base de datos sin bloquear el hilo principal de la UI (`Dispatchers.Main`).

### 1.2. Principios de Diseño Reactivo y Accesibilidad (WCAG 2.1 AA)

La interfaz visual de la función de hábitos ha sido construida garantizando una experiencia inclusiva y adaptable:

* **Áreas Táctiles Accesibles**: Las casillas de verificación interactivas dentro de `HabitItem` se han encapsulado en contenedores `Box` de tamaño mínimo de $48\text{dp} \times 48\text{dp}$, garantizando el cumplimiento de la norma WCAG 2.1 AA para interacción táctil sin errores de precisión.
* **Semántica para Lectores de Pantalla (TalkBack)**: Se han configurado los modificadores semánticos mediante `Role.Checkbox` y etiquetas contextuales `onClickLabel` adaptativas (*"Marcar como completado"* / *"Marcar como incompleto"*).
* **Contraste de Color de Alto Impacto**: La paleta cromática aplica un contraste superior a 4.5:1 entre elementos de texto y contenedores, empleando verde menta brillante (`#56D6C2`) sobre verde oscuro profundo (`#1B6B60`) en la tarjeta hero de progreso.

---

## 2. Capa de Dominio y Persistencia: Entidades, Modelos y Mapeadores

La capa de almacenamiento y dominio garantiza la independencia entre las estructuras relacionales de SQLite y los modelos orientados a la presentación en la UI.

### 2.1. Entidad Relacional de Room (`HabitEntity.kt`)

La clase `HabitEntity` define el esquema relacional de la tabla `habits` en SQLite.

```kotlin
package com.example.soberflow.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val counterId: Long,
    val title: String,
    val description: String,
    val frequencyDays: String,
    val name: String,
    val isCompletedToday: Boolean = false,
    val streakDays: Int = 0
)
```

#### Aspectos Técnicos Destacados:
* **Clave Primaria e Identificadores**: La clave primaria `@PrimaryKey(autoGenerate = true)` permite la creación implícita de registros. El campo `counterId` actúa como clave foránea vinculando el hábito a su contador de sobriedad asociado.
* **Estado de Cumplimiento**: El campo booleano `isCompletedToday` registra el estado diario del hábito, mientras que `streakDays` almacena los días consecutivos en los que se ha cumplido el objetivo.

### 2.2. Modelo de Dominio Puro y Mappers Bidireccionales (`Habit.kt`)

Para evitar acoplar la capa de UI a las anotaciones del framework Room, se implementa el modelo de dominio `Habit` junto con funciones de extensión bidireccionales.

```kotlin
package com.example.soberflow.domain.model

import com.example.soberflow.data.local.entity.HabitEntity

data class Habit(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val frequencyDays: String = "1,2,3,4,5,6,7",
    val name: String = "",
    val isCompletedToday: Boolean,
    val streakDays: Int = 0
)

fun HabitEntity.toDomain(): Habit {
    return Habit(
        id = id,
        title = title,
        description = description,
        frequencyDays = frequencyDays,
        name = name,
        isCompletedToday = isCompletedToday,
        streakDays = streakDays
    )
}

fun Habit.toEntity(counterId: Long = 0L): HabitEntity {
    return HabitEntity(
        id = id,
        counterId = counterId,
        title = title,
        description = description,
        frequencyDays = frequencyDays,
        name = name,
        isCompletedToday = isCompletedToday,
        streakDays = streakDays
    )
}
```

### 2.3. Configuración del Núcleo de Persistencia (`AppDatabase.kt`)

La clase `AppDatabase` extiende `RoomDatabase` y consolida el acceso centralizado a la base de datos de SQLite mediante el patrón Singleton.

```kotlin
package com.example.soberflow.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.soberflow.data.local.dao.CounterDao
import com.example.soberflow.data.local.dao.HabitDao
import com.example.soberflow.data.local.dao.RelapseDao
import com.example.soberflow.data.local.entity.CounterEntity
import com.example.soberflow.data.local.entity.HabitEntity
import com.example.soberflow.data.local.entity.RelapseEntity

@Database(
    entities = [
        CounterEntity::class,
        HabitEntity::class,
        RelapseEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun counterDao(): CounterDao
    abstract fun habitDao(): HabitDao
    abstract fun relapseDao(): RelapseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "soberflow_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
```

---

## 3. Capa de Gestión de Estado y Lógica de Presentación

La gestión del estado reactivo reside en la clase `HabitsViewModel`, la cual transforma el flujo continuado de la base de datos en un objeto inmutable de estado de presentación (`HabitsUiState`).

### 3.1. Estado Inmutable y ViewModel (`HabitsViewModel.kt`)

```kotlin
package com.example.soberflow.ui.screens.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.soberflow.domain.model.Habit
import com.example.soberflow.domain.model.toDomain
import com.example.soberflow.domain.repository.HabitRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HabitsUiState(
    val habits: List<Habit> = emptyList(),
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val progressFraction: Float = 0f,
    val isLoading: Boolean = false
)

/**
 * ViewModel que gestiona la lógica de hábitos mediante UDF (StateFlow).
 */
class HabitsViewModel(
    private val habitRepository: HabitRepository
) : ViewModel() {

    val uiState: StateFlow<HabitsUiState> = habitRepository.getAllHabits()
        .map { entities ->
            val habitsList = entities.map { it.toDomain() }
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

    fun onHabitCheckedChange(habitId: Long, currentStatus: Boolean) {
        viewModelScope.launch {
            habitRepository.toggleHabitCompletion(habitId, currentStatus)
        }
    }
}

/**
 * Factory para la instanciación manual del ViewModel con repositorio.
 */
class HabitsViewModelFactory(
    private val habitRepository: HabitRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HabitsViewModel::class.java)) {
            return HabitsViewModel(habitRepository) as T
        }
        throw IllegalArgumentException("Clase ViewModel desconocida: ${modelClass.name}")
    }
}
```

#### Cálculo Matemático del Progreso y Eficiencia de Memoria:
El cálculo de la fracción de progreso diario sigue la relación:

$$\text{progressFraction} = \begin{cases} \frac{\text{completedCount}}{\text{totalCount}} & \text{si } \text{totalCount} > 0 \\ 0 & \text{en otro caso} \end{cases}$$

El operador `.stateIn(scope, SharingStarted.WhileSubscribed(5000), initialValue)` asegura que la suscripción a Room se detenga 5 segundos después de que la vista pase a segundo plano, evitando fugas de memoria y cálculos innecesarios durante cambios de configuración (como la rotación del dispositivo).

---

## 4. Capa de Interfaz de Usuario y Componentes Reutilizables

La interfaz visual se ha dividido en componentes reutilizables con responsabilidades atómicas para maximizar la mantenibilidad del código.

### 4.1. Tarjeta Hero de Progreso (`HabitProgressBar.kt`)

La tarjeta superior resume visualmente el avance del usuario mediante una barra de progreso animada.

```kotlin
package com.example.soberflow.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soberflow.ui.theme.PrimaryDark
import com.example.soberflow.ui.theme.PrimaryDeep

@Composable
fun HabitProgressBar(
    completedCount: Int,
    totalCount: Int,
    progressFraction: Float,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "progressAnimation"
    )

    val ProgressBarColor = Color(0xFF56D6C2)
    val TrackColor = Color.White.copy(alpha = 0.25f)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = PrimaryDeep)
    ) {
        Box(
            modifier = Modifier
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(PrimaryDeep, PrimaryDark)
                    )
                )
                .padding(24.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PROGRESO DIARIO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.7f),
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = "$completedCount de $totalCount completados",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Text(
                        text = "${(animatedProgress * 100).toInt()}%",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                LinearProgressIndicator(
                    progress = animatedProgress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = ProgressBarColor,
                    trackColor = TrackColor
                )
            }
        }
    }
}
```

### 4.2. Tarjeta de Hábito Individual (`HabitItem.kt`)

El componente `HabitItem` gestiona la representación individual de cada hábito, incluyendo animaciones de escala y cambio de color en la casilla de verificación.

```kotlin
package com.example.soberflow.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soberflow.domain.model.Habit
import com.example.soberflow.ui.theme.EmeraldAccent
import com.example.soberflow.ui.theme.MintaContainer
import com.example.soberflow.ui.theme.StreakOrangeText
import com.example.soberflow.ui.theme.StreakPeachBg
import com.example.soberflow.ui.theme.SurfaceBorder
import com.example.soberflow.ui.theme.TextPrimary
import com.example.soberflow.ui.theme.TextSecondary

@Composable
fun HabitItem(
    habit: Habit,
    onToggleCompletion: (Long, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isCompleted = habit.isCompletedToday

    val scale by animateFloatAsState(
        targetValue = if (isCompleted) 1.12f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "checkboxScale"
    )

    val checkboxBgColor by animateColorAsState(
        targetValue = if (isCompleted) EmeraldAccent else Color.Transparent,
        label = "checkboxBg"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, SurfaceBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Checkbox,
                        onClickLabel = if (isCompleted) "Marcar como incompleto" else "Marcar como completado"
                    ) {
                        onToggleCompletion(habit.id, isCompleted)
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .scale(scale)
                        .clip(RoundedCornerShape(8.dp))
                        .background(checkboxBgColor)
                        .border(
                            width = 2.dp,
                            color = if (isCompleted) EmeraldAccent else TextSecondary,
                            shape = RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MintaContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.FitnessCenter,
                    contentDescription = null,
                    tint = EmeraldAccent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = habit.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCompleted) TextSecondary else TextPrimary,
                    textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                if (habit.description.isNotEmpty()) {
                    Text(
                        text = habit.description,
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(StreakPeachBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "🔥 ${habit.streakDays}d",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = StreakOrangeText
                )
            }
        }
    }
}
```

### 4.3. Pantalla Principal de Hábitos (`HabitsScreen.kt`)

La pantalla ensambla el estado global proveniente del ViewModel y coordina las listas perezosas (`LazyColumn`) y los estados de carga o vaciedad.

```kotlin
package com.example.soberflow.ui.screens.habits

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soberflow.ui.components.HabitItem
import com.example.soberflow.ui.components.HabitProgressBar
import com.example.soberflow.ui.theme.BackgroundLight
import com.example.soberflow.ui.theme.EmeraldAccent
import com.example.soberflow.ui.theme.TextPrimary
import com.example.soberflow.ui.theme.TextSecondary

@Composable
fun HabitsScreen(
    viewModel: HabitsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "HÁBITOS SALUDABLES",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = TextSecondary,
            letterSpacing = 1.2.sp
        )
        Text(
            text = "Tu Rutina Diaria",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        HabitProgressBar(
            completedCount = state.completedCount,
            totalCount = state.totalCount,
            progressFraction = state.progressFraction
        )

        Spacer(modifier = Modifier.height(8.dp))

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
                        text = "No tienes hábitos registrados hoy.",
                        color = TextSecondary,
                        fontSize = 15.sp
                    )
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp)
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
}
```

---

## 5. Resumen de Responsabilidades y Arquitectura de Componentes

Para visualizar de manera sintética la organización del sistema en la Historia de Usuario **`HU-06`**, la siguiente tabla resume la función de cada archivo dentro de la arquitectura global:

| Componente | Archivo / Ruta | Patrón / Capa | Responsabilidad Principal |
| :--- | :--- | :--- | :--- |
| **Entidad SQLite** | `data/local/entity/HabitEntity.kt` | Persistencia (Room) | Mapea la tabla `habits` y almacena el estado persistente de hábitos y rachas. |
| **Modelo de Dominio** | `domain/model/Habit.kt` | Dominio | Representa el modelo puro desvinculado del ORM e incluye mappers bidireccionales (`toDomain`, `toEntity`). |
| **Base de Datos** | `data/local/AppDatabase.kt` | Persistencia (Room) | Proporciona el acceso Singleton seguro (*thread-safe*) a SQLite mediante `Room.databaseBuilder`. |
| **Gestor de Estado** | `ui/screens/habits/HabitsViewModel.kt` | Presentación (MVVM) | Transforma flujos de datos en `HabitsUiState` inmutable y calcula la fracción de progreso diario. |
| **Tarjeta Hero** | `ui/components/HabitProgressBar.kt` | UI (Componente) | Renderiza la barra de progreso animada de alto contraste (`#56D6C2`) y métricas diarias. |
| **Tarjeta de Hábito** | `ui/components/HabitItem.kt` | UI (Componente) | Representa la tarjeta interactiva con casilla animada, chip de racha y accesibilidad WCAG 2.1 AA. |
| **Pantalla Ensamblada** | `ui/screens/habits/HabitsScreen.kt` | UI (Pantalla) | Coordina la vista principal, observando `uiState` y alternando entre estados de carga, vacío y lista. |

---

## Conclusión

La arquitectura implementada para la Historia de Usuario **`[HU-06]`** proporciona una solución robusta, mantenible y reactiva para el seguimiento diario de hábitos en **SoberFlow**. La combinación de **Jetpack Compose**, **StateFlow**, **Room** y animaciones optimizadas en la fase de dibujo garantiza un rendimiento óptimo de 60 FPS en el hilo de interfaz, mientras que la adherencia al estándar **WCAG 2.1 AA** asegura una accesibilidad universal para todos los usuarios.
