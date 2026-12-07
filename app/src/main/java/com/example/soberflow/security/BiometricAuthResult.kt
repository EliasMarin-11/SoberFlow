package com.example.soberflow.security

sealed interface BiometricAuthResult {
    data object Success : BiometricAuthResult
    data object Cancelled : BiometricAuthResult
    data object Failed : BiometricAuthResult
    data class Error(val message: String) : BiometricAuthResult
    data class Unavailable(val reason: String) : BiometricAuthResult
}
