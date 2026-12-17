package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SymptomLogEntity::class, DailySignalEntity::class],
    version = 2,
    exportSchema = false
)
abstract class CycleDatabase : RoomDatabase() {
    abstract fun symptomLogDao(): SymptomLogDao
    abstract fun dailySignalDao(): DailySignalDao

    companion object {
        @Volatile
        private var INSTANCE: CycleDatabase? = null

        fun getInstance(context: Context): CycleDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CycleDatabase::class.java,
                    "cyclewise_offline.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
