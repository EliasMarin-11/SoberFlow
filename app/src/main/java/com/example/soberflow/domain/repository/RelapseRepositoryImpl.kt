package com.example.soberflow.data.repository

import com.example.soberflow.data.local.dao.RelapseDao
import com.example.soberflow.domain.model.Relapse
import com.example.soberflow.domain.model.toDomain
import com.example.soberflow.domain.model.toEntity
import com.example.soberflow.domain.repository.RelapseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementación concreta del repositorio de recaídas.
 */
class RelapseRepositoryImpl(
    private val relapseDao: RelapseDao
) : RelapseRepository {

    override fun getRelapsesByCounter(counterId: Long): Flow<List<Relapse>> {
        return relapseDao.getRelapsesByCounter(counterId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getAllRelapses(): Flow<List<Relapse>> {
        return relapseDao.getAllRelapses().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun insertRelapse(relapse: Relapse): Long {
        return relapseDao.insertRelapse(relapse.toEntity())
    }
}