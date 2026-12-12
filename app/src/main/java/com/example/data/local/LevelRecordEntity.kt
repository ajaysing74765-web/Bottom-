package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "level_records")
data class LevelRecordEntity(
    @PrimaryKey val levelNumber: Int,
    val bestMoves: Int,
    val stars: Int,
    val completedAt: Long = System.currentTimeMillis(),
    val timesCompleted: Int = 1
)
