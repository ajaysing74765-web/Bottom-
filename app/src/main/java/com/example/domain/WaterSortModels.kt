package com.example.domain

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.data.local.LevelRecordEntity
import com.example.ui.theme.LiquidCobaltBase
import com.example.ui.theme.LiquidCobaltDeep
import com.example.ui.theme.LiquidCobaltTop
import com.example.ui.theme.LiquidCoralBase
import com.example.ui.theme.LiquidCoralDeep
import com.example.ui.theme.LiquidCoralTop
import com.example.ui.theme.LiquidCrimsonBase
import com.example.ui.theme.LiquidCrimsonDeep
import com.example.ui.theme.LiquidCrimsonTop
import com.example.ui.theme.LiquidCyanBase
import com.example.ui.theme.LiquidCyanDeep
import com.example.ui.theme.LiquidCyanTop
import com.example.ui.theme.LiquidEmeraldBase
import com.example.ui.theme.LiquidEmeraldDeep
import com.example.ui.theme.LiquidEmeraldTop
import com.example.ui.theme.LiquidGoldBase
import com.example.ui.theme.LiquidGoldDeep
import com.example.ui.theme.LiquidGoldTop
import com.example.ui.theme.LiquidLimeBase
import com.example.ui.theme.LiquidLimeDeep
import com.example.ui.theme.LiquidLimeTop
import com.example.ui.theme.LiquidPinkBase
import com.example.ui.theme.LiquidPinkDeep
import com.example.ui.theme.LiquidPinkTop
import com.example.ui.theme.LiquidRoseGoldBase
import com.example.ui.theme.LiquidRoseGoldDeep
import com.example.ui.theme.LiquidRoseGoldTop
import com.example.ui.theme.LiquidTangerineBase
import com.example.ui.theme.LiquidTangerineDeep
import com.example.ui.theme.LiquidTangerineTop
import com.example.ui.theme.LiquidTealBase
import com.example.ui.theme.LiquidTealDeep
import com.example.ui.theme.LiquidTealTop
import com.example.ui.theme.LiquidVioletBase
import com.example.ui.theme.LiquidVioletDeep
import com.example.ui.theme.LiquidVioletTop

enum class DifficultyTier(val badgeEmoji: String, val label: String) {
    EASY("\uD83D\uDFE2", "Easy"),
    MEDIUM("\uD83D\uDFE1", "Medium"),
    HARD("\uD83D\uDD34", "Hard");

    val displayText: String get() = "$badgeEmoji $label"
}

enum class LiquidColor(
    val base: Color,
    val highlight: Color,
    val deep: Color,
    val hinglishName: String,
    val symbolTag: String
) {
    CORAL(LiquidCoralBase, LiquidCoralTop, LiquidCoralDeep, "Laal", "●"),
    TANGERINE(LiquidTangerineBase, LiquidTangerineTop, LiquidTangerineDeep, "Narangi", "▲"),
    GOLD(LiquidGoldBase, LiquidGoldTop, LiquidGoldDeep, "Peela", "■"),
    EMERALD(LiquidEmeraldBase, LiquidEmeraldTop, LiquidEmeraldDeep, "Hara", "◆"),
    COBALT(LiquidCobaltBase, LiquidCobaltTop, LiquidCobaltDeep, "Neela", "★"),
    VIOLET(LiquidVioletBase, LiquidVioletTop, LiquidVioletDeep, "Baingani", "♥"),
    PINK(LiquidPinkBase, LiquidPinkTop, LiquidPinkDeep, "Gulabi", "✚"),
    LIME(LiquidLimeBase, LiquidLimeTop, LiquidLimeDeep, "Nimbu", "☾"),
    CYAN(LiquidCyanBase, LiquidCyanTop, LiquidCyanDeep, "Aasmani", "✿"),
    ROSE_GOLD(LiquidRoseGoldBase, LiquidRoseGoldTop, LiquidRoseGoldDeep, "Sunehra", "⬣"),
    CRIMSON(LiquidCrimsonBase, LiquidCrimsonTop, LiquidCrimsonDeep, "Gehra Laal", "♦"),
    TEAL(LiquidTealBase, LiquidTealTop, LiquidTealDeep, "Firozi", "♣")
}

