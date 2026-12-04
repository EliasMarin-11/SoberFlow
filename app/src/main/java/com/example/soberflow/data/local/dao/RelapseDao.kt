package com.example.soberflow.data.local.dao

import androidx.room.*
import com.example.soberflow.data.local.entity.RelapseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RelapseDao {

    @Query("SELECT * FROM relapses WHERE counterId = :counterId ORDER BY timestamp DESC")
    fun getRelapsesByCounter(counterId: Long): Flow<List<RelapseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelapse(relapse: RelapseEntity): Long
}