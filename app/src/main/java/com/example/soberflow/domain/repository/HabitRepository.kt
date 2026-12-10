package com.example.soberflow.domain.repository

import com.example.soberflow.data.local.entity.HabitEntity
import kotlinx.coroutines.flow.Flow

interface HabitRepository {
    fun getAllHabits(): Flow<List<HabitEntity>>
    fun getHabitsByCounter(counterId: Long): Flow<List<HabitEntity>>
    suspend fun toggleHabitCompletion(habitId: Long, currentStatus: Boolean)
    suspend fun insertHabit(habit: HabitEntity): Long
}