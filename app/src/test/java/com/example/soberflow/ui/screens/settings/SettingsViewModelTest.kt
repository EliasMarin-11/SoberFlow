package com.example.soberflow.ui.screens.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.soberflow.data.local.preferences.CurrencySymbol
import com.example.soberflow.data.local.preferences.UserPreferencesRepository
import com.example.soberflow.security.BiometricAuthStatus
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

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

    private suspend fun awaitLoadedState(viewModel: SettingsViewModel): SettingsUiState {
        return viewModel.uiState.first { !it.isLoading }
    }

    @Test
    fun initialStateLoadsDefaultsFromDataStore() = runTest {
        val repository = createRepository(backgroundScope)
        val viewModel = SettingsViewModel(repository)

        val state = awaitLoadedState(viewModel)

        assertFalse(state.isLoading)
        assertEquals(CurrencySymbol.EUR, state.currency)
        assertFalse(state.isBiometricEnabled)
        assertEquals(21, state.notificationHour)
        assertEquals(0, state.notificationMinute)
        assertNull(state.statusMessage)
    }

    @Test
    fun changingCurrencyUpdatesUiStateAndPersistsToDataStore() = runTest {
        val repository = createRepository(backgroundScope)
        val viewModel = SettingsViewModel(repository)
        awaitLoadedState(viewModel)

        viewModel.onCurrencySelected(CurrencySymbol.USD)

        val updatedState = viewModel.uiState.first { it.currency == CurrencySymbol.USD }
        assertEquals(CurrencySymbol.USD, updatedState.currency)

        val persistedPrefs = repository.userPreferencesFlow.first()
        assertEquals(CurrencySymbol.USD, persistedPrefs.currency)
    }

    @Test
    fun togglingBiometricUpdatesUiStateAndPersistsToDataStore() = runTest {
        val repository = createRepository(backgroundScope)
        val viewModel = SettingsViewModel(repository)
        awaitLoadedState(viewModel)

        viewModel.onBiometricToggled(true, BiometricAuthStatus.AVAILABLE)
        val enabledState = viewModel.uiState.first { it.isBiometricEnabled }
        assertTrue(enabledState.isBiometricEnabled)

        val persistedEnabled = repository.userPreferencesFlow.first()
        assertTrue(persistedEnabled.isBiometricEnabled)

        viewModel.onBiometricToggled(false, BiometricAuthStatus.AVAILABLE)
        val disabledState = viewModel.uiState.first { !it.isBiometricEnabled }
        assertFalse(disabledState.isBiometricEnabled)

        val persistedDisabled = repository.userPreferencesFlow.first()
        assertFalse(persistedDisabled.isBiometricEnabled)
    }

    @Test
    fun enablingBiometricWhenNotAvailableShowsStatusMessageAndDoesNotEnable() = runTest {
        val repository = createRepository(backgroundScope)
        val viewModel = SettingsViewModel(repository)
        awaitLoadedState(viewModel)

        viewModel.onBiometricToggled(true, BiometricAuthStatus.NOT_ENROLLED)
        val state = viewModel.uiState.first { it.statusMessage != null }
        assertFalse(state.isBiometricEnabled)
        assertNotNull(state.statusMessage)
        assertEquals("Debes registrar una huella en los ajustes del dispositivo.", state.statusMessage)

        viewModel.onStatusMessageShown()
        val clearedState = viewModel.uiState.first { it.statusMessage == null }
        assertNull(clearedState.statusMessage)
    }

    @Test
    fun updatingNotificationTimeReflectsNewValueInUiStateAndPersistsToDataStore() = runTest {
        val repository = createRepository(backgroundScope)
        val viewModel = SettingsViewModel(repository)
        awaitLoadedState(viewModel)

        viewModel.onNotificationTimeSelected(8, 30)

        val updatedState = viewModel.uiState.first { it.notificationHour == 8 && it.notificationMinute == 30 }
        assertEquals(8, updatedState.notificationHour)
        assertEquals(30, updatedState.notificationMinute)

        val persistedPrefs = repository.userPreferencesFlow.first()
        assertEquals(8, persistedPrefs.notificationHour)
        assertEquals(30, persistedPrefs.notificationMinute)
    }
}
