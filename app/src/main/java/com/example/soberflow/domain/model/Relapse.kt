package com.example.soberflow.domain.model

import com.example.soberflow.data.local.entity.RelapseEntity

/**
 * Modelo de dominio puro para representar una recaída.
 */
data class Relapse(
    val id: Long = 0,
    val counterId: Long,
    val timestamp: Long,
    val trigger: String,
    val note: String
)

// Funciones de extensión para mapeo entre capas (Data <-> Domain)
fun RelapseEntity.toDomain(): Relapse {
    return Relapse(
        id = id,
        counterId = counterId,
        timestamp = timestamp,
        trigger = trigger,
        note = note
    )
}

fun Relapse.toEntity(): RelapseEntity {
    return RelapseEntity(
        id = id,
        counterId = counterId,
        timestamp = timestamp,
        trigger = trigger,
        note = note
    )
}