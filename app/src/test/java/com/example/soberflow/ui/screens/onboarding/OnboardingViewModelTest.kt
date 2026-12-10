package com.example.soberflow.ui.screens.onboarding

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.soberflow.data.local.entity.HabitEntity
import com.example.soberflow.data.local.preferences.UserPreferencesRepository
import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.repository.CounterRepository
import com.example.soberflow.domain.repository.HabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = UnconfinedTestDispatcher()

    private class FakeCounterRepository : CounterRepository {
        val insertedCounters = mutableListOf<Counter>()
        override fun getAllCounters(): Flow<List<Counter>> = MutableStateFlow(insertedCounters)
        override suspend fun getCounterById(id: Long): Counter? = insertedCounters.find { it.id == id }
        override suspend fun insertCounter(counter: Counter): Long {
            insertedCounters.add(counter)
            return insertedCounters.size.toLong()
        }

        override suspend fun updateCounter(counter: Counter) {}
        override suspend fun deleteCounter(counter: Counter) {}
    }

    private class FakeHabitRepository : HabitRepository {
        val insertedHabits = mutableListOf<HabitEntity>()
        override fun getAllHabits(): Flow<List<HabitEntity>> = MutableStateFlow(insertedHabits)
        override fun getHabitsByCounter(counterId: Long): Flow<List<HabitEntity>> = MutableStateFlow(insertedHabits)
        override suspend fun toggleHabitCompletion(habitId: Long, currentStatus: Boolean) {}
        override suspend fun insertHabit(habit: HabitEntity): Long {
            insertedHabits.add(habit)
            return insertedHabits.size.toLong()
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createPreferencesRepository(scope: CoroutineScope): UserPreferencesRepository {
        val testFile = tempFolder.newFile("test_prefs_${System.nanoTime()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { testFile }
        )
        return UserPreferencesRepository(dataStore)
    }

    @Test
    fun stepNavigationAndValidationWorksCorrectly() = runTest {
        val counterRepo = FakeCounterRepository()
        val habitRepo = FakeHabitRepository()
        val prefsRepo = createPreferencesRepository(backgroundScope)

        val viewModel = OnboardingViewModel(counterRepo, habitRepo, prefsRepo)

        // Step 0 validation failure (empty reason)
        viewModel.nextStep()
        assertEquals(0, viewModel.uiState.value.currentStep)
        assertEquals("Por favor, escribe tu motivo para dar el primer paso.", viewModel.uiState.value.errorMessage)

        // Provide reason and advance to step 1
        viewModel.onReasonChanged("Estar sano y ahorrar dinero")
        viewModel.nextStep()
        assertEquals(1, viewModel.uiState.value.currentStep)

        // Step 1 validation failure (empty counterName)
        viewModel.nextStep()
        assertEquals(1, viewModel.uiState.value.currentStep)
        assertEquals("Ingresa el nombre del hábito o adicción que deseas superar.", viewModel.uiState.value.errorMessage)

        // Provide counter name and advance to step 2 and step 3
        viewModel.onCounterNameChanged("Alcohol")
        viewModel.nextStep()
        assertEquals(2, viewModel.uiState.value.currentStep)

        viewModel.onMonthlyCostChanged("150.00")
        viewModel.onDailyMinutesChanged("30")
        viewModel.nextStep()
        assertEquals(3, viewModel.uiState.value.currentStep)

        // Go back
        viewModel.previousStep()
        assertEquals(2, viewModel.uiState.value.currentStep)
    }

    @Test
    fun finishOnboardingInsertsCounterHabitsAndCompletesFirstLaunch() = runTest {
        val counterRepo = FakeCounterRepository()
        val habitRepo = FakeHabitRepository()
        val prefsRepo = createPreferencesRepository(backgroundScope)

        val viewModel = OnboardingViewModel(counterRepo, habitRepo, prefsRepo)

        viewModel.onReasonChanged("Salud")
        viewModel.onCounterNameChanged("Tabaco")
        viewModel.onMonthlyCostChanged("200")
        viewModel.onDailyMinutesChanged("45")
        viewModel.onHabitToggled("Paseo al aire libre")
        viewModel.onHabitToggled("Lectura de libros")

        viewModel.finishOnboarding()

        val state = viewModel.uiState.first { it.isCompleted }
        assertTrue(state.isCompleted)
        assertFalse(state.isLoading)

        assertEquals(1, counterRepo.insertedCounters.size)
        assertEquals("Tabaco", counterRepo.insertedCounters[0].name)
        assertEquals(200.0, counterRepo.insertedCounters[0].monthlyCost!!, 0.01)
        assertEquals(45, counterRepo.insertedCounters[0].dailyMinutes)

        assertEquals(2, habitRepo.insertedHabits.size)
    }
}
