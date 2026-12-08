# Informe Técnico de Arquitectura: Creación, Edición y Borrado de Contadores de Sobriedad (HU-01) en SoberFlow

La construcción de aplicaciones Android nativas orientadas al seguimiento de la salud y la sobriedad exige una arquitectura desacoplada, escalable y mantenible. En la Historia de Usuario 1 (**HU-01**), se ha diseñado e implementado la arquitectura integral para el **Gestor de Contadores de Sobriedad** en la aplicación **SoberFlow**.

Esta solución implementa los principios de **Clean Architecture**, combinados con el patrón de diseño **MVVM (Model-View-ViewModel)** y **UDF (Unidirectional Data Flow)**. El módulo abarca desde la persistencia relacional con **Room** y la abstracción mediante **Casos de Uso (Use Cases)**, hasta la capa de presentación reactiva orientada a estados con **StateFlow** y la interfaz declarativa basada en **Jetpack Compose**.

Este documento analiza en detalle la estructura técnica, los modelos de datos, la lógica de negocio y los componentes de interfaz desarrollados a lo largo de las fases del módulo.

---

## 1. Fundamentos Tecnológicos y Arquitectura Limpia

### 1.1. Principios de Clean Architecture y Separación de Capas

El módulo de contadores de sobriedad se estructura siguiendo una estricta separación de responsabilidades dividida en tres capas principales:

* **Capa de Datos (Data Layer)**: Gestiona la persistencia relacional en SQLite mediante el marco de trabajo **Room**. Define las entidades de base de datos (`CounterEntity`), las operaciones de acceso a datos (`CounterDao`) y la implementación concreta del repositorio (`CounterRepositoryImpl`).
* **Capa de Dominio (Domain Layer)**: Representa el núcleo de las reglas de negocio de la aplicación. Es completamente independiente de frameworks o bibliotecas de Android. Contiene el modelo de dominio puro (`Counter`), los contratos de repositorio (`CounterRepository`) y los casos de uso específicos (`GetCountersUseCase`, `AddCounterUseCase`, `UpdateCounterUseCase`, `DeleteCounterUseCase`).
* **Capa de Presentación e Interfaz de Usuario (UI Layer)**: Encargada del renderizado declarativo y la gestión reactiva del estado. Utiliza **ViewModel**, **StateFlow** y **Jetpack Compose** para garantizar que el estado fluya unidirecciónalmente desde el modelo hacia la vista.

### 1.2. Reactividad y Flujo de Datos Unidireccional (UDF)

La transmisión de información dentro del módulo sigue el patrón **UDF**:

1. **Emisión Reactiva de Datos**: Room emite cambios automáticos mediante un flujo reactivo `Flow<List<CounterEntity>>` cada vez que la tabla `counters` sufre una modificación (`INSERT`, `UPDATE`, `DELETE`).
2. **Transformación de Estado**: La capa de repositorio y los casos de uso mapean las entidades relacionales a modelos de dominio (`Counter`). El `CounterViewModel` transforma este flujo continuo en un estado inmutable (`CounterUiState`).
3. **Consumo de UI y Disparo de Eventos**: La pantalla `CounterScreen` observa `CounterUiState` mediante `collectAsState()`. Las interacciones del usuario (como guardar o eliminar un contador) envían eventos hacia el ViewModel, ejecutando corrutinas en `viewModelScope` sin bloquear el hilo principal de la interfaz (`Dispatchers.Main`).

---

## 2. Capa de Dominio y Persistencia: Entidades, Modelos y Mapeadores

La capa de datos establece la estructura relacional en SQLite y provee funciones de mapeo bidireccional hacia la capa de dominio pura.

### 2.1. Modelo de Dominio Puro y Mapeadores Bidireccionales (`Counter.kt`)

Para desacoplar las vistas y la lógica de negocio de las anotaciones específicas del marco de Room, se define el modelo de datos `Counter` en el paquete de dominio junto con sus extensiones de conversión.

```kotlin
package com.example.soberflow.domain.model

import com.example.soberflow.data.local.entity.CounterEntity
import com.example.soberflow.data.local.entity.TrackingType

/**
 * Pure domain model representing a sobriety tracking counter.
 */
data class Counter(
    val id: Long = 0L,
    val name: String,
    val startDate: Long,
    val trackingType: TrackingType = TrackingType.BOTH,
    val monthlyCost: Double? = null,
    val dailyMinutes: Int? = null
)

/**
 * Maps Room database entity to pure domain model.
 */
fun CounterEntity.toDomain(): Counter {
    return Counter(
        id = id,
        name = name,
        startDate = startDate,
        trackingType = trackingType,
        monthlyCost = monthlyCost,
        dailyMinutes = dailyMinutes
    )
}

/**
 * Maps pure domain model back to Room database entity.
 */
fun Counter.toEntity(): CounterEntity {
    return CounterEntity(
        id = id,
        name = name,
        startDate = startDate,
        trackingType = trackingType,
        monthlyCost = monthlyCost,
        dailyMinutes = dailyMinutes
    )
}
```

