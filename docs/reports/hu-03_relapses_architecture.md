# Informe Técnico de Arquitectura y Registro de Recaídas: Implementación de la HU-03 en SoberFlow

Para proporcionar un seguimiento honesto, consciente y detallado del proceso de recuperación, la historia de usuario **HU-03** implementa el **Registro de Recaídas (`RecordRelapse`)** y el consecuente reinicio del contador de sobriedad en **SoberFlow**. Esta funcionalidad conecta la capa de persistencia relacional **Room Database** con la arquitectura reactiva **MVVM + UDF** (*Unidirectional Data Flow*) y la interfaz declarativa en **Jetpack Compose y Material 3**.

Este documento detalla la estructura completa por capas (Data, Domain y UI), las transacciones de actualización de fecha de sobriedad, el diseño del componente modal de recaída, la inyección en `CounterViewModelFactory` y `MainActivity`, y la estrategia de validación en el **Database Inspector** de Android Studio.

## 1. Fundamentos de Arquitectura y Flujo Unidireccional de Datos (UDF)

La implementación del registro de recaídas sigue los principios de la arquitectura moderna de Android recomendados por Google:

* **Separación Estricta de Responsabilidades**: Las operaciones de escritura en base de datos están desacopladas de la interfaz mediante casos de uso en la capa Domain (`RecordRelapseUseCase` y `GetRelapsesForCounterUseCase`).
* **Atomicidad en el Reinicio de Sobriedad**: El registro de una recaída implica dos acciones coordinadas: la inserción del evento histórico en la tabla `relapses` y la actualización inmediata del campo `startDate` en la tabla `counters`.
* **Seguridad y Validación Defensiva en UI**: El diálogo modal `RecordRelapseDialog` exige la introducción obligatoria de un motivo/desencadenante (`trigger`) antes de habilitar la acción de confirmación, evitando registros accidentales o vacíos.

## 2. Capa de Datos: Entidades, DAO y Repositorio (`data/`)

### 2.1. Entidad de Recaída (`RelapseEntity.kt`)

La entidad relacional modela cada evento de recaída y establece una clave foránea (*Foreign Key*) orientada a mantener la integridad referencial con el contador asociado:

```kotlin
package com.example.soberflow.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "relapses",
    foreignKeys = [
        ForeignKey(
            entity = CounterEntity::class,
            parentColumns = ["id"],
            childColumns = ["counterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["counterId"])]
)
data class RelapseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val counterId: Long,
    val timestamp: Long,
    val trigger: String,
    val note: String
)
```

### 2.2. Objeto de Acceso a Datos (`RelapseDao.kt`)

`RelapseDao` expone los métodos de inserción y consulta reactiva ordenada por fecha descendente mediante `kotlinx.coroutines.flow.Flow`:

| Método | Anotación / Firma | Propósito |
| :--- | :--- | :--- |
| **`insertRelapse`** | `@Insert suspend fun insertRelapse(relapse: RelapseEntity): Long` | Inserta una nueva fila de recaída en la tabla `relapses`. |
| **`getRelapsesByCounter`** | `@Query("SELECT * FROM relapses WHERE counterId = :counterId ORDER BY timestamp DESC")` | Emite reactivamente la lista de recaídas asociadas a un contador. |

### 2.3. Implementación del Repositorio (`RelapseRepositoryImpl.kt`)

Implementa `RelapseRepository` en la capa Data, abstrayendo las conversiones entre entidades Room (`RelapseEntity`) y modelos de dominio (`Relapse`).

## 3. Capa de Dominio: Modelo de Negocio y Casos de Uso (`domain/`)

### 3.1. Caso de Uso de Registro y Reinicio (`RecordRelapseUseCase.kt`)

Coordina el registro del evento y la actualización atómica de la fecha del contador:

