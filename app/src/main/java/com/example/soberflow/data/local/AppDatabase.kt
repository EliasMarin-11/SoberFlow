
package com.example.soberflow.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.Room.databaseBuilder
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.soberflow.data.local.dao.CounterDao
import com.example.soberflow.data.local.dao.HabitDao
import com.example.soberflow.data.local.dao.RelapseDao
import com.example.soberflow.data.local.entity.CounterEntity
import com.example.soberflow.data.local.entity.HabitEntity
import com.example.soberflow.data.local.entity.RelapseEntity

@Database(
    entities = [
        CounterEntity::class,
        HabitEntity::class,
        RelapseEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun counterDao(): CounterDao

    abstract fun habitDao(): HabitDao

    abstract fun relapseDao(): RelapseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "soberflow_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
