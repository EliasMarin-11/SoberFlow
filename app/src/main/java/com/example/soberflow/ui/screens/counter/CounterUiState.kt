package com.example.soberflow.ui.screens.counter

import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.model.Habit
import com.example.soberflow.domain.model.Relapse
import com.example.soberflow.domain.model.SobrietyStats

/**
 * Estado inmutable de la UI para la navegación centrada en Contador Activo (HU-11).
 *
 * @property counters Lista de todos los contadores disponibles para el selector.
 * @property selectedCounterId ID del contador activo actualmente seleccionado.
 * @property selectedCounter Objeto del contador activo actual.
 * @property activeStats Estadísticas y reloj de sobriedad en tiempo real del contador activo.
 * @property habits Lista de hábitos de reemplazo asociados al contador activo.
 * @property relapses Historial de recaídas registradas para el contador activo.
 * @property selectedTab Índice de la pestaña activa (0: Principal, 1: Hábitos, 2: Recaídas).
 * @property isLoading Indica si el estado inicial está en proceso de carga.
 */
data class CounterUiState(
    val counters: List<Counter> = emptyList(),
    val selectedCounterId: Long? = null,
    val selectedCounter: Counter? = null,
    val activeStats: SobrietyStats? = null,
    val habits: List<Habit> = emptyList(),
    val relapses: List<Relapse> = emptyList(),
    val selectedTab: Int = 0,
    val isLoading: Boolean = false,
    val statsMap: Map<Long, SobrietyStats> = emptyMap()
)
