package com.example.soberflow.domain.usecase

import com.example.soberflow.domain.model.Relapse
import com.example.soberflow.domain.repository.RelapseRepository
import kotlinx.coroutines.flow.Flow

/**
 * Caso de uso para obtener las recaídas asociadas a un contador.
 */
class GetRelapsesForCounterUseCase(
    private val relapseRepository: RelapseRepository
) {
    operator fun invoke(counterId: Long): Flow<List<Relapse>> {
            return relapseRepository.getRelapsesByCounter(counterId)
    }
}