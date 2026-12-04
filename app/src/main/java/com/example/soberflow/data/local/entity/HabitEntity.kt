
package com.example.soberflow.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val counterId: Long,
    val name: String,
    val isCompletedToday: Boolean = false,
    val streakDays: Int = 0
)
