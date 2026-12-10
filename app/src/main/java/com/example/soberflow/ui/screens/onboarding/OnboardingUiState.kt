package com.example.soberflow.ui.screens.onboarding

/**
 * Estado inmutable de la interfaz de usuario para el asistente de onboarding (FTUE).
 *
 * @property currentStep Paso actual del asistente (0 a 3).
 * @property reason Motivo o propósito personal ingresado por el usuario para estar sobrio.
 * @property counterName Nombre de la adicción o hábito que se desea dejar (ej. "Alcohol").
 * @property monthlyCostStr Gasto estimado mensual formateado como texto para el input.
 * @property dailyMinutesStr Minutos diarios invertidos formateados como texto para el input.
 * @property selectedHabits Lista de hábitos saludables de reemplazo seleccionados por el usuario.
 * @property availableHabits Lista de opciones predefinidas de hábitos de reemplazo.
 * @property customHabitInput Texto temporal para añadir un nuevo hábito personalizado.
 * @property isLoading Estado de carga mientras se guarda el primer contador y hábitos.
 * @property isCompleted Indica si el onboarding ha finalizado con éxito.
 * @property errorMessage Mensaje de validación o error si algún campo es inválido.
 */
data class OnboardingUiState(
    val currentStep: Int = 0,
    val reason: String = "",
    val counterName: String = "",
    val monthlyCostStr: String = "",
    val dailyMinutesStr: String = "",
    val selectedHabits: List<String> = emptyList(),
    val availableHabits: List<String> = listOf(
        "Ejercicio físico (30 min)",
        "Meditación y respiración",
        "Lectura de libros",
        "Paseo al aire libre",
        "Beber 2L de agua",
        "Escribir diario / Journaling"
    ),
    val customHabitInput: String = "",
    val isLoading: Boolean = false,
    val isCompleted: Boolean = false,
    val errorMessage: String? = null
)
