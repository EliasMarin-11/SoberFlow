# Informe Técnico de Arquitectura: Cálculo Asíncrono de Sobriedad y Ahorros Financieros (HU-02)

## 1. Contexto del Sistema y Motivación de Ingeniería

La historia de usuario **HU-02** del sistema **SoberFlow** aborda la necesidad de procesar dinámicamente el progreso temporal y económico de los usuarios en proceso de sobriedad. En aplicaciones de seguimiento de hábitos y adicciones, la precisión visual del tiempo transcurrido (días, horas, minutos y segundos) junto con la cuantificación tangible del ahorro en euros (€) y el tiempo libre recuperado constituye un elemento motivacional de alto impacto psicológico.

Desde la perspectiva de la arquitectura de software móvil, calcular continuamente deltas de tiempo de alta frecuencia (1 Hz) e interpolar valores monetarios no debe comprometer la fluidez de la interfaz de usuario (Main Thread / UI Thread). Por ello, **HU-02** implementa una canalización reactiva y asíncrona delegada en **Kotlin Coroutines con `Dispatchers.IO`**, garantizando que todo procesamiento aritmético y acceso a estado ocurra de forma totalmente transparente e ininterrumpida.

---

## 2. Capa de Dominio: Objetos de Valor e Inmutabilidad

Para evitar la contaminación de la lógica de negocio con dependencias del framework de Android, la capa de dominio encapsula el resultado de los cálculos en dos **Value Objects** inmutables definidos en la ruta `domain/model/SobrietyStats.kt`.

### 2.1 Desglose de Modelos de Datos

- **`TimeElapsed`**: Representa la descomposición discreta del intervalo temporal desde la fecha de inicio del contador hasta el momento actual.
- **`SobrietyStats`**: Consolida la identificación del contador, el desglose temporal, la suma acumulada de dinero ahorrado en euros (`totalMoneySaved`) y los minutos totales recuperados (`totalMinutesSaved`).

```kotlin
package com.example.soberflow.domain.model

/**
 * Value object representing detailed elapsed time in sobriety.
 */
data class TimeElapsed(
    val days: Long = 0L,
    val hours: Long = 0L,
    val minutes: Long = 0L,
    val seconds: Long = 0L
)

/**
 * Value object holding calculated sobriety statistics including financial (€) and time savings.
 */
data class SobrietyStats(
    val counterId: Long = 0L,
    val counterName: String = "",
    val timeElapsed: TimeElapsed = TimeElapsed(),
    val totalMoneySaved: Double = 0.0,
    val totalMinutesSaved: Long = 0L
)
```

La elección de `data class` inmutables asegura la seguridad en entornos multihilo (*thread-safety*), ya que cualquier emisión de nuevo estado en la arquitectura UDF requiere la instanciación de una nueva copia, evitando condiciones de carrera (*race conditions*).

---

## 3. Motor de Cálculo Asíncrono (`CalculateSobrietyStatsUseCase`)

El caso de uso `CalculateSobrietyStatsUseCase` constituye el núcleo matemático de **HU-02**. Su función principal es transformar una entidad `Counter` y una marca de tiempo (`timestamp`) en una estructura `SobrietyStats` procesada explícitamente en el hilo de E/S (`Dispatchers.IO`).

### 3.1 Especificación de la Lógica Matemática

1. **Diferencia de Tiempo Absoluta**:
   Calcula la diferencia en milisegundos entre el instante actual y la fecha de inicio (`startDate`), previniendo valores negativos ante desajustes del reloj del dispositivo mediante `coerceAtLeast(0L)`:
   $$\Delta t = \max(0, t_{\text{actual}} - t_{\text{inicio}})$$

2. **Descomposición Temporal Discreta**:
   - $\text{Segundos} = (\Delta t / 1000) \pmod{60}$
   - $\text{Minutos} = (\Delta t / (1000 \times 60)) \pmod{60}$
   - $\text{Horas} = (\Delta t / (1000 \times 60 \times 60)) \pmod{24}$
   - $\text{Días} = \Delta t / (1000 \times 60 \times 60 \times 24)$

3. **Cálculo Continuo de Ahorro Monetario (€)**:
   Se calcula la fracción decimal continua de días transcurridos para evitar saltos bruscos en el acumulado monetario:
   $$\text{Días}_{\text{fracción}} = \frac{\Delta t}{1000 \times 60 \times 60 \times 24}$$
   El costo diario se deriva dividiendo la estimación mensual entre la constante astronómica media de días por mes ($30.4375$):
   $$\text{Costo Diario} = \frac{\text{monthlyCost}}{30.4375}$$
   $$\text{Dinero Ahorrado (€)} = \text{Días}_{\text{fracción}} \times \text{Costo Diario}$$

