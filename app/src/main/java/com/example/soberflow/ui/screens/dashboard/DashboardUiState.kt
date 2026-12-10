package com.example.soberflow.ui.screens.dashboard

/**
 * Estado inmutable de la interfaz de usuario para la pantalla Dashboard (HU-04).
 *
 * @property totalSobrietyDays Total acumulado de días en sobriedad.
 * @property totalSavingsFormatted Texto formateado del ahorro monetario total (ej. "€150.00").
 * @property totalRecoveredHours Total acumulado de horas de vida recuperadas.
 * @property totalRelapses Total acumulado de recaídas registradas.
 * @property isLoading Indica si los datos están en proceso de carga inicial.
 */
data class DashboardUiState(
    val totalSobrietyDays: Int = 0,
    val totalSavingsFormatted: String = "€0,00",
    val totalRecoveredHours: Int = 0,
    val totalRelapses: Int = 0,
    val isLoading: Boolean = false
)
