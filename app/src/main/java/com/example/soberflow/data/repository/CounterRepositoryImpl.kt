package com.example.soberflow.data.repository

import com.example.soberflow.data.local.dao.CounterDao
import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.model.toDomain
import com.example.soberflow.domain.model.toEntity
import com.example.soberflow.domain.repository.CounterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CounterRepositoryImpl(
    private val counterDao: CounterDao
) : CounterRepository {

    override fun getAllCounters(): Flow<List<Counter>> {
        return counterDao.getAllCounters().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getCounterById(id: Long): Counter? {
        return counterDao.getCounterById(id)?.toDomain()
    }

    override suspend fun insertCounter(counter: Counter): Long {
        return counterDao.insertCounter(counter.toEntity())
    }

    override suspend fun updateCounter(counter: Counter) {
        counterDao.updateCounter(counter.toEntity())
    }

    override suspend fun deleteCounter(counter: Counter) {
        counterDao.deleteCounter(counter.toEntity())
    }
}