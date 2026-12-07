package com.example.soberflow.domain.usecase

import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.repository.CounterRepository

class AddCounterUseCase(
    private val repository: CounterRepository
) {
    suspend operator fun invoke(counter: Counter): Long {
        require(counter.name.isNotBlank()) { "Counter name cannot be empty" }
        require(counter.startDate > 0) { "Invalid start date timestamp" }
        return repository.insertCounter(counter)
    }
}