### 2.2. Objeto de Acceso a Datos (`CounterDao.kt`)

La interfaz `CounterDao` expone las consultas SQL anotadas para ser procesadas mediante KSP (*Kotlin Symbol Processing*).

```kotlin
package com.example.soberflow.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.soberflow.data.local.entity.CounterEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for SQLite Room queries on counters table.
 */
@Dao
interface CounterDao {

    @Query("SELECT * FROM counters ORDER BY id DESC")
    fun getAllCounters(): Flow<List<CounterEntity>>

    @Query("SELECT * FROM counters WHERE id = :id LIMIT 1")
    suspend fun getCounterById(id: Long): CounterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCounter(counter: CounterEntity): Long

    @Update
    suspend fun updateCounter(counter: CounterEntity)

    @Delete
    suspend fun deleteCounter(counter: CounterEntity)
}
```

### 2.3. Abstracción e Implementación del Repositorio (`CounterRepository.kt` & `CounterRepositoryImpl.kt`)

El patrón Repositorio abstrae el origen de los datos detrás de una interfaz contractual.

```kotlin
package com.example.soberflow.domain.repository

import com.example.soberflow.domain.model.Counter
import kotlinx.coroutines.flow.Flow

/**
 * Contract repository interface for sobriety counter data management.
 */
interface CounterRepository {
    fun getAllCounters(): Flow<List<Counter>>
    suspend fun getCounterById(id: Long): Counter?
    suspend fun insertCounter(counter: Counter): Long
    suspend fun updateCounter(counter: Counter)
    suspend fun deleteCounter(counter: Counter)
}
```

La implementación concreta realiza las conversiones entre entidades relacionales y modelos de dominio en tiempo de emisión:

```kotlin
package com.example.soberflow.data.repository

import com.example.soberflow.data.local.dao.CounterDao
import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.model.toDomain
import com.example.soberflow.domain.model.toEntity
import com.example.soberflow.domain.repository.CounterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Concrete implementation of CounterRepository backed by Room DAO.
 */
class CounterRepositoryImpl(
    private val counterDao: CounterDao
) : CounterRepository {

    override fun getAllCounters(): Flow<List<Counter>> {
        return counterDao.getAllCounters().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getCounterById(id: Long): Counter? {
        return counterDao.getCounterById(id)?.toDomain()
    }

    override suspend fun insertCounter(counter: Counter): Long {
        return counterDao.insertCounter(counter.toEntity())
    }

    override suspend fun updateCounter(counter: Counter) {
        counterDao.updateCounter(counter.toEntity())
    }

    override suspend fun deleteCounter(counter: Counter) {
        counterDao.deleteCounter(counter.toEntity())
    }
}
```

---

## 3. Capa de Casos de Uso (Domain Use Cases)

Los casos de uso encapsulan operaciones de negocio individuales, asegurando que las validaciones de dominio se ejecuten antes de invocar a la capa de persistencia.

### 3.1. Consulta Reactiva de Contadores (`GetCountersUseCase.kt`)

```kotlin
package com.example.soberflow.domain.usecase

import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.repository.CounterRepository
import kotlinx.coroutines.flow.Flow

/**
 * Use case to retrieve all sobriety counters reactively as a Flow.
 */
class GetCountersUseCase(
    private val repository: CounterRepository
) {
    operator fun invoke(): Flow<List<Counter>> {
        return repository.getAllCounters()
    }
}
```

### 3.2. Inserción con Validaciones de Dominio (`AddCounterUseCase.kt`)

Garantiza que ningún contador pueda guardarse con una cadena vacía o una fecha de inicio inválida:

$$\text{Validación: } \text{name.isNotBlank()} \land \text{startDate} > 0$$

```kotlin
package com.example.soberflow.domain.usecase

import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.repository.CounterRepository

/**
 * Use case to insert a new sobriety counter with domain validation rules.
 */
class AddCounterUseCase(
    private val repository: CounterRepository
) {
    suspend operator fun invoke(counter: Counter): Long {
        require(counter.name.isNotBlank()) { "Counter name cannot be empty" }
        require(counter.startDate > 0) { "Invalid start date timestamp" }
        return repository.insertCounter(counter)
    }
}
```

