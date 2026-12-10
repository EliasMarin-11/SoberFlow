package com.example.soberflow

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.soberflow.data.local.AppDatabase
import com.example.soberflow.data.repository.CounterRepositoryImpl
import com.example.soberflow.data.repository.RelapseRepositoryImpl
import com.example.soberflow.domain.usecase.AddCounterUseCase
import com.example.soberflow.domain.usecase.CalculateSobrietyStatsUseCase
import com.example.soberflow.domain.usecase.DeleteCounterUseCase
import com.example.soberflow.domain.usecase.GetCountersUseCase
import com.example.soberflow.domain.usecase.RecordRelapseUseCase
import com.example.soberflow.domain.usecase.UpdateCounterUseCase
import com.example.soberflow.ui.screens.counter.CounterScreen
import com.example.soberflow.ui.screens.counter.CounterViewModel
import com.example.soberflow.ui.screens.counter.CounterViewModelFactory
import com.example.soberflow.ui.theme.MyApplicationCloneTheme

/**
 * Actividad principal de SoberFlow.
 * Utiliza [MyApplicationCloneTheme] (el tema definido en ui/theme/Theme.kt)
 * e inicializa la arquitectura de Contadores y Recaídas (HU-01 / HU-03).
 */
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Instancia de la base de datos Room y repositorios
        val database = AppDatabase.getDatabase(applicationContext)
        val counterRepository = CounterRepositoryImpl(database.counterDao())
        val relapseRepository = RelapseRepositoryImpl(database.relapseDao())

        setContent {
            // Usa el tema de la aplicación configurado en el proyecto
            MyApplicationCloneTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // 2. ViewModel principal de contadores y recaídas (HU-01 / HU-03)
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

                    // 3. Renderiza la pantalla principal de Contadores
                    CounterScreen(
                        viewModel = counterViewModel
                    )
                }
            }
        }
    }
}
