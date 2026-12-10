package com.example.soberflow.ui.screens.dashboard

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.soberflow.data.local.preferences.CurrencySymbol
import com.example.soberflow.data.local.preferences.UserPreferencesRepository
import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.model.Relapse
import com.example.soberflow.domain.repository.CounterRepository
import com.example.soberflow.domain.repository.RelapseRepository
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = UnconfinedTestDispatcher()

    private class FakeCounterRepository : CounterRepository {
        val countersFlow = MutableStateFlow<List<Counter>>(emptyList())
        override fun getAllCounters(): Flow<List<Counter>> = countersFlow
        override suspend fun getCounterById(id: Long): Counter? = countersFlow.value.find { it.id == id }
        override suspend fun insertCounter(counter: Counter): Long = 1L
        override suspend fun updateCounter(counter: Counter) {}
        override suspend fun deleteCounter(counter: Counter) {}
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
    fun initialStateCombinesRepositoriesAndPreferences() = runTest {
        val counterRepo = FakeCounterRepository()
        val relapseRepo = FakeRelapseRepository()
        val prefsRepo = createPreferencesRepository(backgroundScope)

        prefsRepo.updateCurrency(CurrencySymbol.USD)

        val now = System.currentTimeMillis()
        val oneDayMillis = 24 * 60 * 60 * 1000L

        counterRepo.countersFlow.value = listOf(
            Counter(
                id = 1,
                name = "Alcohol",
                startDate = now - (oneDayMillis * 10),
                monthlyCost = 304.375, // $10/day
                dailyMinutes = 60
            )
        )

        relapseRepo.relapsesFlow.value = listOf(
            Relapse(id = 1, counterId = 1, timestamp = now - oneDayMillis, trigger = "Estrés", note = "Nota")
        )

        val viewModel = DashboardViewModel(
            counterRepository = counterRepo,
            relapseRepository = relapseRepo,
            userPreferencesRepository = prefsRepo
        )

        val state = viewModel.uiState.first { !it.isLoading }

        assertFalse(state.isLoading)
        assertEquals(10, state.totalSobrietyDays)
        assertEquals(1, state.totalRelapses)
        assertEquals(10, state.totalRecoveredHours) // 10 days * 60 min = 600 min -> 10 hrs
        val expectedSavings = String.format(java.util.Locale.getDefault(), "$%.2f", 100.0)
        assertEquals(expectedSavings, state.totalSavingsFormatted)
    }
}
