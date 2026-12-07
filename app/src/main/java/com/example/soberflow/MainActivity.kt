package com.example.soberflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.soberflow.data.local.AppDatabase
import com.example.soberflow.data.local.entity.HabitEntity
import com.example.soberflow.data.repository.HabitRepositoryImpl
import com.example.soberflow.ui.screens.habits.HabitsScreen
import com.example.soberflow.ui.screens.habits.HabitsViewModel
import com.example.soberflow.ui.screens.habits.HabitsViewModelFactory
import com.example.soberflow.ui.theme.BackgroundLight
import com.example.soberflow.ui.theme.MyApplicationCloneTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Instanciar Base de Datos y Repositorio
        val db = AppDatabase.getDatabase(applicationContext)
        val habitRepository = HabitRepositoryImpl(db.habitDao())

        // 2. Insertar hábitos de prueba si la BD está vacía
        lifecycleScope.launch {
            val dao = db.habitDao()
            dao.insertHabit(
                HabitEntity(
                    id = 1L,
                    counterId = 1L,
                    title = "Beber 2L de agua",
                    description = "Hidratación",
                    frequencyDays = "1,2,3,4,5,6,7",
                    isCompletedToday = false,
                    streakDays = 4,
                ),
            )
            dao.insertHabit(
                HabitEntity(
                    id = 2L,
                    counterId = 1L,
                    title = "Caminar 30 min",
                    description = "Ejercicio",
                    frequencyDays = "1,2,3,4,5,6,7",
                    isCompletedToday = true,
                    streakDays = 8,
                ),
            )
        }

        // 3. Crear ViewModel mediante su Factory
        val viewModel: HabitsViewModel by viewModels {
            HabitsViewModelFactory(habitRepository)
        }

        setContent {
            MyApplicationCloneTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BackgroundLight,
                ) {
                    HabitsScreen(viewModel = viewModel)
                }
            }
        }
    }
}
