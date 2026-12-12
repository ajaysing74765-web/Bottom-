package com.example.ui

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SavedBackgroundPhoto
import com.example.domain.BackgroundSelection
import com.example.domain.TubeState
import com.example.domain.WaterSortUiState
import com.example.ui.components.BackgroundPickerSheet
import com.example.ui.components.GlassTubeItem
import com.example.ui.components.LevelsBottomSheet
import com.example.ui.components.PourStreamOverlay
import com.example.ui.components.WinCelebrationDialog
import com.example.ui.theme.LocalWaterSortColors
import java.io.File

@Composable
fun WaterSortScreen(
    uiState: WaterSortUiState,
    onTubeTap: (Int) -> Unit,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onHint: () -> Unit,
    onAddExtraTube: () -> Unit,
    onNextLevel: () -> Unit,
    onOpenLevelsFromWin: () -> Unit,
    onReplayLevel: () -> Unit,
    onSelectLevel: (Int) -> Unit,
    onToggleLevelsSheet: (Boolean) -> Unit,
    onToggleBackgroundSheet: (Boolean) -> Unit,
    onPhotoPicked: (Uri) -> Unit,
    onSelectDefaultPhoto: () -> Unit,
    onSelectClassicGradient: () -> Unit,
    onSelectCustomPhoto: (SavedBackgroundPhoto) -> Unit,
    onDeleteCustomPhoto: (String) -> Unit,
    onBackgroundDimChanged: (Float) -> Unit,
    onToggleSound: () -> Unit,
    onToggleSymbols: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val ext = LocalWaterSortColors.current
    val haptic = LocalHapticFeedback.current
    val tubeAnchors = remember { mutableStateMapOf<Int, Offset>() }
    var overlayRootOffset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(uiState.levelNumber, uiState.tubes.size) {
        tubeAnchors.clear()
    }

    LaunchedEffect(uiState.invalidShakeToken) {
        if (uiState.invalidShakeToken > 0L) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    LaunchedEffect(uiState.winInfo) {
        if (uiState.winInfo != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                overlayRootOffset = coords.positionInRoot()
            }
    ) {
        // Full-bleed background layer: Default photo, user-uploaded photo, or Classic Glow
        GameBackgroundLayer(
            selection = uiState.backgroundSelection,
            dimAlpha = uiState.backgroundDimAlpha
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            TopHeaderBar(
                completedTubes = uiState.completedTubesCount,
                totalColors = uiState.totalColorCount,
                soundEnabled = uiState.soundEnabled,
                symbolsEnabled = uiState.symbolsEnabled,
                hasPhotoBackground = uiState.backgroundSelection !is BackgroundSelection.ClassicGradient,
                onOpenBackground = { onToggleBackgroundSheet(true) },
                onOpenLevels = { onToggleLevelsSheet(true) },
                onToggleSymbols = onToggleSymbols,
                onToggleSound = onToggleSound
            )

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (uiState.backgroundSelection is BackgroundSelection.ClassicGradient) {
                    Color.Transparent
                } else {
                    ext.glassSurface.copy(alpha = 0.72f)
                }
            ) {
                Text(
                    text = stringResource(R.string.header_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (uiState.backgroundSelection is BackgroundSelection.ClassicGradient) {
                        ext.textMuted
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f)
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            StatsRow(
                levelNumber = uiState.levelNumber,
                difficultyLabel = uiState.difficultyTier.displayText,
                moves = uiState.moves,
                bestMoves = uiState.bestMovesForLevel,
                onLevelClick = { onToggleLevelsSheet(true) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Main Interactive Tube Stage
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TubeRackGrid(
                    tubes = uiState.tubes,
                    availableWidth = maxWidth,
                    availableHeight = maxHeight,
                    selectedIndex = uiState.selectedTubeIndex,
                    hintFromIndex = uiState.hintMove?.fromIndex,
                    hintToIndex = uiState.hintMove?.toIndex,
                    invalidTubeIndex = uiState.invalidTubeIndex,
                    invalidShakeToken = uiState.invalidShakeToken,
                    recentlyCompletedIndex = uiState.recentlyCompletedTubeIndex,
                    recentlyCompletedToken = uiState.recentlyCompletedToken,
                    symbolsEnabled = uiState.symbolsEnabled,
                    onTopAnchorPositioned = { idx, anchor -> tubeAnchors[idx] = anchor },
                    onTubeTap = { idx ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTubeTap(idx)
                    }
                )
            }

            StatusNoticeSlot(
                isStuck = uiState.isStuck,
                hintFrom = uiState.hintMove?.fromIndex,
                hintTo = uiState.hintMove?.toIndex,
                statusNotice = uiState.statusNotice
            )

            Spacer(modifier = Modifier.height(10.dp))

            BottomControlDock(
                canUndo = uiState.canUndo,
                undoCount = uiState.undoStackSize,
                extraTubeUsed = uiState.extraTubeUsed,
                isCalculatingHint = uiState.isCalculatingHint,
                isLevelComplete = uiState.isLevelComplete,
                onUndo = onUndo,
                onRestart = onRestart,
                onHint = onHint,
                onAddExtraTube = onAddExtraTube
            )

            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(12.dp)
            )
        }

        PourStreamOverlay(
            activePour = uiState.activePour,
            tubeAnchors = tubeAnchors,
            overlayRootOffset = overlayRootOffset
        )
    }

    if (uiState.showLevelsSheet) {
        LevelsBottomSheet(
            currentLevel = uiState.levelNumber,
            highestUnlockedLevel = uiState.highestUnlockedLevel,
            recordsByLevel = uiState.recordsByLevel,
            onSelectLevel = onSelectLevel,
            onDismiss = { onToggleLevelsSheet(false) }
        )
    }

    if (uiState.showBackgroundSheet) {
        BackgroundPickerSheet(
            currentSelection = uiState.backgroundSelection,
            backgroundDimAlpha = uiState.backgroundDimAlpha,
            darkThemeEnabled = uiState.darkThemeEnabled,
            savedCustomPhotos = uiState.savedCustomPhotos,
            isUploading = uiState.isUploadingPhoto,
            hasError = uiState.backgroundError,
            onPhotoPicked = onPhotoPicked,
            onSelectDefaultPhoto = onSelectDefaultPhoto,
            onSelectClassicGradient = onSelectClassicGradient,
            onSelectCustomPhoto = onSelectCustomPhoto,
            onDeleteCustomPhoto = onDeleteCustomPhoto,
            onDimChanged = onBackgroundDimChanged,
            onToggleTheme = onToggleTheme,
            onDismiss = { onToggleBackgroundSheet(false) }
        )
    }

    val winInfo = uiState.winInfo
    if (winInfo != null && !uiState.showLevelsSheet && !uiState.showBackgroundSheet) {
        WinCelebrationDialog(
            winInfo = winInfo,
            onNextLevel = onNextLevel,
            onOpenLevels = onOpenLevelsFromWin,
            onReplay = onReplayLevel
        )
    }
}

@Composable
private fun GameBackgroundLayer(
    selection: BackgroundSelection,
    dimAlpha: Float
) {
    val ext = LocalWaterSortColors.current

    when (selection) {
        is BackgroundSelection.ClassicGradient -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(ext.bgTop, ext.bgMid, ext.bgBottom)
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(ext.glowPrimary, Color.Transparent),
                                center = Offset(size.width * 0.18f, size.height * 0.14f),
                                radius = size.width * 0.72f
                            ),
                            radius = size.width * 0.72f,
                            center = Offset(size.width * 0.18f, size.height * 0.14f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(ext.glowSecondary, Color.Transparent),
                                center = Offset(size.width * 0.86f, size.height * 0.78f),
                                radius = size.width * 0.68f
                            ),
                            radius = size.width * 0.68f,
                            center = Offset(size.width * 0.86f, size.height * 0.78f)
                        )
                    }
            )
        }

        is BackgroundSelection.DefaultPhoto -> {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.bg_default_photo),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                PhotoReadabilityScrim(dimAlpha = dimAlpha, isDark = ext.isDark)
            }
        }

        is BackgroundSelection.CustomPhoto -> {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = File(selection.filePath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                PhotoReadabilityScrim(dimAlpha = dimAlpha, isDark = ext.isDark)
            }
        }
    }
}

