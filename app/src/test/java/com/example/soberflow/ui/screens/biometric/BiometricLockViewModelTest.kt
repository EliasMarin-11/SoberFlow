package com.example.soberflow.ui.screens.biometric

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.soberflow.data.local.preferences.CurrencySymbol
import com.example.soberflow.data.local.preferences.UserPreferencesRepository
import com.example.soberflow.security.BiometricAuthResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class BiometricLockViewModelTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createRepository(scope: CoroutineScope): UserPreferencesRepository {
        val testFile = tempFolder.newFile("test_prefs_${System.nanoTime()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { testFile }
        )
        return UserPreferencesRepository(dataStore)
    }

    private suspend fun awaitNonLoadingState(viewModel: BiometricLockViewModel): BiometricGateState {
        return viewModel.state.first { it !is BiometricGateState.Loading }
    }

    @Test
    fun whenBiometricDisabledStateBecomesUnlocked() = runTest {
        val repository = createRepository(backgroundScope)
        repository.updateBiometricEnabled(false)

        val viewModel = BiometricLockViewModel(repository)
        val state = awaitNonLoadingState(viewModel)

        assertEquals(BiometricGateState.Unlocked, state)
    }

    @Test
    fun whenBiometricEnabledStateBecomesLocked() = runTest {
        val repository = createRepository(backgroundScope)
        repository.updateBiometricEnabled(true)

        val viewModel = BiometricLockViewModel(repository)
        val state = awaitNonLoadingState(viewModel)

        assertTrue(state is BiometricGateState.Locked)
        assertEquals(null, (state as BiometricGateState.Locked).errorMessage)
    }

    @Test
    fun afterSuccessAuthResultStateTransitionsFromLockedToUnlocked() = runTest {
        val repository = createRepository(backgroundScope)
        repository.updateBiometricEnabled(true)

        val viewModel = BiometricLockViewModel(repository)
        val state = awaitNonLoadingState(viewModel)

        assertTrue(state is BiometricGateState.Locked)

        viewModel.onAuthResult(BiometricAuthResult.Success)
        assertEquals(BiometricGateState.Unlocked, viewModel.state.value)
    }

    @Test
    fun afterCancelledFailedAndErrorRemainsInLockedWithInformativeMessage() = runTest {
        val repository = createRepository(backgroundScope)
        repository.updateBiometricEnabled(true)

        val viewModel = BiometricLockViewModel(repository)
        awaitNonLoadingState(viewModel)

        viewModel.onAuthResult(BiometricAuthResult.Cancelled)
        val cancelledState = viewModel.state.value
        assertTrue(cancelledState is BiometricGateState.Locked)
        assertEquals("Autenticación cancelada. Pulsa para reintentar.", (cancelledState as BiometricGateState.Locked).errorMessage)

        viewModel.onAuthResult(BiometricAuthResult.Failed)
        val failedState = viewModel.state.value
        assertTrue(failedState is BiometricGateState.Locked)
        assertEquals("Huella no reconocida. Inténtalo de nuevo.", (failedState as BiometricGateState.Locked).errorMessage)

        viewModel.onAuthResult(BiometricAuthResult.Error("Error de hardware"))
        val errorState = viewModel.state.value
        assertTrue(errorState is BiometricGateState.Locked)
        assertEquals("Error de hardware", (errorState as BiometricGateState.Locked).errorMessage)

        viewModel.onAuthResult(BiometricAuthResult.Unavailable("Biometría no disponible"))
        val unavailableState = viewModel.state.value
        assertTrue(unavailableState is BiometricGateState.Locked)
        assertEquals("Biometría no disponible", (unavailableState as BiometricGateState.Locked).errorMessage)
    }

    @Test
    fun onceUnlockedNewDataStoreEmissionsDoNotRelockActiveSession() = runTest {
        val repository = createRepository(backgroundScope)
        repository.updateBiometricEnabled(true)

        val viewModel = BiometricLockViewModel(repository)
        awaitNonLoadingState(viewModel)

        viewModel.onAuthResult(BiometricAuthResult.Success)
        assertEquals(BiometricGateState.Unlocked, viewModel.state.value)

        // New DataStore emission (e.g. updating currency)
        repository.updateCurrency(CurrencySymbol.USD)

        // Session must remain Unlocked
        assertEquals(BiometricGateState.Unlocked, viewModel.state.value)
    }
}
