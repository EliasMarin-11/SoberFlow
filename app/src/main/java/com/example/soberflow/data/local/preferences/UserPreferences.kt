package com.example.soberflow.data.local.preferences

data class UserPreferences(
    val currency: CurrencySymbol = CurrencySymbol.EUR,
    val isBiometricEnabled: Boolean = false,
    val notificationHour: Int = 21,
    val notificationMinute: Int = 0,
    val isFirstLaunch: Boolean = true,
    val selectedCounterId: Long? = null
)
