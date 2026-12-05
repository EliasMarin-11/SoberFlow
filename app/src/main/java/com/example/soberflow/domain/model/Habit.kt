package com.example.soberflow.domain.model

import com.example.soberflow.data.local.entity.HabitEntity

data class Habit(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val frequencyDays: String = "1,2,3,4,5,6,7",
    val name: String = "",
    val isCompletedToday: Boolean,
    val streakDays: Int = 0
)

fun HabitEntity.toDomain(): Habit {
    return Habit(
        id = id,
        title = title,
        description = description,
        frequencyDays = frequencyDays,
        isCompletedToday = isCompletedToday,
        streakDays = streakDays
    )
}

fun Habit.toEntity(counterId: Long = 0L): HabitEntity {
    return HabitEntity(
        id = id,
        counterId = counterId,
        title = title,
        description = description,
        frequencyDays = frequencyDays,
        name = name,
        isCompletedToday = isCompletedToday,
        streakDays = streakDays
    )
}