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

/**
 * ViewModel que gestiona el flujo del asistente de onboarding (FTUE).
 */
class OnboardingViewModel(
    private val counterRepository: CounterRepository,
    private val habitRepository: HabitRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onReasonChanged(reason: String) {
        _uiState.value = _uiState.value.copy(
            reason = reason,
            errorMessage = null
        )
    }

    fun onCounterNameChanged(name: String) {
        _uiState.value = _uiState.value.copy(
            counterName = name,
            errorMessage = null
        )
    }

    fun onMonthlyCostChanged(cost: String) {
        if (cost.isEmpty() || cost.matches(Regex("^\\d*(\\.\\d{0,2})?$"))) {
            _uiState.value = _uiState.value.copy(
                monthlyCostStr = cost,
                errorMessage = null
            )
        }
    }

    fun onDailyMinutesChanged(minutes: String) {
        if (minutes.isEmpty() || minutes.all { it.isDigit() }) {
            _uiState.value = _uiState.value.copy(
                dailyMinutesStr = minutes,
                errorMessage = null
            )
        }
    }

    fun onHabitToggled(habitTitle: String) {
        val currentSelected = _uiState.value.selectedHabits.toMutableList()
        if (currentSelected.contains(habitTitle)) {
            currentSelected.remove(habitTitle)
        } else {
            currentSelected.add(habitTitle)
        }
        _uiState.value = _uiState.value.copy(
            selectedHabits = currentSelected,
            errorMessage = null
        )
    }

    fun onCustomHabitInputChanged(input: String) {
        _uiState.value = _uiState.value.copy(
            customHabitInput = input,
            errorMessage = null
        )
    }

    fun addCustomHabit() {
        val input = _uiState.value.customHabitInput.trim()
        if (input.isBlank()) return

        val currentAvailable = _uiState.value.availableHabits.toMutableList()
        if (!currentAvailable.contains(input)) {
            currentAvailable.add(input)
        }

        val currentSelected = _uiState.value.selectedHabits.toMutableList()
        if (!currentSelected.contains(input)) {
            currentSelected.add(input)
        }

        _uiState.value = _uiState.value.copy(
            availableHabits = currentAvailable,
            selectedHabits = currentSelected,
            customHabitInput = ""
        )
    }

    fun nextStep() {
        val currentState = _uiState.value
        when (currentState.currentStep) {
            0 -> {
                if (currentState.reason.isBlank()) {
                    _uiState.value = currentState.copy(
                        errorMessage = "Por favor, escribe tu motivo para dar el primer paso."
                    )
                    return
                }
            }
            1 -> {
                if (currentState.counterName.isBlank()) {
                    _uiState.value = currentState.copy(
                        errorMessage = "Ingresa el nombre del hábito o adicción que deseas superar."
                    )
                    return
                }
            }
            2 -> {
                // Campos opcionales de finanzas/tiempo
            }
        }

        if (currentState.currentStep < 3) {
            _uiState.value = currentState.copy(
                currentStep = currentState.currentStep + 1,
                errorMessage = null
            )
        }
    }

    fun previousStep() {
        val currentState = _uiState.value
        if (currentState.currentStep > 0) {
            _uiState.value = currentState.copy(
                currentStep = currentState.currentStep - 1,
                errorMessage = null
            )
        }
    }

    fun finishOnboarding() {
        val currentState = _uiState.value

        if (currentState.counterName.isBlank()) {
            _uiState.value = currentState.copy(
                currentStep = 1,
                errorMessage = "Por favor, especifica un nombre para tu contador."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            val monthlyCost = currentState.monthlyCostStr.toDoubleOrNull()
            val dailyMinutes = currentState.dailyMinutesStr.toIntOrNull()

            // 1. Guardar el primer contador de sobriedad
            val counter = Counter(
                name = currentState.counterName.trim(),
                startDate = System.currentTimeMillis(),
                monthlyCost = monthlyCost,
                dailyMinutes = dailyMinutes
            )
            val counterId = counterRepository.insertCounter(counter)

            // 2. Guardar los hábitos de reemplazo seleccionados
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

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                isCompleted = true
            )
        }
    }
}

/**
 * Fábrica para instanciar OnboardingViewModel con sus repositorios requeridos.
 */
class OnboardingViewModelFactory(
    private val counterRepository: CounterRepository,
    private val habitRepository: HabitRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(OnboardingViewModel::class.java)) {
            return OnboardingViewModel(
                counterRepository,
                habitRepository,
                userPreferencesRepository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
