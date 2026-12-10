package com.example.soberflow.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.soberflow.data.local.preferences.UserPreferencesRepository
import com.example.soberflow.domain.repository.CounterRepository
import com.example.soberflow.domain.repository.RelapseRepository
import com.example.soberflow.domain.usecase.CalculateSobrietyStatsUseCase
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import java.util.Locale

/**
 * ViewModel reactivo para la pantalla Dashboard (HU-04).
 * Escucha las emisiones de CounterRepository, RelapseRepository y UserPreferencesRepository
 * para calcular los totales globales del usuario respetando el flujo unidireccional de datos (UDF).
 */
class DashboardViewModel(
    counterRepository: CounterRepository,
    relapseRepository: RelapseRepository,
    userPreferencesRepository: UserPreferencesRepository,
    private val calculateSobrietyStatsUseCase: CalculateSobrietyStatsUseCase = CalculateSobrietyStatsUseCase()
) : ViewModel() {

    private val tickerFlow = flow {
        emit(System.currentTimeMillis())
        while (currentCoroutineContext().isActive) {
            delay(1000)
            emit(System.currentTimeMillis())
        }
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        counterRepository.getAllCounters(),
        relapseRepository.getAllRelapses(),
        userPreferencesRepository.userPreferencesFlow,
        tickerFlow
    ) { counters, relapses, userPreferences, currentTimeMillis ->
        var totalDays = 0L
        var totalMoneySaved = 0.0
        var totalMinutesSaved = 0L

        for (counter in counters) {
            val stats = calculateSobrietyStatsUseCase(counter, currentTimeMillis)
            totalDays += stats.timeElapsed.days
            totalMoneySaved += stats.totalMoneySaved
            totalMinutesSaved += stats.totalMinutesSaved
        }

        val currencySymbol = userPreferences.currency.symbol
        val formattedSavings = String.format(Locale.getDefault(), "%s%.2f", currencySymbol, totalMoneySaved)
        val totalHours = (totalMinutesSaved / 60).toInt()

        DashboardUiState(
            totalSobrietyDays = totalDays.toInt(),
            totalSavingsFormatted = formattedSavings,
            totalRecoveredHours = totalHours,
            totalRelapses = relapses.size,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState(isLoading = true)
    )
}

/**
 * Fábrica para la instanciación de DashboardViewModel inyectando sus dependencias.
 */
class DashboardViewModelFactory(
    private val counterRepository: CounterRepository,
    private val relapseRepository: RelapseRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val calculateSobrietyStatsUseCase: CalculateSobrietyStatsUseCase = CalculateSobrietyStatsUseCase()
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
            return DashboardViewModel(
                counterRepository,
                relapseRepository,
                userPreferencesRepository,
                calculateSobrietyStatsUseCase
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