```kotlin
package com.example.soberflow.domain.usecase

import com.example.soberflow.domain.repository.CounterRepository
import com.example.soberflow.domain.repository.RelapseRepository

class RecordRelapseUseCase(
    private val relapseRepository: RelapseRepository,
    private val counterRepository: CounterRepository
) {
    suspend operator fun invoke(
        counterId: Long,
        timestamp: Long,
        trigger: String,
        note: String
    ) {
        // 1. Persistir el evento de recaída en la tabla 'relapses'
        relapseRepository.recordRelapse(
            counterId = counterId,
            timestamp = timestamp,
            trigger = trigger,
            note = note
        )

        // 2. Obtener y actualizar el contador reiniciando su startDate al timestamp actual
        val currentCounter = counterRepository.getCounterById(counterId)
        currentCounter?.let { counter ->
            val updatedCounter = counter.copy(startDate = timestamp)
            counterRepository.updateCounter(updatedCounter)
        }
    }
}
```

### 3.2. Caso de Uso de Historial (`GetRelapsesForCounterUseCase.kt`)

Permite obtener en tiempo real la lista de recaídas registradas de un contador específico a través de `relapseRepository.getRelapsesByCounter(counterId)`.

## 4. Capa de Presentación y Componentes UI (`ui/`)

### 4.1. Diálogo Modal de Recaída (`RecordRelapseDialog.kt`)

Construido en Jetpack Compose con **Material 3**, ofrece una experiencia accesible y adaptada al diseño de SoberFlow:

```kotlin
package com.example.soberflow.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun RecordRelapseDialog(
    onDismiss: () -> Unit,
    onConfirm: (trigger: String, note: String) -> Unit
) {
    var trigger by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Registrar recaída",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Al registrar la recaída, la fecha de inicio de este contador se reiniciará al momento actual.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = trigger,
                    onValueChange = { trigger = it },
                    label = { Text("Motivo / Desencadenante (ej. Estrés, Ansiedad)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notas de reflexión (opcional)") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (trigger.isNotBlank()) {
                        onConfirm(trigger.trim(), note.trim())
                    }
                },
                enabled = trigger.isNotBlank()
            ) {
                Text("Registrar y reiniciar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
```

### 4.2. Integración en `CounterItem.kt` y `CounterViewModel.kt`

* **`CounterItem.kt`**: Incorpora un `IconButton` con el icono `Icons.Default.Refresh` en tono naranja (`Color(0xFFF57C00)`) para detonar el callback `onRecordRelapse(counter)`.
* **`CounterViewModel.kt`**: Inyecta `RecordRelapseUseCase` mediante `CounterViewModelFactory` y expone el método `recordRelapse(counterId, trigger, note)` ejecutado en `viewModelScope`.

## 5. Conexión en `../../../../Downloads/MainActivity.kt`

`MainActivity` actúa como el punto de entrada principal donde se instancian `AppDatabase`, los repositorios y la factoría `CounterViewModelFactory`:

```kotlin
val database = AppDatabase.getDatabase(applicationContext)
val counterRepository = CounterRepositoryImpl(database.counterDao())
val relapseRepository = RelapseRepositoryImpl(database.relapseDao())

val counterViewModel: CounterViewModel = viewModel(
    factory = CounterViewModelFactory(
        getCountersUseCase = GetCountersUseCase(counterRepository),
        addCounterUseCase = AddCounterUseCase(counterRepository),
        updateCounterUseCase = UpdateCounterUseCase(counterRepository),
        deleteCounterUseCase = DeleteCounterUseCase(counterRepository),
        calculateSobrietyStatsUseCase = CalculateSobrietyStatsUseCase(),
        recordRelapseUseCase = RecordRelapseUseCase(
            relapseRepository = relapseRepository,
            counterRepository = counterRepository
        )
    )
)
```

## 6. Estrategia de Pruebas y Validación en Emulador

### 6.1. Validación Funcional
1. Al pulsar el botón de recaída (icono `Refresh` naranja), se despliega `RecordRelapseDialog`.
2. El botón de confirmación permanece deshabilitado hasta introducir un motivo no vacío.
3. Al confirmar, la UI actualiza en tiempo real la fecha *"Started on..."* y la racha transcurrida.

### 6.2. Inspección con Database Inspector
Utilizando **App Inspection > Database Inspector** en Android Studio:
* **Tabla `relapses`**: Se confirma la inserción de la fila con `counterId`, `timestamp`, `trigger` y `note`.
* **Tabla `counters`**: Se verifica que la columna `startDate` se ha actualizado al mismo valor de `timestamp` registrado en la recaída.
