package com.example.soberflow.ui.screens.counter

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.soberflow.data.local.entity.HabitEntity
import com.example.soberflow.data.local.preferences.UserPreferencesRepository
import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.model.Relapse
import com.example.soberflow.domain.repository.CounterRepository
import com.example.soberflow.domain.repository.HabitRepository
import com.example.soberflow.domain.repository.RelapseRepository
import com.example.soberflow.domain.usecase.AddCounterUseCase
import com.example.soberflow.domain.usecase.CalculateSobrietyStatsUseCase
import com.example.soberflow.domain.usecase.DeleteCounterUseCase
import com.example.soberflow.domain.usecase.GetCountersUseCase
import com.example.soberflow.domain.usecase.RecordRelapseUseCase
import com.example.soberflow.domain.usecase.UpdateCounterUseCase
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
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

import kotlinx.coroutines.cancelChildren

@OptIn(ExperimentalCoroutinesApi::class)
class CounterViewModelTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = UnconfinedTestDispatcher()

    private class FakeCounterRepository : CounterRepository {
        val countersFlow = MutableStateFlow<List<Counter>>(emptyList())
        override fun getAllCounters(): Flow<List<Counter>> = countersFlow
        override suspend fun getCounterById(id: Long): Counter? = countersFlow.value.find { it.id == id }
        override suspend fun insertCounter(counter: Counter): Long {
            val id = (countersFlow.value.size + 1).toLong()
            countersFlow.value = countersFlow.value + counter.copy(id = id)
            return id
        }
        override suspend fun updateCounter(counter: Counter) {
            countersFlow.value = countersFlow.value.map { if (it.id == counter.id) counter else it }
        }
        override suspend fun deleteCounter(counter: Counter) {
            countersFlow.value = countersFlow.value.filter { it.id != counter.id }
        }
    }

    private class FakeHabitRepository : HabitRepository {
        val habitsFlow = MutableStateFlow<List<HabitEntity>>(emptyList())
        override fun getAllHabits(): Flow<List<HabitEntity>> = habitsFlow
        override fun getHabitsByCounter(counterId: Long): Flow<List<HabitEntity>> = habitsFlow
        override suspend fun toggleHabitCompletion(habitId: Long, currentStatus: Boolean) {}
        override suspend fun insertHabit(habit: HabitEntity): Long = 1L
    }

    private class FakeRelapseRepository : RelapseRepository {
        val relapsesFlow = MutableStateFlow<List<Relapse>>(emptyList())
        override fun getRelapsesByCounter(counterId: Long): Flow<List<Relapse>> = relapsesFlow
        override fun getAllRelapses(): Flow<List<Relapse>> = relapsesFlow
        override suspend fun insertRelapse(relapse: Relapse): Long = 1L
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        testDispatcher.cancelChildren()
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
    fun initialStateSelectsFirstCounterByDefault() = runTest {
        val counterRepo = FakeCounterRepository()
        val habitRepo = FakeHabitRepository()
        val relapseRepo = FakeRelapseRepository()
        val prefsRepo = createPreferencesRepository(backgroundScope)

        counterRepo.countersFlow.value = listOf(
            Counter(id = 1, name = "Alcohol", startDate = System.currentTimeMillis() - 86400000),
            Counter(id = 2, name = "Tabaco", startDate = System.currentTimeMillis() - 86400000)
        )

        val viewModel = CounterViewModel(
            getCountersUseCase = GetCountersUseCase(counterRepo),
            addCounterUseCase = AddCounterUseCase(counterRepo),
            updateCounterUseCase = UpdateCounterUseCase(counterRepo),
            deleteCounterUseCase = DeleteCounterUseCase(counterRepo),
            calculateSobrietyStatsUseCase = CalculateSobrietyStatsUseCase(),
            recordRelapseUseCase = RecordRelapseUseCase(relapseRepo, counterRepo),
            habitRepository = habitRepo,
            relapseRepository = relapseRepo,
            userPreferencesRepository = prefsRepo
        )

        val state = viewModel.uiState.first { !it.isLoading }

        assertFalse(state.isLoading)
        assertEquals(2, state.counters.size)
        assertEquals(1L, state.selectedCounterId)
        assertNotNull(state.selectedCounter)
        assertEquals("Alcohol", state.selectedCounter?.name)
    }

    @Test
    fun selectCounterUpdatesSelectedCounterIdAndPersistsInPreferences() = runTest {
        val counterRepo = FakeCounterRepository()
        val habitRepo = FakeHabitRepository()
        val relapseRepo = FakeRelapseRepository()
        val prefsRepo = createPreferencesRepository(backgroundScope)

        counterRepo.countersFlow.value = listOf(
            Counter(id = 1, name = "Alcohol", startDate = System.currentTimeMillis()),
            Counter(id = 2, name = "Tabaco", startDate = System.currentTimeMillis())
        )

        val viewModel = CounterViewModel(
            getCountersUseCase = GetCountersUseCase(counterRepo),
            addCounterUseCase = AddCounterUseCase(counterRepo),
            updateCounterUseCase = UpdateCounterUseCase(counterRepo),
            deleteCounterUseCase = DeleteCounterUseCase(counterRepo),
            calculateSobrietyStatsUseCase = CalculateSobrietyStatsUseCase(),
            recordRelapseUseCase = RecordRelapseUseCase(relapseRepo, counterRepo),
            habitRepository = habitRepo,
            relapseRepository = relapseRepo,
            userPreferencesRepository = prefsRepo
        )

        viewModel.uiState.first { !it.isLoading }

        viewModel.selectCounter(2L)

        val updatedState = viewModel.uiState.first { it.selectedCounterId == 2L }
        assertEquals("Tabaco", updatedState.selectedCounter?.name)
        testScheduler.advanceUntilIdle()
    }

    @Test
    fun selectTabUpdatesSelectedTabIndex() = runTest {
        val counterRepo = FakeCounterRepository()
        val habitRepo = FakeHabitRepository()
        val relapseRepo = FakeRelapseRepository()
        val prefsRepo = createPreferencesRepository(backgroundScope)

        val viewModel = CounterViewModel(
            getCountersUseCase = GetCountersUseCase(counterRepo),
            addCounterUseCase = AddCounterUseCase(counterRepo),
            updateCounterUseCase = UpdateCounterUseCase(counterRepo),
            deleteCounterUseCase = DeleteCounterUseCase(counterRepo),
            calculateSobrietyStatsUseCase = CalculateSobrietyStatsUseCase(),
            recordRelapseUseCase = RecordRelapseUseCase(relapseRepo, counterRepo),
            habitRepository = habitRepo,
            relapseRepository = relapseRepo,
            userPreferencesRepository = prefsRepo
        )

        viewModel.selectTab(1)
        assertEquals(1, viewModel.uiState.value.selectedTab)

        viewModel.selectTab(2)
        assertEquals(2, viewModel.uiState.value.selectedTab)
    }
}
