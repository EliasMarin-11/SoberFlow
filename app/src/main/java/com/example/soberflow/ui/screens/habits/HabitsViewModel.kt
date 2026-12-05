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