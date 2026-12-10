package com.example.soberflow.ui.screens.counter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.soberflow.data.local.entity.TrackingType
import com.example.soberflow.data.local.preferences.UserPreferencesRepository
import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.model.toDomain
import com.example.soberflow.domain.repository.CounterRepository
import com.example.soberflow.domain.repository.HabitRepository
import com.example.soberflow.domain.repository.RelapseRepository
import com.example.soberflow.domain.usecase.AddCounterUseCase
import com.example.soberflow.domain.usecase.CalculateSobrietyStatsUseCase
import com.example.soberflow.domain.usecase.DeleteCounterUseCase
import com.example.soberflow.domain.usecase.GetCountersUseCase
import com.example.soberflow.domain.usecase.RecordRelapseUseCase
import com.example.soberflow.domain.usecase.UpdateCounterUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * ViewModel que gestiona la navegación centrada en el Contador Activo (HU-11).
 * Mantiene un reloj en tiempo real (segundos, minutos, horas, días) y vincula
 * los hábitos y recaídas específicos del contador seleccionado.
 */
class CounterViewModel(
    getCountersUseCase: GetCountersUseCase,
    private val addCounterUseCase: AddCounterUseCase,
    private val updateCounterUseCase: UpdateCounterUseCase,
    private val deleteCounterUseCase: DeleteCounterUseCase,
    private val calculateSobrietyStatsUseCase: CalculateSobrietyStatsUseCase,
    private val recordRelapseUseCase: RecordRelapseUseCase,
    private val habitRepository: HabitRepository,
    private val relapseRepository: RelapseRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CounterUiState(isLoading = true))
    val uiState: StateFlow<CounterUiState> = _uiState.asStateFlow()

    private var habitsJob: Job? = null
    private var relapsesJob: Job? = null

    private val tickerFlow = flow {
        emit(System.currentTimeMillis())
        while (currentCoroutineContext().isActive) {
            delay(1000)
            emit(System.currentTimeMillis())
        }
    }

    init {
        viewModelScope.launch {
            combine(
                getCountersUseCase(),
                userPreferencesRepository.userPreferencesFlow,
                tickerFlow
            ) { countersList, userPreferences, currentTimeMillis ->
                val savedSelectedId = userPreferences.selectedCounterId

                val activeCounter = countersList.find { it.id == savedSelectedId }
                    ?: countersList.firstOrNull()

                val activeCounterId = activeCounter?.id

                val activeStats = activeCounter?.let {
                    calculateSobrietyStatsUseCase(it, currentTimeMillis)
                }

                val statsMap = countersList.associate { counter ->
                    counter.id to calculateSobrietyStatsUseCase(counter, currentTimeMillis)
                }

                Triple(countersList, activeCounter, Triple(activeStats, statsMap, activeCounterId))
            }.collect { (countersList, activeCounter, statsData) ->
                val (activeStats, statsMap, activeCounterId) = statsData

                val previousSelectedId = _uiState.value.selectedCounterId
                _uiState.value = _uiState.value.copy(
                    counters = countersList,
                    selectedCounterId = activeCounterId,
                    selectedCounter = activeCounter,
                    activeStats = activeStats,
                    statsMap = statsMap,
                    isLoading = false
                )

                if (activeCounterId != null && activeCounterId != previousSelectedId) {
                    observeHabitsAndRelapses(activeCounterId)
                }
            }
        }
    }

    private fun observeHabitsAndRelapses(counterId: Long) {
        habitsJob?.cancel()
        habitsJob = viewModelScope.launch {
            habitRepository.getHabitsByCounter(counterId).collect { habitEntities ->
                _uiState.value = _uiState.value.copy(
                    habits = habitEntities.map { it.toDomain() }
                )
            }
        }

        relapsesJob?.cancel()
        relapsesJob = viewModelScope.launch {
            relapseRepository.getRelapsesByCounter(counterId).collect { relapsesList ->
                _uiState.value = _uiState.value.copy(
                    relapses = relapsesList
                )
            }
        }
    }

    fun selectCounter(counterId: Long) {
        viewModelScope.launch {
            userPreferencesRepository.updateSelectedCounterId(counterId)
            observeHabitsAndRelapses(counterId)
        }
    }

    fun selectTab(tabIndex: Int) {
        _uiState.value = _uiState.value.copy(selectedTab = tabIndex)
    }

    fun toggleHabitCompletion(habitId: Long, currentStatus: Boolean) {
        viewModelScope.launch {
            habitRepository.toggleHabitCompletion(habitId, currentStatus)
        }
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
            val newId = addCounterUseCase(newCounter)
            if (newId > 0) {
                userPreferencesRepository.updateSelectedCounterId(newId)
            }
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
            val remaining = _uiState.value.counters.filter { it.id != counter.id }
            remaining.firstOrNull()?.let { nextCounter ->
                userPreferencesRepository.updateSelectedCounterId(nextCounter.id)
            }
        }
    }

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
    private val recordRelapseUseCase: RecordRelapseUseCase,
    private val habitRepository: HabitRepository,
    private val relapseRepository: RelapseRepository,
    private val userPreferencesRepository: UserPreferencesRepository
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
                recordRelapseUseCase,
                habitRepository,
                relapseRepository,
                userPreferencesRepository
            ) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
