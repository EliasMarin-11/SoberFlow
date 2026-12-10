package com.example.soberflow.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "soberflow_preferences")

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {

    private companion object {
        val CURRENCY_SYMBOL_KEY = stringPreferencesKey("currency_symbol")
        val BIOMETRIC_ENABLED_KEY = booleanPreferencesKey("biometric_enabled")
        val NOTIFICATION_HOUR_KEY = intPreferencesKey("notification_hour")
        val NOTIFICATION_MINUTE_KEY = intPreferencesKey("notification_minute")
        val IS_FIRST_LAUNCH_KEY = booleanPreferencesKey("is_first_launch")
        val SELECTED_COUNTER_ID_KEY = androidx.datastore.preferences.core.longPreferencesKey("selected_counter_id")
    }

    val userPreferencesFlow: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val currencyStr = preferences[CURRENCY_SYMBOL_KEY]
            val currency = CurrencySymbol.fromSymbol(currencyStr)
            val isBiometricEnabled = preferences[BIOMETRIC_ENABLED_KEY] ?: false
            val notificationHour = preferences[NOTIFICATION_HOUR_KEY] ?: 21
            val notificationMinute = preferences[NOTIFICATION_MINUTE_KEY] ?: 0
            val isFirstLaunch = preferences[IS_FIRST_LAUNCH_KEY] ?: true
            val selectedCounterId = preferences[SELECTED_COUNTER_ID_KEY]

            UserPreferences(
                currency = currency,
                isBiometricEnabled = isBiometricEnabled,
                notificationHour = notificationHour,
                notificationMinute = notificationMinute,
                isFirstLaunch = isFirstLaunch,
                selectedCounterId = selectedCounterId
            )
        }

    suspend fun updateCurrency(currency: CurrencySymbol) {
        dataStore.edit { preferences ->
            preferences[CURRENCY_SYMBOL_KEY] = currency.symbol
        }
    }

    suspend fun updateBiometricEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[BIOMETRIC_ENABLED_KEY] = enabled
        }
    }

    suspend fun updateNotificationTime(hour: Int, minute: Int) {
        require(hour in 0..23) { "Hour must be in 0..23" }
        require(minute in 0..59) { "Minute must be in 0..59" }
        dataStore.edit { preferences ->
            preferences[NOTIFICATION_HOUR_KEY] = hour
            preferences[NOTIFICATION_MINUTE_KEY] = minute
        }
    }

    suspend fun completeFirstLaunch() {
        dataStore.edit { preferences ->
            preferences[IS_FIRST_LAUNCH_KEY] = false
        }
    }

    suspend fun updateSelectedCounterId(counterId: Long) {
        dataStore.edit { preferences ->
            preferences[SELECTED_COUNTER_ID_KEY] = counterId
        }
    }
}
