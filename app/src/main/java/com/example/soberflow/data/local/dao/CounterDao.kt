
package com.example.soberflow.data.local.dao

import androidx.room.*
import com.example.soberflow.data.local.entity.CounterEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CounterDao {

    @Query("SELECT * FROM counters ORDER BY startDate DESC")
    fun getAllCounters(): Flow<List<CounterEntity>>

    @Query("SELECT * FROM counters WHERE id = :id")
    suspend fun getCounterById(id: Long): CounterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCounter(counter: CounterEntity): Long

    @Update
    suspend fun updateCounter(counter: CounterEntity): Int

    @Delete
    suspend fun deleteCounter(counter: CounterEntity): Int
}
