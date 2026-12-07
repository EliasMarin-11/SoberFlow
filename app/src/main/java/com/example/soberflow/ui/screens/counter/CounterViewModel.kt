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

data class CounterUiState(
    val counters: List<Counter> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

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
}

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