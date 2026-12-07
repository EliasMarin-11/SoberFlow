package com.example.soberflow

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.example.soberflow.data.local.AppDatabase
import com.example.soberflow.data.local.entity.HabitEntity
import com.example.soberflow.data.repository.HabitRepositoryImpl
import com.example.soberflow.security.BiometricAuthManager
import com.example.soberflow.security.BiometricAuthResult
import com.example.soberflow.security.BiometricAuthStatus
import com.example.soberflow.ui.screens.biometric.BiometricGateState
import com.example.soberflow.ui.screens.biometric.BiometricLockScreen
import com.example.soberflow.ui.screens.biometric.BiometricLockViewModel
import com.example.soberflow.ui.screens.biometric.BiometricLockViewModelFactory
import com.example.soberflow.ui.screens.habits.HabitsViewModel
import com.example.soberflow.ui.screens.habits.HabitsViewModelFactory
import com.example.soberflow.ui.screens.settings.SettingsScreen
import com.example.soberflow.ui.screens.settings.SettingsViewModel
import com.example.soberflow.ui.screens.settings.SettingsViewModelFactory
import com.example.soberflow.ui.theme.MyApplicationCloneTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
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

        val preferencesRepository = (application as SoberFlowApp).userPreferencesRepository
        val biometricViewModel: BiometricLockViewModel by viewModels {
            BiometricLockViewModelFactory(preferencesRepository)
        }
        val settingsViewModel: SettingsViewModel by viewModels {
            SettingsViewModelFactory(preferencesRepository)
        }

        setContent {
            MyApplicationCloneTheme {
                val biometricAuthManager = remember { BiometricAuthManager(this) }
                val gateState by biometricViewModel.state.collectAsState()

                val triggerAuth = {
                    val status = biometricAuthManager.canAuthenticate()
                    if (status == BiometricAuthStatus.AVAILABLE) {
                        biometricAuthManager.authenticate(
                            title = "SoberFlow bloqueado",
                            subtitle = "Autentícate para continuar",
                            negativeButtonText = "Cancelar",
                            onResult = { result ->
                                biometricViewModel.onAuthResult(result)
                            }
                        )
                    } else {
                        val reason = when (status) {
                            BiometricAuthStatus.NOT_ENROLLED -> "No hay datos biométricos registrados."
                            BiometricAuthStatus.NO_HARDWARE -> "El dispositivo no cuenta con hardware biométrico."
                            else -> "Seguridad biométrica no disponible."
                        }
                        biometricViewModel.onAuthResult(BiometricAuthResult.Unavailable(reason))
                    }
                }

                when (val state = gateState) {
                    is BiometricGateState.Loading -> {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is BiometricGateState.Locked -> {
                        LaunchedEffect(Unit) {
                            triggerAuth()
                        }
                        BiometricLockScreen(
                            errorMessage = state.errorMessage,
                            onUnlockClick = { triggerAuth() }
                        )
                    }
                    is BiometricGateState.Unlocked -> {
                        val settingsUiState by settingsViewModel.uiState.collectAsState()
                        val biometricStatus = remember { biometricAuthManager.canAuthenticate() }
                        SettingsScreen(
                            uiState = settingsUiState,
                            biometricStatus = biometricStatus,
                            onCurrencySelected = { currency -> settingsViewModel.onCurrencySelected(currency) },
                            onBiometricToggled = { enabled, status -> settingsViewModel.onBiometricToggled(enabled, status) },
                            onNotificationTimeSelected = { hour, minute -> settingsViewModel.onNotificationTimeSelected(hour, minute) },
                            onStatusMessageShown = { settingsViewModel.onStatusMessageShown() }
                        )
                    }
                }
            }
        }
    }
}
