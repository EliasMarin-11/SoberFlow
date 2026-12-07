package com.example.soberflow.domain.usecase

import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.repository.CounterRepository

class UpdateCounterUseCase(
    private val repository: CounterRepository
) {
    suspend operator fun invoke(counter: Counter) {
        require(counter.id > 0) { "Invalid counter ID for update" }
        require(counter.name.isNotBlank()) { "Counter name cannot be empty" }
        repository.updateCounter(counter)
    }
}