### 3.3. Actualización y Eliminación de Contadores (`UpdateCounterUseCase.kt` & `DeleteCounterUseCase.kt`)

```kotlin
package com.example.soberflow.domain.usecase

import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.repository.CounterRepository

/**
 * Use case to update an existing sobriety counter.
 */
class UpdateCounterUseCase(
    private val repository: CounterRepository
) {
    suspend operator fun invoke(counter: Counter) {
        require(counter.id > 0) { "Invalid counter ID for update" }
        require(counter.name.isNotBlank()) { "Counter name cannot be empty" }
        repository.updateCounter(counter)
    }
}
```

```kotlin
package com.example.soberflow.domain.usecase

import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.repository.CounterRepository

/**
 * Use case to delete a sobriety counter from local persistence.
 */
class DeleteCounterUseCase(
    private val repository: CounterRepository
) {
    suspend operator fun invoke(counter: Counter) {
        require(counter.id > 0) { "Invalid counter ID for deletion" }
        repository.deleteCounter(counter)
    }
}
```

---

## 4. Capa de Gestión de Estado y Lógica de Presentación

La clase `CounterViewModel` actúa como el mediador entre la capa de dominio y la interfaz gráfica de usuario.

### 4.1. Estado Inmutable de la Interfaz (`CounterUiState`) y ViewModel (`CounterViewModel.kt`)

El ViewModel consolida la lista de contadores y los estados de carga mediante `StateFlow`.

```kotlin
package com.example.soberflow.ui.screens.counter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.soberflow.data.local.entity.TrackingType
import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.usecase.AddCounterUseCase
import com.example.soberflow.domain.usecase.DeleteCounterUseCase
import com.example.soberflow.domain.usecase.GetCountersUseCase
import com.example.soberflow.domain.usecase.UpdateCounterUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Immutable UI state for the Sobriety Counter management screen.
 */
data class CounterUiState(
    val counters: List<Counter> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

/**
 * ViewModel managing sobriety counter operations following UDF pattern (StateFlow).
 */
class CounterViewModel(
    getCountersUseCase: GetCountersUseCase,
    private val addCounterUseCase: AddCounterUseCase,
    private val updateCounterUseCase: UpdateCounterUseCase,
    private val deleteCounterUseCase: DeleteCounterUseCase
) : ViewModel() {

    val uiState: StateFlow<CounterUiState> = getCountersUseCase()
        .map { list ->
            CounterUiState(
                counters = list,
                isLoading = false
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CounterUiState(isLoading = true)
        )

    /**
     * Adds a new sobriety counter using AddCounterUseCase.
     */
    fun addCounter(
        name: String,
        startDate: Long = System.currentTimeMillis(),
        trackingType: TrackingType = TrackingType.BOTH,
        monthlyCost: Double? = null,
        dailyMinutes: Int? = null
    ) {
        viewModelScope.launch {
            val newCounter = Counter(
                name = name.trim(),
                startDate = startDate,
                trackingType = trackingType,
                monthlyCost = monthlyCost,
                dailyMinutes = dailyMinutes
            )
            addCounterUseCase(newCounter)
        }
    }

    /**
     * Updates an existing sobriety counter using UpdateCounterUseCase.
     */
    fun updateCounter(counter: Counter) {
        viewModelScope.launch {
            updateCounterUseCase(counter)
        }
    }

    /**
     * Deletes a sobriety counter using DeleteCounterUseCase.
     */
    fun deleteCounter(counter: Counter) {
        viewModelScope.launch {
            deleteCounterUseCase(counter)
        }
    }
}

/**
 * Factory for manual CounterViewModel instantiation with use case injection.
 */
class CounterViewModelFactory(
    private val getCountersUseCase: GetCountersUseCase,
    private val addCounterUseCase: AddCounterUseCase,
    private val updateCounterUseCase: UpdateCounterUseCase,
    private val deleteCounterUseCase: DeleteCounterUseCase
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CounterViewModel::class.java)) {
            return CounterViewModel(
                getCountersUseCase,
                addCounterUseCase,
                updateCounterUseCase,
                deleteCounterUseCase
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
```

#### Optimización de Recursos con `SharingStarted.WhileSubscribed(5000)`:
Al configurar el operador `.stateIn()`, la política `SharingStarted.WhileSubscribed(5000)` pausa la recolección de datos de Room tras 5 segundos de inactividad de la vista (por ejemplo, cuando la aplicación pasa a segundo plano o durante una rotación de pantalla), ahorrando ciclos de CPU y batería.

---

## 5. Capa de Interfaz de Usuario y Componentes Reutilizables

