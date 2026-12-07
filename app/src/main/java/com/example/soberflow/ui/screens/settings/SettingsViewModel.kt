package com.example.soberflow.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.soberflow.data.local.preferences.CurrencySymbol
import com.example.soberflow.data.local.preferences.UserPreferencesRepository
import com.example.soberflow.security.BiometricAuthStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.userPreferencesFlow,
        _statusMessage
    ) { userPreferences, statusMessage ->
        SettingsUiState(
            currency = userPreferences.currency,
            isBiometricEnabled = userPreferences.isBiometricEnabled,
            notificationHour = userPreferences.notificationHour,
            notificationMinute = userPreferences.notificationMinute,
            isLoading = false,
            statusMessage = statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState(isLoading = true)
    )

    fun onCurrencySelected(currency: CurrencySymbol) {
        viewModelScope.launch {
            preferencesRepository.updateCurrency(currency)
        }
    }

    fun onBiometricToggled(enabled: Boolean, biometricStatus: BiometricAuthStatus = BiometricAuthStatus.AVAILABLE) {
        if (enabled && biometricStatus != BiometricAuthStatus.AVAILABLE) {
            val message = when (biometricStatus) {
                BiometricAuthStatus.NOT_ENROLLED -> "Debes registrar una huella en los ajustes del dispositivo."
                BiometricAuthStatus.NO_HARDWARE -> "El dispositivo no cuenta con hardware biométrico."
                else -> "La autenticación biométrica no está disponible en este dispositivo."
            }
            _statusMessage.value = message
            return
        }
        viewModelScope.launch {
            preferencesRepository.updateBiometricEnabled(enabled)
        }
    }

    fun onNotificationTimeSelected(hour: Int, minute: Int) {
        viewModelScope.launch {
            try {
                preferencesRepository.updateNotificationTime(hour, minute)
            } catch (e: IllegalArgumentException) {
                _statusMessage.value = e.message ?: "Hora o minuto no válido."
            }
        }
    }

    fun onStatusMessageShown() {
        _statusMessage.value = null
    }
}

class SettingsViewModelFactory(
    private val preferencesRepository: UserPreferencesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            return SettingsViewModel(preferencesRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