@Composable
private fun PhotoReadabilityScrim(
    dimAlpha: Float,
    isDark: Boolean
) {
    val baseColor = if (isDark) Color(0xFF0A0F1F) else Color(0xFFF4F7FF)
    val edgeAlpha = (dimAlpha + 0.18f).coerceAtMost(0.85f)
    val centerAlpha = dimAlpha.coerceIn(0.05f, 0.78f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        baseColor.copy(alpha = edgeAlpha),
                        baseColor.copy(alpha = centerAlpha),
                        baseColor.copy(alpha = edgeAlpha)
                    )
                )
            )
    )
}

@Composable
private fun TopHeaderBar(
    completedTubes: Int,
    totalColors: Int,
    soundEnabled: Boolean,
    symbolsEnabled: Boolean,
    hasPhotoBackground: Boolean,
    onOpenBackground: () -> Unit,
    onOpenLevels: () -> Unit,
    onToggleSymbols: () -> Unit,
    onToggleSound: () -> Unit
) {
    val ext = LocalWaterSortColors.current
    val primary = MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(primary.copy(alpha = 0.28f), ext.glassSurfaceElevated)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Science,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (totalColors > 0) {
                    Text(
                        text = "$completedTubes / $totalColors sorted",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (completedTubes == totalColors) ext.successAccent else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.80f)
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            HeaderIconButton(
                icon = Icons.Rounded.PhotoLibrary,
                contentDescription = stringResource(R.string.cd_background_photo),
                isActive = hasPhotoBackground,
                testTag = "background_photo_button",
                onClick = onOpenBackground
            )
            HeaderIconButton(
                icon = Icons.Rounded.GridView,
                contentDescription = stringResource(R.string.cd_levels_button),
                isActive = false,
                testTag = "levels_button",
                onClick = onOpenLevels
            )
            HeaderIconButton(
                icon = Icons.Rounded.Category,
                contentDescription = stringResource(
                    if (symbolsEnabled) R.string.cd_symbols_on else R.string.cd_symbols_off
                ),
                isActive = symbolsEnabled,
                testTag = "symbols_toggle_button",
                onClick = onToggleSymbols
            )
            HeaderIconButton(
                icon = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = stringResource(
                    if (soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
                ),
                isActive = soundEnabled,
                testTag = "sound_toggle_button",
                onClick = onToggleSound
            )
        }
    }
}