La capa de vista se divide en componentes modulares con soporte para creación, edición, borrado y presentación de datos.

### 5.1. Diálogo Modal de Creación y Edición (`AddEditCounterDialog.kt`)

Permite la captura de datos con validaciones en tiempo de compilación y ejecución.

```kotlin
package com.example.soberflow.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soberflow.data.local.entity.TrackingType
import com.example.soberflow.domain.model.Counter
import com.example.soberflow.ui.theme.EmeraldAccent
import com.example.soberflow.ui.theme.TextPrimary
import com.example.soberflow.ui.theme.TextSecondary

/**
 * Modal dialog for creating or editing a sobriety counter.
 */
@Composable
fun AddEditCounterDialog(
    counterToEdit: Counter? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, monthlyCost: Double?, dailyMinutes: Int?, trackingType: TrackingType) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf(counterToEdit?.name ?: "") }
    var monthlyCostStr by remember { mutableStateOf(counterToEdit?.monthlyCost?.toString() ?: "") }
    var dailyMinutesStr by remember { mutableStateOf(counterToEdit?.dailyMinutes?.toString() ?: "") }
    var isError by remember { mutableStateOf(false) }

    val isEditing = counterToEdit != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) "Edit Counter" else "New Sobriety Counter",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isEditing) "Update counter details below." else "Set up a new counter to track your sobriety progress.",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (isError && it.isNotBlank()) isError = false
                    },
                    label = { Text("Counter Name *") },
                    placeholder = { Text("e.g., Alcohol Free") },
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
                        text = "Name cannot be empty",
                        color = Color.Red,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = monthlyCostStr,
                    onValueChange = { monthlyCostStr = it },
                    label = { Text("Estimated Monthly Savings ($)") },
                    placeholder = { Text("e.g., 150.0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldAccent,
                        focusedLabelColor = EmeraldAccent
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = dailyMinutesStr,
                    onValueChange = { dailyMinutesStr = it },
                    label = { Text("Daily Minutes Saved") },
                    placeholder = { Text("e.g., 60") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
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
                    if (name.isNotBlank()) {
                        val cost = monthlyCostStr.toDoubleOrNull()
                        val minutes = dailyMinutesStr.toIntOrNull()
                        onConfirm(name.trim(), cost, minutes, TrackingType.BOTH)
                    } else {
                        isError = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (isEditing) "Update" else "Save Counter",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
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

### 5.2. Tarjeta Individual de Contador (`CounterItem.kt`)

```kotlin
package com.example.soberflow.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soberflow.domain.model.Counter
import com.example.soberflow.ui.theme.EmeraldAccent
import com.example.soberflow.ui.theme.SurfaceBorder
import com.example.soberflow.ui.theme.TextPrimary
import com.example.soberflow.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Item card component representing an individual sobriety counter with edit/delete actions.
 */
@Composable
fun CounterItem(
    counter: Counter,
    onEdit: (Counter) -> Unit,
    onDelete: (Counter) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    val formattedDate = dateFormat.format(Date(counter.startDate))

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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = counter.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Started on $formattedDate",
                    fontSize = 13.sp,
                    color = TextSecondary
                )

                if (counter.monthlyCost != null || counter.dailyMinutes != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Savings: $${counter.monthlyCost ?: 0.0}/mo • ${counter.dailyMinutes ?: 0} min/day",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldAccent
                    )
                }
            }

            IconButton(onClick = { onEdit(counter) }) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit counter",
                    tint = TextSecondary
                )
            }

            IconButton(onClick = { onDelete(counter) }) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete counter",
                    tint = Color(0xFFE53935)
                )
            }
        }
    }
}
```

### 5.3. Pantalla Principal (`CounterScreen.kt`)

```kotlin
package com.example.soberflow.ui.screens.counter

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
import com.example.soberflow.domain.model.Counter
import com.example.soberflow.ui.components.AddEditCounterDialog
import com.example.soberflow.ui.components.CounterItem
import com.example.soberflow.ui.theme.BackgroundLight
import com.example.soberflow.ui.theme.EmeraldAccent
import com.example.soberflow.ui.theme.TextPrimary
import com.example.soberflow.ui.theme.TextSecondary

/**
 * Main screen for managing sobriety counters (list, add, edit, delete).
 */