4. **Tiempo Libre Ganado**:
   $$\text{Minutos Ahorrados} = \lfloor \text{Días}_{\text{fracción}} \times \text{dailyMinutes} \rfloor$$

### 3.2 Código de Implementación del Caso de Uso

```kotlin
package com.example.soberflow.domain.usecase

import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.model.SobrietyStats
import com.example.soberflow.domain.model.TimeElapsed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case that asynchronously calculates elapsed time, financial savings (€),
 * and time saved for a given sobriety counter on Dispatchers.IO.
 */
class CalculateSobrietyStatsUseCase {

    suspend operator fun invoke(
        counter: Counter,
        currentTimeMillis: Long = System.currentTimeMillis()
    ): SobrietyStats = withContext(Dispatchers.IO) {
        val diffMillis = (currentTimeMillis - counter.startDate).coerceAtLeast(0L)

        // Time breakdown calculations
        val seconds = (diffMillis / 1000) % 60
        val minutes = (diffMillis / (1000 * 60)) % 60
        val hours = (diffMillis / (1000 * 60 * 60)) % 24
        val days = diffMillis / (1000 * 60 * 60 * 24)

        val timeElapsed = TimeElapsed(
            days = days,
            hours = hours,
            minutes = minutes,
            seconds = seconds
        )

        // Fractional days for continuous financial and time calculations
        val totalDaysFraction = diffMillis.toDouble() / (1000.0 * 60.0 * 60.0 * 24.0)

        // Financial savings (€) based on monthly cost (assuming 30.4375 average days/month)
        val dailyCost = counter.monthlyCost?.let { it / 30.4375 } ?: 0.0
        val moneySaved = totalDaysFraction * dailyCost

        // Time savings in total minutes gained
        val minutesSaved = (totalDaysFraction * (counter.dailyMinutes ?: 0)).toLong()

        SobrietyStats(
            counterId = counter.id,
            counterName = counter.name,
            timeElapsed = timeElapsed,
            totalMoneySaved = moneySaved,
            totalMinutesSaved = minutesSaved
        )
    }
}
```

---

## 4. Pipeline Reactivo en ViewModel y Ticker de Segundos en Vivo

Para reflejar el segundero en vivo en tiempo real, `CounterViewModel` orquesta dos tareas concurrentes estructuradas dentro del `viewModelScope`.

### 4.1 Arquitectura del Ticker Reactivo

1. **Recolección de Flujo de Datos (Room)**: Observa los cambios en los contadores persistidos en base de datos.
2. **Bucle Ticker Continuo (1 Hz)**: Una corrutina secundaria ejecuta un bucle `while (isActive)` amortiguado con `delay(1000L)`. Cada segundo revalida la lista de contadores y recalcula asíncronamente las métricas asociadas.

```kotlin
package com.example.soberflow.ui.screens.counter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.soberflow.data.local.entity.TrackingType
import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.model.SobrietyStats
import com.example.soberflow.domain.usecase.AddCounterUseCase
import com.example.soberflow.domain.usecase.CalculateSobrietyStatsUseCase
import com.example.soberflow.domain.usecase.DeleteCounterUseCase
import com.example.soberflow.domain.usecase.GetCountersUseCase
import com.example.soberflow.domain.usecase.UpdateCounterUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Immutable UI state for the Sobriety Counter screen, including calculated stats (€ savings & timer).
 */
data class CounterUiState(
    val counters: List<Counter> = emptyList(),
    val activeStats: SobrietyStats? = null,
    val statsMap: Map<Long, SobrietyStats> = emptyMap(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class CounterViewModel(
    getCountersUseCase: GetCountersUseCase,
    private val addCounterUseCase: AddCounterUseCase,
    private val updateCounterUseCase: UpdateCounterUseCase,
    private val deleteCounterUseCase: DeleteCounterUseCase,
    private val calculateSobrietyStatsUseCase: CalculateSobrietyStatsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(CounterUiState(isLoading = true))
    val uiState: StateFlow<CounterUiState> = _uiState.asStateFlow()

    init {
        // Observe counters flow and trigger continuous stats calculation loop
        viewModelScope.launch {
            getCountersUseCase().collect { countersList ->
                _uiState.value = _uiState.value.copy(
                    counters = countersList,
                    isLoading = false
                )
                recalculateStats(countersList)
            }
        }

        // Timer ticker coroutine updating stats every second
        viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                recalculateStats(_uiState.value.counters)
            }
        }
    }

    private suspend fun recalculateStats(counters: List<Counter>) {
        if (counters.isEmpty()) {
            _uiState.value = _uiState.value.copy(
                activeStats = null,
                statsMap = emptyMap()
            )
            return
        }

        val newStatsMap = mutableMapOf<Long, SobrietyStats>()
        for (counter in counters) {
            val stats = calculateSobrietyStatsUseCase(counter)
            newStatsMap[counter.id] = stats
        }

        val firstCounterStats = counters.firstOrNull()?.let { newStatsMap[it.id] }

        _uiState.value = _uiState.value.copy(
            activeStats = firstCounterStats,
            statsMap = newStatsMap
        )
    }

    // CRUD functions omitted for brevity...
}
```