@Composable
private fun HeaderIconButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val ext = LocalWaterSortColors.current
    val primary = MaterialTheme.colorScheme.primary

    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = CircleShape,
            color = if (isActive) primary.copy(alpha = 0.24f) else ext.glassSurface.copy(alpha = 0.86f),
            border = BorderStroke(
                1.dp,
                if (isActive) primary.copy(alpha = 0.72f) else ext.glassBorder
            )
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (isActive) primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun StatsRow(
    levelNumber: Int,
    difficultyLabel: String,
    moves: Int,
    bestMoves: Int?,
    onLevelClick: () -> Unit
) {
    val ext = LocalWaterSortColors.current
    val dash = stringResource(R.string.stat_dash)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatPillCard(
            value = levelNumber.toString(),
            label = difficultyLabel,
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .weight(1f)
                .testTag("stat_level_card")
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onLevelClick)
        )
        StatPillCard(
            value = moves.toString(),
            label = stringResource(R.string.stat_moves),
            accentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .testTag("stat_moves_card")
        )
        StatPillCard(
            value = bestMoves?.toString() ?: dash,
            label = stringResource(R.string.stat_best),
            accentColor = if (bestMoves != null) ext.starGold else ext.textMuted,
            modifier = Modifier
                .weight(1f)
                .testTag("stat_best_card")
        )
    }
}

@Composable
private fun StatPillCard(
    value: String,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalWaterSortColors.current

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = ext.glassSurface.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, ext.glassBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = ext.textMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TubeRackGrid(
    tubes: List<TubeState>,
    availableWidth: Dp,
    availableHeight: Dp,
    selectedIndex: Int?,
    hintFromIndex: Int?,
    hintToIndex: Int?,
    invalidTubeIndex: Int?,
    invalidShakeToken: Long,
    recentlyCompletedIndex: Int?,
    recentlyCompletedToken: Long,
    symbolsEnabled: Boolean,
    onTopAnchorPositioned: (Int, Offset) -> Unit,
    onTubeTap: (Int) -> Unit
) {
    if (tubes.isEmpty()) return

    val rows = remember(tubes.size, availableWidth) {
        splitIntoBalancedRows(tubes.size, isWide = availableWidth >= 480.dp)
    }
    val maxPerRow = rows.maxOf { it.size }
    val rowCount = rows.size

    val hSpacing = if (maxPerRow >= 5) 4.dp else 10.dp
    val maxSlotWidth = (availableWidth - hSpacing * (maxPerRow - 1)) / maxPerRow
    val computedTubeWidth = (maxSlotWidth - 14.dp).coerceIn(42.dp, 64.dp)

    val rowVerticalOverhead = 36.dp
    val vSpacing = if (rowCount >= 3) 8.dp else 18.dp
    val maxPerRowHeight = (availableHeight - vSpacing * (rowCount - 1)) / rowCount
    val computedTubeHeight = (maxPerRowHeight - rowVerticalOverhead)
        .coerceIn(112.dp, (computedTubeWidth * 3.1f).coerceAtMost(188.dp))

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(vSpacing, Alignment.CenterVertically)
    ) {
        for (rowIndices in rows) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(hSpacing, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Bottom
            ) {
                for (tubeIndex in rowIndices) {
                    val tube = tubes[tubeIndex]
                    GlassTubeItem(
                        tube = tube,
                        index = tubeIndex,
                        tubeWidth = computedTubeWidth,
                        tubeHeight = computedTubeHeight,
                        isSelected = selectedIndex == tubeIndex,
                        isHintSource = hintFromIndex == tubeIndex,
                        isHintTarget = hintToIndex == tubeIndex,
                        isInvalidTarget = invalidTubeIndex == tubeIndex,
                        invalidShakeToken = invalidShakeToken,
                        justCompletedToken = recentlyCompletedToken,
                        isRecentlyCompleted = recentlyCompletedIndex == tubeIndex,
                        symbolsEnabled = symbolsEnabled,
                        onTopAnchorPositioned = onTopAnchorPositioned,
                        onClick = { onTubeTap(tubeIndex) }
                    )
                }
            }
        }
    }
}

