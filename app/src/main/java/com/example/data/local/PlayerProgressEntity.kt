package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_progress")
data class PlayerProgressEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val currentLevel: Int = 1,
    val highestUnlockedLevel: Int = 1,
    val soundEnabled: Boolean = true,
    val symbolsEnabled: Boolean = false,
    val darkThemeEnabled: Boolean = true,
    val totalMovesAllTime: Int = 0
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
