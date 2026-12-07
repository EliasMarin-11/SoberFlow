package com.example.soberflow.domain.usecase

import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.repository.CounterRepository

class DeleteCounterUseCase(
    private val repository: CounterRepository
) {
    suspend operator fun invoke(counter: Counter) {
        require(counter.id > 0) { "Invalid counter ID for deletion" }
        repository.deleteCounter(counter)
    }
}