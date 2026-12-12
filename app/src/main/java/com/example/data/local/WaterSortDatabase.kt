package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [LevelRecordEntity::class, PlayerProgressEntity::class],
    version = 1,
    exportSchema = false
)
abstract class WaterSortDatabase : RoomDatabase() {
    abstract fun waterSortDao(): WaterSortDao

    companion object {
        @Volatile
        private var instance: WaterSortDatabase? = null

        fun getInstance(context: Context): WaterSortDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WaterSortDatabase::class.java,
                    "water_sort_db"
                ).build().also { instance = it }
            }
        }
    }
}
