package com.example.soberflow.data.local.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UserPreferencesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createRepository(scope: CoroutineScope): UserPreferencesRepository {
        val testFile = tempFolder.newFile("test_prefs_${System.nanoTime()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { testFile }
        )
        return UserPreferencesRepository(dataStore)
    }

    @Test
    fun defaultValuesWhenDataStoreIsEmpty() = runTest {
        val repository = createRepository(backgroundScope)
        val preferences = repository.userPreferencesFlow.first()

        assertEquals(CurrencySymbol.EUR, preferences.currency)
        assertFalse(preferences.isBiometricEnabled)
        assertEquals(21, preferences.notificationHour)
        assertEquals(0, preferences.notificationMinute)
        assertTrue(preferences.isFirstLaunch)
    }

    @Test
    fun completeFirstLaunchPersistsAndEmitsFalse() = runTest {
        val repository = createRepository(backgroundScope)

        repository.completeFirstLaunch()
        val updatedPreferences = repository.userPreferencesFlow.first()
        assertFalse(updatedPreferences.isFirstLaunch)
    }

    @Test
    fun updateCurrencyPersistsAndEmitsUSDAndGBP() = runTest {
        val repository = createRepository(backgroundScope)

        repository.updateCurrency(CurrencySymbol.USD)
        val usdPreferences = repository.userPreferencesFlow.first()
        assertEquals(CurrencySymbol.USD, usdPreferences.currency)

        repository.updateCurrency(CurrencySymbol.GBP)
        val gbpPreferences = repository.userPreferencesFlow.first()
        assertEquals(CurrencySymbol.GBP, gbpPreferences.currency)
    }

    @Test
    fun updateBiometricEnabledPersistsAndEmitsTrueAndFalse() = runTest {
        val repository = createRepository(backgroundScope)

        repository.updateBiometricEnabled(true)
        val enabledPreferences = repository.userPreferencesFlow.first()
        assertTrue(enabledPreferences.isBiometricEnabled)

        repository.updateBiometricEnabled(false)
        val disabledPreferences = repository.userPreferencesFlow.first()
        assertFalse(disabledPreferences.isBiometricEnabled)
    }

    @Test
    fun updateNotificationTimePersistsAndEmitsValidTime() = runTest {
        val repository = createRepository(backgroundScope)

        repository.updateNotificationTime(8, 30)
        val preferences = repository.userPreferencesFlow.first()

        assertEquals(8, preferences.notificationHour)
        assertEquals(30, preferences.notificationMinute)
    }

    @Test
    fun updateNotificationTimeThrowsExceptionForInvalidTimeWithoutOverwritingPreviousValues() = runTest {
        val repository = createRepository(backgroundScope)

        // First set valid time
        repository.updateNotificationTime(10, 15)
        val initialPreferences = repository.userPreferencesFlow.first()
        assertEquals(10, initialPreferences.notificationHour)
        assertEquals(15, initialPreferences.notificationMinute)

        // Invalid hour (> 23)
        try {
            repository.updateNotificationTime(24, 15)
            fail("Expected IllegalArgumentException for hour 24")
        } catch (e: IllegalArgumentException) {
            // Expected
        }

        // Invalid hour (< 0)
        try {
            repository.updateNotificationTime(-1, 15)
            fail("Expected IllegalArgumentException for hour -1")
        } catch (e: IllegalArgumentException) {
            // Expected
        }

        // Invalid minute (> 59)
        try {
            repository.updateNotificationTime(10, 60)
            fail("Expected IllegalArgumentException for minute 60")
        } catch (e: IllegalArgumentException) {
            // Expected
        }

        // Invalid minute (< 0)
        try {
            repository.updateNotificationTime(10, -1)
            fail("Expected IllegalArgumentException for minute -1")
        } catch (e: IllegalArgumentException) {
            // Expected
        }

        // Verify previous valid values were not overwritten
        val finalPreferences = repository.userPreferencesFlow.first()
        assertEquals(10, finalPreferences.notificationHour)
        assertEquals(15, finalPreferences.notificationMinute)
    }

    @Test
    fun currencySymbolFromSymbolReturnsEURForNullOrUnknown() {
        assertEquals(CurrencySymbol.EUR, CurrencySymbol.fromSymbol(null))
        assertEquals(CurrencySymbol.EUR, CurrencySymbol.fromSymbol("UNKNOWN"))
        assertEquals(CurrencySymbol.EUR, CurrencySymbol.fromSymbol(""))
        assertEquals(CurrencySymbol.USD, CurrencySymbol.fromSymbol("$"))
        assertEquals(CurrencySymbol.GBP, CurrencySymbol.fromSymbol("£"))
        assertEquals(CurrencySymbol.EUR, CurrencySymbol.fromSymbol("€"))
    }
}
