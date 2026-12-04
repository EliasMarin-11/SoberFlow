
package com.example.soberflow.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "counters")
data class CounterEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val name: String,
    val startDate: Long, // Timestamp en milisegundos

    val trackingType: TrackingType,

    val monthlyCost: Double? = null, // Requerido si es MONEY_ONLY o BOTH
    val dailyMinutes: Int? = null // Requerido si es TIME_ONLY o BOTH
)