@Composable
fun CounterScreen(
    viewModel: CounterViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var counterToEdit by remember { mutableStateOf<Counter?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundLight,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    counterToEdit = null
                    showAddDialog = true
                },
                containerColor = EmeraldAccent,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add new counter"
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

            Text(
                text = "SOBRIETY TRACKERS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
                letterSpacing = 1.2.sp
            )
            Text(
                text = "My Counters",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(12.dp))

            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = EmeraldAccent)
                    }
                }
                state.counters.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No sobriety counters created yet.",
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
                            items = state.counters,
                            key = { counter -> counter.id }
                        ) { counter ->
                            CounterItem(
                                counter = counter,
                                onEdit = { selectedCounter ->
                                    counterToEdit = selectedCounter
                                    showAddDialog = true
                                },
                                onDelete = { selectedCounter ->
                                    viewModel.deleteCounter(selectedCounter)
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showAddDialog) {
            AddEditCounterDialog(
                counterToEdit = counterToEdit,
                onDismiss = {
                    showAddDialog = false
                    counterToEdit = null
                },
                onConfirm = { name, cost, minutes, trackingType ->
                    val editing = counterToEdit
                    if (editing != null) {
                        val updated = editing.copy(
                            name = name,
                            monthlyCost = cost,
                            dailyMinutes = minutes,
                            trackingType = trackingType
                        )
                        viewModel.updateCounter(updated)
                    } else {
                        viewModel.addCounter(
                            name = name,
                            monthlyCost = cost,
                            dailyMinutes = minutes,
                            trackingType = trackingType
                        )
                    }
                    showAddDialog = false
                    counterToEdit = null
                }
            )
        }
    }
}
```

---

## 6. Resumen de Arquitectura de Componentes y Responsabilidades

La siguiente tabla resume la estructura final de archivos y responsabilidades del módulo para la Historia de Usuario **`HU-01`**:

| Componente | Ruta del Archivo | Capa / Patrón | Responsabilidad Principal |
| :--- | :--- | :--- | :--- |
| **Entidad SQLite** | `data/local/entity/CounterEntity.kt` | Persistencia (Room) | Mapea la tabla `counters` en SQLite con ID autogenerado, fechas y parámetros de ahorro. |
| **Modelo de Dominio** | `domain/model/Counter.kt` | Dominio | Representa el modelo puro desvinculado del ORM e incluye mappers bidireccionales (`toDomain`, `toEntity`). |
| **Data Access Object** | `data/local/dao/CounterDao.kt` | Persistencia (Room) | Expone consultas SQL relacionales reactivas (`Flow<List<CounterEntity>>`) y mutaciones suspendidas. |
| **Contrato Repositorio** | `domain/repository/CounterRepository.kt` | Dominio | Define la interfaz contractual para abstraer la fuente de datos. |
| **Implementación Repositorio** | `data/repository/CounterRepositoryImpl.kt` | Datos | Implementa `CounterRepository` coordinando Room DAO y convirtiendo entidades a modelos de dominio. |
| **Caso de Uso Consulta** | `domain/usecase/GetCountersUseCase.kt` | Dominio (Use Case) | Obtiene el flujo continuado de contadores de sobriedad. |
| **Caso de Uso Inserción** | `domain/usecase/AddCounterUseCase.kt` | Dominio (Use Case) | Valida reglas de negocio (`name.isNotBlank()`) e inserta contadores. |
| **Caso de Uso Edición** | `domain/usecase/UpdateCounterUseCase.kt` | Dominio (Use Case) | Valida el ID y datos de entrada para actualizar registros existentes. |
| **Caso de Uso Borrado** | `domain/usecase/DeleteCounterUseCase.kt` | Dominio (Use Case) | Elimina contadores de la base de datos relacional. |
| **Gestor de Estado** | `ui/screens/counter/CounterViewModel.kt` | Presentación (MVVM) | Mantiene `CounterUiState` reactivo con `StateFlow` e invoca casos de uso en corrutinas. |
| **Diálogo Modal** | `ui/components/AddEditCounterDialog.kt` | UI (Componente) | Renderiza el formulario modal de entrada con campos validados para creación y edición. |
| **Tarjeta de Contador** | `ui/components/CounterItem.kt` | UI (Componente) | Presenta la tarjeta de contador con fecha formateada, métricas de ahorro y botones de edición/borrado. |
| **Pantalla Principal** | `ui/screens/counter/CounterScreen.kt` | UI (Pantalla) | Ensambla la vista principal, escuchando el estado y mostrando estados vacíos, de carga o listas perezosas. |

---

## Conclusión

La arquitectura implementada para la Historia de Usuario **`[HU-01]`** establece las bases de persistencia y lógica de negocio para la gestión de contadores de sobriedad en **SoberFlow**. El uso estricto de **Clean Architecture**, **Room**, **StateFlow** y **Jetpack Compose** garantiza una separación limpia de responsabilidades, alta testabilidad de los casos de uso y una experiencia reactiva fluida en la interfaz de usuario.
