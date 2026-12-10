package com.example.soberflow.data.repository

import com.example.soberflow.data.local.dao.HabitDao
import com.example.soberflow.data.local.entity.HabitEntity
import com.example.soberflow.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow

class HabitRepositoryImpl(
    private val habitDao: HabitDao
) : HabitRepository {

    override fun getAllHabits(): Flow<List<HabitEntity>> = habitDao.getAllHabits()

    override fun getHabitsByCounter(counterId: Long): Flow<List<HabitEntity>> = habitDao.getHabitsByCounter(counterId)

    override suspend fun toggleHabitCompletion(habitId: Long, currentStatus: Boolean) {
        habitDao.updateHabitCompletion(habitId, !currentStatus)
    }

    override suspend fun insertHabit(habit: HabitEntity): Long {
        return habitDao.insertHabit(habit)
    }
}