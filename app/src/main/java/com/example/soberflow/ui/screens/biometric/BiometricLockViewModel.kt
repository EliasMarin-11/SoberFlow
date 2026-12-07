package com.example.soberflow.ui.screens.biometric

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.soberflow.data.local.preferences.UserPreferencesRepository
import com.example.soberflow.security.BiometricAuthResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface BiometricGateState {
    data object Loading : BiometricGateState
    data class Locked(val errorMessage: String? = null) : BiometricGateState
    data object Unlocked : BiometricGateState
}

class BiometricLockViewModel(
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _state = MutableStateFlow<BiometricGateState>(BiometricGateState.Loading)
    val state: StateFlow<BiometricGateState> = _state.asStateFlow()

    private var isSessionUnlocked = false

    init {
        viewModelScope.launch {
            preferencesRepository.userPreferencesFlow.collect { preferences ->
                if (isSessionUnlocked) {
                    _state.value = BiometricGateState.Unlocked
                } else {
                    if (preferences.isBiometricEnabled) {
                        if (_state.value !is BiometricGateState.Unlocked) {
                            val currentError = (_state.value as? BiometricGateState.Locked)?.errorMessage
                            _state.value = BiometricGateState.Locked(currentError)
                        }
                    } else {
                        isSessionUnlocked = true
                        _state.value = BiometricGateState.Unlocked
                    }
                }
            }
        }
    }

    fun onAuthResult(result: BiometricAuthResult) {
        when (result) {
            is BiometricAuthResult.Success -> {
                isSessionUnlocked = true
                _state.value = BiometricGateState.Unlocked
            }
            is BiometricAuthResult.Cancelled -> {
                _state.value = BiometricGateState.Locked("Autenticación cancelada. Pulsa para reintentar.")
            }
            is BiometricAuthResult.Failed -> {
                _state.value = BiometricGateState.Locked("Huella no reconocida. Inténtalo de nuevo.")
            }
            is BiometricAuthResult.Error -> {
                _state.value = BiometricGateState.Locked(result.message)
            }
            is BiometricAuthResult.Unavailable -> {
                _state.value = BiometricGateState.Locked(result.reason)
            }
        }
    }

    fun lockIfEnabled() {
        isSessionUnlocked = false
        viewModelScope.launch {
            val preferences = preferencesRepository.userPreferencesFlow.first()
            if (preferences.isBiometricEnabled) {
                _state.value = BiometricGateState.Locked()
            } else {
                isSessionUnlocked = true
                _state.value = BiometricGateState.Unlocked
            }
        }
    }
}

class BiometricLockViewModelFactory(
    private val preferencesRepository: UserPreferencesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BiometricLockViewModel::class.java)) {
            return BiometricLockViewModel(preferencesRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
