package com.example.soberflow

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.soberflow.data.local.AppDatabase
import com.example.soberflow.data.repository.CounterRepositoryImpl
import com.example.soberflow.data.repository.HabitRepositoryImpl
import com.example.soberflow.data.repository.RelapseRepositoryImpl
import com.example.soberflow.domain.usecase.AddCounterUseCase
import com.example.soberflow.domain.usecase.CalculateSobrietyStatsUseCase
import com.example.soberflow.domain.usecase.DeleteCounterUseCase
import com.example.soberflow.domain.usecase.GetCountersUseCase
import com.example.soberflow.domain.usecase.RecordRelapseUseCase
import com.example.soberflow.domain.usecase.UpdateCounterUseCase
import com.example.soberflow.security.BiometricAuthManager
import com.example.soberflow.security.BiometricAuthStatus
import com.example.soberflow.ui.navigation.AppNavigation
import com.example.soberflow.ui.screens.biometric.BiometricGateState
import com.example.soberflow.ui.screens.biometric.BiometricLockScreen
import com.example.soberflow.ui.screens.biometric.BiometricLockViewModel
import com.example.soberflow.ui.screens.biometric.BiometricLockViewModelFactory
import com.example.soberflow.ui.screens.counter.CounterViewModel
import com.example.soberflow.ui.screens.counter.CounterViewModelFactory
import com.example.soberflow.ui.screens.dashboard.DashboardViewModel
import com.example.soberflow.ui.screens.dashboard.DashboardViewModelFactory
import com.example.soberflow.ui.screens.onboarding.OnboardingScreen
import com.example.soberflow.ui.screens.onboarding.OnboardingViewModel
import com.example.soberflow.ui.screens.onboarding.OnboardingViewModelFactory
import com.example.soberflow.ui.screens.settings.SettingsViewModel
import com.example.soberflow.ui.screens.settings.SettingsViewModelFactory
import com.example.soberflow.ui.theme.EmeraldAccent
import com.example.soberflow.ui.theme.MyApplicationCloneTheme

/**
 * Actividad principal de SoberFlow.
 * Gestiona el ciclo de vida, el portón biométrico (HU-08) y la navegación (TECH-02).
 */
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Instancia del gestor biométrico nativo
        val biometricAuthManager = BiometricAuthManager(this)

        // 2. Base de datos Room y repositorios
        val database = AppDatabase.getDatabase(applicationContext)

        val counterRepository = CounterRepositoryImpl(database.counterDao())
        val relapseRepository = RelapseRepositoryImpl(database.relapseDao())
        val habitRepository = HabitRepositoryImpl(database.habitDao())

        setContent {
            MyApplicationCloneTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val soberFlowApp = application as? SoberFlowApp
                        ?: error("SoberFlowApp no está configurado en AndroidManifest.xml")

                    val userPreferences by soberFlowApp.userPreferencesRepository.userPreferencesFlow
                        .collectAsState(initial = null)

                    val prefs = userPreferences
                    if (prefs == null) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = EmeraldAccent)
                        }
                    } else if (prefs.isFirstLaunch) {
                        val onboardingViewModel: OnboardingViewModel = viewModel(
                            factory = OnboardingViewModelFactory(
                                counterRepository = counterRepository,
                                habitRepository = habitRepository,
                                userPreferencesRepository = soberFlowApp.userPreferencesRepository
                            )
                        )

                        val onboardingUiState by onboardingViewModel.uiState.collectAsState()

                        OnboardingScreen(
                            uiState = onboardingUiState,
                            onReasonChanged = onboardingViewModel::onReasonChanged,
                            onCounterNameChanged = onboardingViewModel::onCounterNameChanged,
                            onMonthlyCostChanged = onboardingViewModel::onMonthlyCostChanged,
                            onDailyMinutesChanged = onboardingViewModel::onDailyMinutesChanged,
                            onHabitToggled = onboardingViewModel::onHabitToggled,
                            onCustomHabitInputChanged = onboardingViewModel::onCustomHabitInputChanged,
                            onAddCustomHabit = onboardingViewModel::addCustomHabit,
                            onNextStep = onboardingViewModel::nextStep,
                            onPreviousStep = onboardingViewModel::previousStep,
                            onFinishOnboarding = onboardingViewModel::finishOnboarding
                        )
                    } else {
                        // 3. ViewModel de bloqueo biométrico (parámetro: preferencesRepository)
                        val biometricLockViewModel: BiometricLockViewModel = viewModel(
                            factory = BiometricLockViewModelFactory(
                                preferencesRepository = soberFlowApp.userPreferencesRepository
                            )
                        )

                        val biometricState by biometricLockViewModel.state.collectAsState()

                        // 4. ViewModel principal de Contadores y Recaídas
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
                                ),
                                habitRepository = habitRepository,
                                relapseRepository = relapseRepository,
                                userPreferencesRepository = soberFlowApp.userPreferencesRepository
                            )
                        )

                        // 5. ViewModel de Dashboard (HU-04)
                        val dashboardViewModel: DashboardViewModel = viewModel(
                            factory = DashboardViewModelFactory(
                                counterRepository = counterRepository,
                                relapseRepository = relapseRepository,
                                userPreferencesRepository = soberFlowApp.userPreferencesRepository
                            )
                        )

                        // 6. ViewModel de Ajustes (parámetro: userPreferencesRepository)
                        val settingsViewModel: SettingsViewModel = viewModel(
                            factory = SettingsViewModelFactory(
                                preferencesRepository = soberFlowApp.userPreferencesRepository
                            )
                        )

                        // 7. Control de flujo del portón biométrico
                        when (val state = biometricState) {

                            is BiometricGateState.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = EmeraldAccent)
                                }
                            }

                            is BiometricGateState.Locked -> {
                                LaunchedEffect(Unit) {
                                    if (
                                        biometricAuthManager.canAuthenticate() ==
                                        BiometricAuthStatus.AVAILABLE
                                    ) {
                                        biometricAuthManager.authenticate(
                                            title = "Autenticación requerida",
                                            subtitle = "Desbloquea SoberFlow para continuar",
                                            negativeButtonText = "Cancelar",
                                            onResult = { result ->
                                                biometricLockViewModel.onAuthResult(result)
                                            }
                                        )
                                    }
                                }

                                BiometricLockScreen(
                                    errorMessage = state.errorMessage,
                                    onUnlockClick = {
                                        biometricAuthManager.authenticate(
                                            title = "Autenticación requerida",
                                            subtitle = "Desbloquea SoberFlow para continuar",
                                            negativeButtonText = "Cancelar",
                                            onResult = { result ->
                                                biometricLockViewModel.onAuthResult(result)
                                            }
                                        )
                                    }
                                )
                            }

                            is BiometricGateState.Unlocked -> {
                                // Carga la navegación principal con barra de pestañas inferior
                                AppNavigation(
                                    counterViewModel = counterViewModel,
                                    dashboardViewModel = dashboardViewModel,
                                    settingsViewModel = settingsViewModel,
                                    biometricAuthStatus = biometricAuthManager.canAuthenticate()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}