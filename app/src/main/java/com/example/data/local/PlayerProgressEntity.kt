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
    val totalMovesAllTime: Int = 0,
    val backgroundMode: String = BACKGROUND_DEFAULT_PHOTO,
    val backgroundDimAlpha: Float = 0.40f
) {
    companion object {
        const val SINGLETON_ID = 1
        const val BACKGROUND_DEFAULT_PHOTO = "DEFAULT_PHOTO"
        const val BACKGROUND_GRADIENT = "GRADIENT"
        const val BACKGROUND_CUSTOM_PREFIX = "CUSTOM:"
    }
}