private fun splitIntoBalancedRows(total: Int, isWide: Boolean): List<List<Int>> {
    val indices = (0 until total).toList()
    return when {
        total <= 5 -> listOf(indices)
        total <= 10 -> {
            val topCount = (total + 1) / 2
            listOf(indices.subList(0, topCount), indices.subList(topCount, total))
        }
        isWide && total <= 14 -> {
            val topCount = (total + 1) / 2
            listOf(indices.subList(0, topCount), indices.subList(topCount, total))
        }
        else -> {
            val row1 = (total + 2) / 3
            val remaining = total - row1
            val row2 = (remaining + 1) / 2
            listOf(
                indices.subList(0, row1),
                indices.subList(row1, row1 + row2),
                indices.subList(row1 + row2, total)
            )
        }
    }
}

@Composable
private fun StatusNoticeSlot(
    isStuck: Boolean,
    hintFrom: Int?,
    hintTo: Int?,
    statusNotice: String?
) {
    val ext = LocalWaterSortColors.current
    val bannerMessage = when {
        isStuck -> stringResource(R.string.stuck_banner)
        hintFrom != null && hintTo != null -> stringResource(
            R.string.hint_active_banner,
            hintFrom + 1,
            hintTo + 1
        )
        statusNotice == "NO_HINT" -> stringResource(R.string.hint_none_banner)
        statusNotice == "EXTRA_TUBE" -> stringResource(R.string.extra_tube_added)
        else -> null
    }

    val bannerColor = when {
        isStuck || statusNotice == "NO_HINT" -> ext.warningAccent
        statusNotice == "EXTRA_TUBE" -> ext.successAccent
        else -> MaterialTheme.colorScheme.primary
    }

    AnimatedVisibility(
        visible = bannerMessage != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 }
    ) {
        if (bannerMessage != null) {
            Surface(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .testTag("status_notice_banner"),
                shape = RoundedCornerShape(14.dp),
                color = ext.glassSurface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isStuck || statusNotice == "NO_HINT") {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = bannerColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = bannerMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = bannerColor,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomControlDock(
    canUndo: Boolean,
    undoCount: Int,
    extraTubeUsed: Boolean,
    isCalculatingHint: Boolean,
    isLevelComplete: Boolean,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onHint: () -> Unit,
    onAddExtraTube: () -> Unit
) {
    val ext = LocalWaterSortColors.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = ext.glassSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, ext.glassBorder),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockActionButton(
                icon = Icons.AutoMirrored.Rounded.Undo,
                label = if (undoCount > 0) "${stringResource(R.string.action_undo)} ($undoCount)"
                else stringResource(R.string.action_undo),
                enabled = canUndo,
                accentColor = MaterialTheme.colorScheme.primary,
                testTag = "undo_button",
                modifier = Modifier.weight(1f),
                onClick = onUndo
            )
            DockActionButton(
                icon = Icons.Rounded.Replay,
                label = stringResource(R.string.action_restart),
                enabled = !isLevelComplete,
                accentColor = MaterialTheme.colorScheme.onSurface,
                testTag = "restart_button",
                modifier = Modifier.weight(1f),
                onClick = onRestart
            )
            DockActionButton(
                icon = Icons.Rounded.Lightbulb,
                label = stringResource(R.string.action_hint),
                enabled = !isLevelComplete && !isCalculatingHint,
                isLoading = isCalculatingHint,
                accentColor = ext.starGold,
                testTag = "hint_button",
                modifier = Modifier.weight(1f),
                onClick = onHint
            )
            DockActionButton(
                icon = Icons.Rounded.Add,
                label = stringResource(R.string.action_add_tube),
                enabled = !isLevelComplete && !extraTubeUsed,
                accentColor = ext.successAccent,
                testTag = "add_tube_button",
                modifier = Modifier.weight(1f),
                onClick = onAddExtraTube
            )
        }
    }
}

@Composable
private fun DockActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    accentColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    onClick: () -> Unit
) {
    val ext = LocalWaterSortColors.current
    val contentColor = if (enabled) accentColor else ext.textMuted.copy(alpha = 0.42f)

    Column(
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .testTag(testTag)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = accentColor
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (enabled) MaterialTheme.colorScheme.onSurface else ext.textMuted.copy(alpha = 0.45f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