---

## 5. Integración en la Interfaz de Usuario Declarativa (`SobrietyStatsCard`)

La visualización del contador de alta frecuencia y los chips de métricas se implementa mediante el componente de Compose `SobrietyStatsCard.kt`.

### 5.1 Descomposición de Componentes de UI

- **`TimeUnitDisplay`**: Renderiza cada unidad de tiempo (Días, Horas, Minutos, Segundos) utilizando la fuente tipográfica en negrita con formateo de dos dígitos (`%02d`).
- **`SavingsChip`**: Presenta el acumulado financiero formateado en euros (`%.2f €`) y el tiempo recuperado en horas y minutos (`Xh Ym`).

```kotlin
@Composable
fun SobrietyStatsCard(
    stats: SobrietyStats,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stats.counterName.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = EmeraldAccent,
                letterSpacing = 1.4.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Live Timer Display (Days, Hours, Minutes, Seconds)
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Bottom
            ) {
                TimeUnitDisplay(value = stats.timeElapsed.days, label = "DAYS")
                TimerSeparator()
                TimeUnitDisplay(value = stats.timeElapsed.hours, label = "HRS")
                TimerSeparator()
                TimeUnitDisplay(value = stats.timeElapsed.minutes, label = "MIN")
                TimerSeparator()
                TimeUnitDisplay(value = stats.timeElapsed.seconds, label = "SEC")
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Savings Chips (€ Money & Time)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val formattedMoney = String.format(Locale.getDefault(), "%.2f €", stats.totalMoneySaved)
                SavingsChip(
                    label = "Saved",
                    value = formattedMoney,
                    backgroundColor = EmeraldAccent.copy(alpha = 0.1f),
                    contentColor = EmeraldAccent,
                    modifier = Modifier.weight(1f)
                )

                val hoursSaved = stats.totalMinutesSaved / 60
                val minsSaved = stats.totalMinutesSaved % 60
                val timeSavedText = if (hoursSaved > 0) "${hoursSaved}h ${minsSaved}m" else "${minsSaved}m"

                SavingsChip(
                    label = "Time Gained",
                    value = timeSavedText,
                    backgroundColor = Color(0xFFF0F4F8),
                    contentColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
```

---

## 6. Rendimiento, Ciclo de Vida y Casos Borde

### 6.1 Eficiencia Energética y Cancelación Automática
El ciclo del ticker en `CounterViewModel` está estrictamente vinculado a `viewModelScope`. Cuando la pantalla es destruida o el usuario navega a otra sección de la aplicación donde el ViewModel es despejado, la corrutina se cancela automáticamente debido a la comprobación del indicador `isActive` y la finalización del ámbito de ViewModel, evitando cualquier fuga de memoria o consumo de batería residual en segundo plano.

### 6.2 Matriz de Robustez Técnica

| Caso Borde / Escenario | Riesgo Potencial | Solución Técnica Implementada |
| :--- | :--- | :--- |
| **Fecha de Inicio Futura / Reloj Desajustado** | Deltas de tiempo negativos o desbordamientos aritméticos. | Uso de `.coerceAtLeast(0L)` sobre la diferencia de milisegundos. |
| **Lista de Contadores Vacía** | Excepción por elemento no encontrado al acceder al contador activo. | Verificación defensiva `if (counters.isEmpty())` resguardando `activeStats = null`. |
| **Costo Mensual / Minutos Nulos** | Error de cálculo `NullPointerException` o valores no numéricos (`NaN`). | Expresión segura `counter.monthlyCost?.let { it / 30.4375 } ?: 0.0`. |
| **Recomposición de UI Desmedida** | Caída de frames por actualizaciones continuas de 1 Hz. | Aislamiento del ticker en estado inmutable `StateFlow` y composición fina de Jetpack Compose. |

---

## 7. Conclusión

La arquitectura de **HU-02** proporciona una solución sólida, eficiente y mantenible para el cálculo dinámico de sobriedad y ahorros en **SoberFlow**. Gracias al desacoplamiento en la capa de dominio con `CalculateSobrietyStatsUseCase`, el procesamiento asíncrono sobre `Dispatchers.IO` y la integración reactiva con Jetpack Compose, el sistema ofrece una experiencia visual fluida con actualización en tiempo real manteniendo la máxima eficiencia de recursos en dispositivos móviles Android.
