package com.example.soberflow.domain.model

import com.example.soberflow.data.local.entity.CounterEntity
import com.example.soberflow.data.local.entity.TrackingType

data class Counter(
    val id: Long = 0L,
    val name: String,
    val startDate: Long,
    val trackingType: TrackingType = TrackingType.BOTH,
    val monthlyCost: Double? = null,
    val dailyMinutes: Int? = null
)

fun CounterEntity.toDomain(): Counter {
    return Counter(
        id = id,
        name = name,
        startDate = startDate,
        trackingType = trackingType,
        monthlyCost = monthlyCost,
        dailyMinutes = dailyMinutes
    )
}

fun Counter.toEntity(): CounterEntity {
    return CounterEntity(
        id = id,
        name = name,
        startDate = startDate,
        trackingType = trackingType,
        monthlyCost = monthlyCost,
        dailyMinutes = dailyMinutes
    )
}