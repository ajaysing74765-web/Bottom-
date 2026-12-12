package com.example.data.repository

import com.example.data.local.LevelRecordEntity
import com.example.data.local.PlayerProgressEntity
import com.example.data.local.WaterSortDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class LevelCompletionOutcome(
    val isNewBest: Boolean,
    val bestMoves: Int,
    val stars: Int
)

class WaterSortRepository(
    private val dao: WaterSortDao
) {
    val allRecords: Flow<Map<Int, LevelRecordEntity>> =
        dao.observeAllRecords().map { list -> list.associateBy { it.levelNumber } }

    val progress: Flow<PlayerProgressEntity> =
        dao.observeProgress().map { it ?: PlayerProgressEntity() }

    suspend fun getOrInitProgress(): PlayerProgressEntity {
        val existing = dao.getProgressOnce()
        if (existing != null) return existing
        val initial = PlayerProgressEntity()
        dao.upsertProgress(initial)
        return initial
    }

    suspend fun setCurrentLevel(level: Int) {
        val current = getOrInitProgress()
        val target = level.coerceIn(1, com.example.domain.WaterSortEngine.MAX_LEVELS)
        dao.upsertProgress(
            current.copy(
                currentLevel = target,
                highestUnlockedLevel = maxOf(current.highestUnlockedLevel, target)
            )
        )
    }

    suspend fun recordLevelCompletion(
        levelNumber: Int,
        moves: Int,
        stars: Int
    ): LevelCompletionOutcome {
        val existing = dao.getRecordForLevel(levelNumber)
        val isNewBest = existing == null || moves < existing.bestMoves
        val bestMoves = if (existing == null) moves else minOf(existing.bestMoves, moves)
        val bestStars = if (existing == null) stars else maxOf(existing.stars, stars)

        dao.upsertRecord(
            LevelRecordEntity(
                levelNumber = levelNumber,
                bestMoves = bestMoves,
                stars = bestStars,
                completedAt = System.currentTimeMillis(),
                timesCompleted = (existing?.timesCompleted ?: 0) + 1
            )
        )

        val current = getOrInitProgress()
        val nextUnlock = minOf(levelNumber + 1, com.example.domain.WaterSortEngine.MAX_LEVELS)
        dao.upsertProgress(
            current.copy(
                highestUnlockedLevel = maxOf(current.highestUnlockedLevel, nextUnlock),
                totalMovesAllTime = current.totalMovesAllTime + moves
            )
        )

        return LevelCompletionOutcome(
            isNewBest = isNewBest,
            bestMoves = bestMoves,
            stars = stars
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        val current = getOrInitProgress()
        dao.upsertProgress(current.copy(soundEnabled = enabled))
    }

    suspend fun setSymbolsEnabled(enabled: Boolean) {
        val current = getOrInitProgress()
        dao.upsertProgress(current.copy(symbolsEnabled = enabled))
    }

    suspend fun setDarkThemeEnabled(enabled: Boolean) {
        val current = getOrInitProgress()
        dao.upsertProgress(current.copy(darkThemeEnabled = enabled))
    }

    suspend fun setBackgroundMode(mode: String) {
        val current = getOrInitProgress()
        dao.upsertProgress(current.copy(backgroundMode = mode))
    }

    suspend fun setBackgroundDimAlpha(alpha: Float) {
        val current = getOrInitProgress()
        dao.upsertProgress(current.copy(backgroundDimAlpha = alpha.coerceIn(0.05f, 0.78f)))
    }
}
