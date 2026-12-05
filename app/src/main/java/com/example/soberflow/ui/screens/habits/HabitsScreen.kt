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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soberflow.domain.model.Habit
import com.example.soberflow.ui.components.HabitItem
import com.example.soberflow.ui.components.HabitProgressBar
import com.example.soberflow.ui.theme.BackgroundLight
import com.example.soberflow.ui.theme.EmeraldAccent
import com.example.soberflow.ui.theme.MyApplicationCloneTheme
import com.example.soberflow.ui.theme.TextPrimary
import com.example.soberflow.ui.theme.TextSecondary

/**
 * Pantalla principal para el seguimiento diario de hábitos.
 * Ensambla la tarjeta hero de progreso (HabitProgressBar) y la lista reactiva (HabitItem).
 * Cumple con accesibilidad WCAG 2.1 AA y el modelo de estado UDF con StateFlow.
 */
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

        // Encabezado visual estilo SoberFlow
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

        // Tarjeta Hero con la barra de progreso animada
        HabitProgressBar(
            completedCount = state.completedCount,
            totalCount = state.totalCount,
            progressFraction = state.progressFraction
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Manejo de estados de interfaz (Carga, Vacío y Lista)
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

