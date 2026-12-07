package com.example.soberflow.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.soberflow.data.local.dao.CounterDao
import com.example.soberflow.data.local.dao.HabitDao
import com.example.soberflow.data.local.entity.CounterEntity
import com.example.soberflow.data.local.entity.HabitEntity

@Database(entities = [CounterEntity::class, HabitEntity::class], version = 1, exportSchema = false)
abstract class SoberFlowDatabase : RoomDatabase() {

    abstract fun counterDao(): CounterDao
    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile
        private var INSTANCE: SoberFlowDatabase? = null

        fun getDatabase(context: Context): SoberFlowDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SoberFlowDatabase::class.java,
                    "soberflow_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
