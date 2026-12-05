
package com.example.soberflow.data.local.dao

import androidx.room.*
import com.example.soberflow.data.local.entity.HabitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    @Query("SELECT * FROM habits WHERE counterId = :counterId")
    fun getHabitsByCounter(counterId: Long): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits")
    fun getAllHabits(): Flow<List<HabitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity): Int

    @Query("UPDATE habits SET isCompletedToday = :isCompleted WHERE id = :habitId")
    suspend fun updateHabitCompletion(habitId: Long, isCompleted: Boolean)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity): Int
}

