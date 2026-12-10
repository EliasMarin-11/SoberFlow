package com.example.soberflow.domain.usecase

import com.example.soberflow.domain.model.Relapse
import com.example.soberflow.domain.repository.CounterRepository
import com.example.soberflow.domain.repository.RelapseRepository

/**
 * Caso de uso para registrar una recaída y reiniciar la fecha de sobriedad del contador.
 */
class RecordRelapseUseCase(
    private val relapseRepository: RelapseRepository,
    private val counterRepository: CounterRepository
) {

    /**
     * @param counterId ID del contador afectado.
     * @param timestamp Fecha/hora de la recaída (ms).
     * @param trigger Motivo o desencadenante.
     * @param note Notas de reflexión personal.
     */
    suspend operator fun invoke(
        counterId: Long,
        timestamp: Long,
        trigger: String,
        note: String
    ): Long {

        // 1. Crear y guardar el registro de la recaída
        val relapse = Relapse(
            counterId = counterId,
            timestamp = timestamp,
            trigger = trigger,
            note = note
        )

        val relapseId = relapseRepository.insertRelapse(relapse)

        // 2. Obtener el contador actual y reiniciar su fecha de inicio al timestamp de la recaída
        val currentCounter = counterRepository.getCounterById(counterId)

        if (currentCounter != null) {
            val updatedCounter = currentCounter.copy(startDate = timestamp)
            counterRepository.updateCounter(updatedCounter)
        }

        return relapseId
    }
}