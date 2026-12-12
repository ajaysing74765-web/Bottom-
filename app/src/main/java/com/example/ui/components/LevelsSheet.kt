package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LevelRecordEntity
import com.example.domain.DifficultyTier
import com.example.domain.WaterSortEngine
import com.example.ui.theme.LocalWaterSortColors

private const val PAGE_SIZE = 50
private const val TOTAL_PAGES = WaterSortEngine.MAX_LEVELS / PAGE_SIZE

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelsBottomSheet(
    currentLevel: Int,
    highestUnlockedLevel: Int,
    recordsByLevel: Map<Int, LevelRecordEntity>,
    onSelectLevel: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalWaterSortColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var page by remember(currentLevel) {
        mutableIntStateOf(((currentLevel - 1) / PAGE_SIZE).coerceIn(0, TOTAL_PAGES - 1))
    }

    val startLevel = page * PAGE_SIZE + 1
    val endLevel = minOf(startLevel + PAGE_SIZE - 1, WaterSortEngine.MAX_LEVELS)
    val pageTier = WaterSortEngine.difficultyForLevel(startLevel)
    val completedCount = recordsByLevel.size
    val totalStars = recordsByLevel.values.sumOf { it.stars }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ext.glassSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(
                            R.string.levels_sheet_page_title,
                            pageTier.displayText,
                            startLevel,
                            endLevel
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.levels_sheet_subtitle, completedCount, totalStars),
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_levels_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_dialog),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Difficulty Jump Tabs (Easy 1-300, Medium 301-700, Hard 701-1000)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TierJumpChip(
                    tier = DifficultyTier.EASY,
                    selected = pageTier == DifficultyTier.EASY,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tier_jump_easy"),
                    onClick = { page = 0 }
                )
                TierJumpChip(
                    tier = DifficultyTier.MEDIUM,
                    selected = pageTier == DifficultyTier.MEDIUM,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tier_jump_medium"),
                    onClick = { page = 6 } // 301..350
                )
                TierJumpChip(
                    tier = DifficultyTier.HARD,
                    selected = pageTier == DifficultyTier.HARD,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tier_jump_hard"),
                    onClick = { page = 14 } // 701..750
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(endLevel - startLevel + 1) { offset ->
                    val levelNum = startLevel + offset
                    val unlocked = levelNum <= highestUnlockedLevel
                    val isCurrent = levelNum == currentLevel
                    val record = recordsByLevel[levelNum]

                    LevelGridCard(
                        levelNumber = levelNum,
                        isUnlocked = unlocked,
                        isCurrent = isCurrent,
                        record = record,
                        onClick = { if (unlocked) onSelectLevel(levelNum) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Pagination Bar (◀  Page X / 20  ▶) + Close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { if (page > 0) page-- },
                        enabled = page > 0,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("levels_prev_page_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_prev_page)
                        )
                    }
                    Text(
                        text = "${page + 1} / $TOTAL_PAGES",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.textMuted
                    )
                    FilledTonalIconButton(
                        onClick = { if (page < TOTAL_PAGES - 1) page++ },
                        enabled = page < TOTAL_PAGES - 1,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("levels_next_page_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_next_page)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("levels_band_karo_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ext.glassBorder)
                ) {
                    Text(
                        text = stringResource(R.string.levels_close),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun TierJumpChip(
    tier: DifficultyTier,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ext = LocalWaterSortColors.current
    val primary = MaterialTheme.colorScheme.primary

    Surface(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) primary.copy(alpha = 0.20f) else ext.glassSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) primary else ext.glassBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tier.displayText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun LevelGridCard(
    levelNumber: Int,
    isUnlocked: Boolean,
    isCurrent: Boolean,
    record: LevelRecordEntity?,
    onClick: () -> Unit
) {
    val ext = LocalWaterSortColors.current
    val primary = MaterialTheme.colorScheme.primary

    val bgColor = when {
        isCurrent -> primary.copy(alpha = 0.22f)
        record != null -> primary.copy(alpha = 0.12f)
        isUnlocked -> ext.glassSurfaceElevated
        else -> ext.glassSurfaceElevated.copy(alpha = 0.42f)
    }
    val borderColor = when {
        isCurrent -> primary
        record != null -> ext.completedRim.copy(alpha = 0.50f)
        isUnlocked -> ext.glassBorder
        else -> ext.glassBorder.copy(alpha = 0.30f)
    }

    Surface(
        onClick = onClick,
        enabled = isUnlocked,
        modifier = Modifier
            .height(64.dp)
            .testTag("level_item_$levelNumber"),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (isCurrent) 2.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (!isUnlocked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.level_card_locked),
                    tint = ext.textMuted.copy(alpha = 0.48f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = levelNumber.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.textMuted.copy(alpha = 0.48f)
                )
            } else {
                Text(
                    text = levelNumber.toString(),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (record != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = if (s <= record.stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = null,
                                tint = if (s <= record.stars) ext.starGold else ext.textMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
