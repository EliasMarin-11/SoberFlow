package com.example.soberflow.domain.repository

import com.example.soberflow.domain.model.Counter
import kotlinx.coroutines.flow.Flow

interface CounterRepository {
    fun getAllCounters(): Flow<List<Counter>>
    suspend fun getCounterById(id: Long): Counter?
    suspend fun insertCounter(counter: Counter): Long
    suspend fun updateCounter(counter: Counter)
    suspend fun deleteCounter(counter: Counter)
}