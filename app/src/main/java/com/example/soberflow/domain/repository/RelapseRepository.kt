package com.example.soberflow.domain.repository

import com.example.soberflow.domain.model.Relapse
import kotlinx.coroutines.flow.Flow

/**
 * Interfaz contractual del repositorio para la gestión de recaídas.
 */
interface RelapseRepository {

    /**
     * Obtiene el flujo de recaídas asociadas a un contador específico.
     */
    fun getRelapsesByCounter(counterId: Long): Flow<List<Relapse>>

    /**
     * Obtiene el flujo de todas las recaídas registradas en la aplicación.
     */
    fun getAllRelapses(): Flow<List<Relapse>>

    /**
     * Registra una nueva recaída.
     */
    suspend fun insertRelapse(relapse: Relapse): Long
}