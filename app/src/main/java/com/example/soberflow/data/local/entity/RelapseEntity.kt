
package com.example.soberflow.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "relapses")
data class RelapseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val counterId: Long,
    val timestamp: Long,
    val trigger: String, // Ej. "Estrés", "Evento Social", "Ansiedad"
    val note: String
)
