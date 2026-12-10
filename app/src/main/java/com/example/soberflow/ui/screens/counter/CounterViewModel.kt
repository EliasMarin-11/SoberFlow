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
import com.example.soberflow.domain.usecase.RecordRelapseUseCase
import com.example.soberflow.domain.usecase.UpdateCounterUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

data class CounterUiState(
    val counters: List<Counter> = emptyList(),
    val isLoading: Boolean = false,
    val activeStats: SobrietyStats? = null,
    val statsMap: Map<Long, SobrietyStats> = emptyMap()
)

class CounterViewModel(
    getCountersUseCase: GetCountersUseCase,
    private val addCounterUseCase: AddCounterUseCase,
    private val updateCounterUseCase: UpdateCounterUseCase,
    private val deleteCounterUseCase: DeleteCounterUseCase,
    private val calculateSobrietyStatsUseCase: CalculateSobrietyStatsUseCase,
    private val recordRelapseUseCase: RecordRelapseUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(CounterUiState(isLoading = true))
    val uiState: StateFlow<CounterUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            getCountersUseCase().collect { countersList ->
                _uiState.value = _uiState.value.copy(
                    counters = countersList,
                    isLoading = false
                )
                recalculateStats(countersList)
            }
        }

        viewModelScope.launch {
            while (isActive) {
                delay(1000.milliseconds)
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

        // Active stats correspond to the primary/first counter
        val firstCounterStats = counters.firstOrNull()?.let {
            newStatsMap[it.id]
        }

        _uiState.value = _uiState.value.copy(
            activeStats = firstCounterStats,
            statsMap = newStatsMap
        )
    }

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

    fun updateCounter(counter: Counter) {
        viewModelScope.launch {
            updateCounterUseCase(counter)
        }
    }

    fun deleteCounter(counter: Counter) {
        viewModelScope.launch {
            deleteCounterUseCase(counter)
        }
    }

    /**
     * Registra una recaída para el contador indicado y reinicia su fecha de sobriedad.
     */
    fun recordRelapse(counterId: Long, trigger: String, note: String) {
        viewModelScope.launch {
            recordRelapseUseCase(
                counterId = counterId,
                timestamp = System.currentTimeMillis(),
                trigger = trigger,
                note = note
            )
        }
    }
}

class CounterViewModelFactory(
    private val getCountersUseCase: GetCountersUseCase,
    private val addCounterUseCase: AddCounterUseCase,
    private val updateCounterUseCase: UpdateCounterUseCase,
    private val deleteCounterUseCase: DeleteCounterUseCase,
    private val calculateSobrietyStatsUseCase: CalculateSobrietyStatsUseCase,
    private val recordRelapseUseCase: RecordRelapseUseCase
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CounterViewModel::class.java)) {
            return CounterViewModel(
                getCountersUseCase,
                addCounterUseCase,
                updateCounterUseCase,
                deleteCounterUseCase,
                calculateSobrietyStatsUseCase,
                recordRelapseUseCase
            ) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}