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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LevelRecordEntity
import com.example.ui.theme.LocalWaterSortColors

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
    val totalLevelsToDisplay = maxOf(highestUnlockedLevel + 6, 20)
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
                        text = stringResource(R.string.levels_sheet_title),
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

            Spacer(modifier = Modifier.height(14.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 86.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(totalLevelsToDisplay) { idx ->
                    val levelNum = idx + 1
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
        isCurrent -> primary.copy(alpha = 0.18f)
        isUnlocked -> ext.glassSurfaceElevated
        else -> ext.glassSurfaceElevated.copy(alpha = 0.45f)
    }
    val borderColor = when {
        isCurrent -> primary
        record != null -> ext.completedRim.copy(alpha = 0.42f)
        isUnlocked -> ext.glassBorder
        else -> ext.glassBorder.copy(alpha = 0.35f)
    }

    Surface(
        onClick = onClick,
        enabled = isUnlocked,
        modifier = Modifier
            .height(92.dp)
            .testTag("level_item_$levelNumber"),
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(if (isCurrent) 2.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = levelNumber.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (isUnlocked) MaterialTheme.colorScheme.onSurface else ext.textMuted.copy(alpha = 0.55f)
            )

            if (record != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    for (s in 1..3) {
                        Icon(
                            imageVector = if (s <= record.stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = if (s <= record.stars) ext.starGold else ext.textMuted.copy(alpha = 0.4f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.level_card_best, record.bestMoves),
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.textMuted
                )
            } else if (isUnlocked) {
                Text(
                    text = stringResource(R.string.level_card_new),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = primary
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.level_card_locked),
                    tint = ext.textMuted.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.level_card_locked),
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.textMuted.copy(alpha = 0.5f)
                )
            }
        }
    }
}
