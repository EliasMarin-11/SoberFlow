package com.example.soberflow.domain.usecase

import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.repository.CounterRepository
import kotlinx.coroutines.flow.Flow

class GetCountersUseCase(
    private val repository: CounterRepository
) {
    operator fun invoke(): Flow<List<Counter>> {
        return repository.getAllCounters()
    }
}