@Immutable
data class TubeState(
    val id: Int,
    val segments: List<LiquidColor>
) {
    val isEmpty: Boolean get() = segments.isEmpty()
    val isFull: Boolean get() = segments.size >= CAPACITY
    val freeSpace: Int get() = (CAPACITY - segments.size).coerceAtLeast(0)
    val topColor: LiquidColor? get() = segments.lastOrNull()

    val topRunCount: Int
        get() {
            val top = topColor ?: return 0
            var count = 0
            for (i in segments.lastIndex downTo 0) {
                if (segments[i] == top) count++ else break
            }
            return count
        }

    val isSingleColor: Boolean
        get() = segments.isNotEmpty() && segments.all { it == segments.first() }

    val isCompleted: Boolean
        get() = segments.size == CAPACITY && isSingleColor

    companion object {
        const val CAPACITY = 4
    }
}

@Immutable
data class PourMove(
    val fromIndex: Int,
    val toIndex: Int,
    val color: LiquidColor,
    val count: Int
)

@Immutable
data class ActivePourAnimation(
    val fromIndex: Int,
    val toIndex: Int,
    val color: LiquidColor,
    val count: Int,
    val token: Long
)

@Immutable
data class HintMove(
    val fromIndex: Int,
    val toIndex: Int
)

@Immutable
data class WinBannerInfo(
    val levelNumber: Int,
    val moves: Int,
    val bestMoves: Int,
    val isNewBest: Boolean,
    val stars: Int,
    val isFinalLevel: Boolean = false
)

@Immutable
sealed interface BackgroundSelection {
    data object DefaultPhoto : BackgroundSelection
    data object ClassicGradient : BackgroundSelection
    data class CustomPhoto(val fileName: String, val filePath: String) : BackgroundSelection
}

@Immutable
data class WaterSortUiState(
    val levelNumber: Int = 1,
    val difficultyTier: DifficultyTier = DifficultyTier.EASY,
    val tubes: List<TubeState> = emptyList(),
    val selectedTubeIndex: Int? = null,
    val moves: Int = 0,
    val bestMovesForLevel: Int? = null,
    val highestUnlockedLevel: Int = 1,
    val undoStackSize: Int = 0,
    val extraTubeUsed: Boolean = false,
    val isLevelComplete: Boolean = false,
    val winInfo: WinBannerInfo? = null,
    val isStuck: Boolean = false,
    val hintMove: HintMove? = null,
    val isCalculatingHint: Boolean = false,
    val statusNotice: String? = null,
    val invalidTubeIndex: Int? = null,
    val invalidShakeToken: Long = 0L,
    val recentlyCompletedTubeIndex: Int? = null,
    val recentlyCompletedToken: Long = 0L,
    val activePour: ActivePourAnimation? = null,
    val soundEnabled: Boolean = true,
    val symbolsEnabled: Boolean = false,
    val darkThemeEnabled: Boolean = true,
    val recordsByLevel: Map<Int, LevelRecordEntity> = emptyMap(),
    val showLevelsSheet: Boolean = false,
    val backgroundSelection: BackgroundSelection = BackgroundSelection.DefaultPhoto,
    val backgroundDimAlpha: Float = 0.40f,
    val savedCustomPhotos: List<com.example.data.local.SavedBackgroundPhoto> = emptyList(),
    val showBackgroundSheet: Boolean = false,
    val isUploadingPhoto: Boolean = false,
    val backgroundError: Boolean = false
) {
    val canUndo: Boolean get() = undoStackSize > 0 && !isLevelComplete
    val completedTubesCount: Int get() = tubes.count { it.isCompleted }
    val totalColorCount: Int get() = tubes.flatMap { it.segments }.distinct().size
}
