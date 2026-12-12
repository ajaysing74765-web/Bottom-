package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [LevelRecordEntity::class, PlayerProgressEntity::class],
    version = 2,
    exportSchema = false
)
abstract class WaterSortDatabase : RoomDatabase() {
    abstract fun waterSortDao(): WaterSortDao

    companion object {
        @Volatile
        private var instance: WaterSortDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE player_progress ADD COLUMN backgroundMode TEXT NOT NULL DEFAULT 'DEFAULT_PHOTO'"
                )
                db.execSQL(
                    "ALTER TABLE player_progress ADD COLUMN backgroundDimAlpha REAL NOT NULL DEFAULT 0.40"
                )
            }
        }

        fun getInstance(context: Context): WaterSortDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WaterSortDatabase::class.java,
                    "water_sort_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
