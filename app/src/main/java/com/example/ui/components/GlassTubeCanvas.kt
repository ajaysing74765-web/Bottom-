package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.TubeState
import com.example.ui.theme.LocalWaterSortColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlassTubeItem(
    tube: TubeState,
    index: Int,
    tubeWidth: Dp,
    tubeHeight: Dp,
    isSelected: Boolean,
    isHintSource: Boolean,
    isHintTarget: Boolean,
    isInvalidTarget: Boolean,
    invalidShakeToken: Long,
    justCompletedToken: Long,
    isRecentlyCompleted: Boolean,
    symbolsEnabled: Boolean,
    onTopAnchorPositioned: (Int, Offset) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalWaterSortColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    val liftOffset by animateDpAsState(
        targetValue = if (isSelected) (-16).dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tube_lift"
    )

    val tiltAngle by animateFloatAsState(
        targetValue = if (isSelected) -4.2f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tube_tilt"
    )

    val animatedFillLevel by animateFloatAsState(
        targetValue = tube.segments.size.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "liquid_fill_level"
    )

    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(isInvalidTarget, invalidShakeToken) {
        if (isInvalidTarget && invalidShakeToken > 0L) {
            shakeOffset.snapTo(0f)
            val keyframes = listOf(-12f, 11f, -8f, 6f, -3f, 0f)
            for (target in keyframes) {
                shakeOffset.animateTo(target, animationSpec = tween(42, easing = LinearEasing))
            }
        }
    }

    val burstProgress = remember { Animatable(1f) }
    LaunchedEffect(isRecentlyCompleted, justCompletedToken) {
        if (isRecentlyCompleted && justCompletedToken > 0L) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, animationSpec = tween(650, easing = FastOutSlowInEasing))
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "liquid_ambient")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val hintPulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hint_pulse"
    )

    val topColor = tube.topColor
    val accessibilityDesc = when {
        tube.isEmpty -> stringResource(R.string.cd_tube_empty, index + 1)
        tube.isCompleted && topColor != null -> stringResource(
            R.string.cd_tube_completed,
            index + 1,
            topColor.hinglishName
        )
        topColor != null -> stringResource(
            R.string.cd_tube_filled,
            index + 1,
            tube.segments.size,
            topColor.hinglishName
        )
        else -> stringResource(R.string.cd_tube_empty, index + 1)
    }

    val interactionSource = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(tubeWidth + 14.dp)
            .semantics { contentDescription = accessibilityDesc }
            .testTag("tube_$index")
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        // Top status indicator slot (Completed badge or Hint direction arrow)
        Box(
            modifier = Modifier.height(22.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = tube.isCompleted,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(ext.completedRim),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color(0xFF101A35),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            if (!tube.isCompleted && (isHintSource || isHintTarget)) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            alpha = hintPulse
                            translationY = if (isHintSource) -2f * hintPulse else 2f * hintPulse
                        }
                        .clip(CircleShape)
                        .background(if (isHintSource) primaryColor else secondaryColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isHintSource) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = Color(0xFF0A0F1F),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Box(
            modifier = Modifier
                .width(tubeWidth)
                .height(tubeHeight)
                .offset(y = liftOffset)
                .graphicsLayer {
                    translationX = shakeOffset.value
                    rotationZ = tiltAngle
                }
                .onGloballyPositioned { coords ->
                    val rootPos = coords.positionInRoot()
                    val topCenter = Offset(
                        x = rootPos.x + coords.size.width / 2f,
                        y = rootPos.y + coords.size.height * 0.08f
                    )
                    onTopAnchorPositioned(index, topCenter)
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val rimHeight = h * 0.07f
                val rimOverhang = w * 0.09f
                val bodyLeft = rimOverhang
                val bodyRight = w - rimOverhang
                val bodyWidth = bodyRight - bodyLeft
                val bodyTop = rimHeight
                val bodyBottom = h - 4.dp.toPx()
                val bottomRadius = bodyWidth / 2f
                val cornerInset = 2.dp.toPx()

                // Ambient glow behind selected, completed, or hinted tubes
                val glowColor = when {
                    isSelected && topColor != null -> topColor.base.copy(alpha = 0.36f)
                    isHintSource -> primaryColor.copy(alpha = 0.35f * hintPulse)
                    isHintTarget -> secondaryColor.copy(alpha = 0.35f * hintPulse)
                    tube.isCompleted && topColor != null -> ext.completedRim.copy(alpha = 0.28f)
                    else -> Color.Transparent
                }
                if (glowColor != Color.Transparent) {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(glowColor, Color.Transparent),
                            center = Offset(w / 2f, h * 0.56f),
                            radius = w * 0.95f
                        ),
                        topLeft = Offset(-w * 0.15f, bodyTop - 6.dp.toPx()),
                        size = Size(w * 1.3f, h * 1.05f),
                        cornerRadius = CornerRadius(bottomRadius, bottomRadius)
                    )
                }

                // Define glass body inner path (rounded U-bottom)
                val innerLeft = bodyLeft + cornerInset
                val innerRight = bodyRight - cornerInset
                val innerWidth = innerRight - innerLeft
                val innerTop = bodyTop + 2.dp.toPx()
                val innerBottom = bodyBottom - cornerInset
                val innerRadius = innerWidth / 2f

                val tubeBodyPath = Path().apply {
                    moveTo(bodyLeft, bodyTop)
                    lineTo(bodyLeft, bodyBottom - bottomRadius)
                    arcTo(
                        rect = Rect(bodyLeft, bodyBottom - bottomRadius * 2f, bodyRight, bodyBottom),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = -180f,
                        forceMoveTo = false
                    )
                    lineTo(bodyRight, bodyTop)
                    close()
                }

                val innerLiquidClipPath = Path().apply {
                    moveTo(innerLeft, innerTop)
                    lineTo(innerLeft, innerBottom - innerRadius)
                    arcTo(
                        rect = Rect(innerLeft, innerBottom - innerRadius * 2f, innerRight, innerBottom),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = -180f,
                        forceMoveTo = false
                    )
                    lineTo(innerRight, innerTop)
                    close()
                }

                // Soft frosted glass interior fill
                drawPath(path = tubeBodyPath, color = ext.tubeInner)

                // Draw liquid layers inside clipped interior
                if (tube.segments.isNotEmpty() && animatedFillLevel > 0.02f) {
                    val usableHeight = (innerBottom - innerTop) * 0.86f
                    val unitHeight = usableHeight / TubeState.CAPACITY.toFloat()
                    val clampedTotal = animatedFillLevel.coerceIn(0f, TubeState.CAPACITY.toFloat())
                    val actualCount = tube.segments.size

                    clipPath(innerLiquidClipPath) {
                        for (segIdx in 0 until actualCount) {
                            val color = tube.segments[segIdx]
                            val segBottomY = innerBottom - segIdx * unitHeight
                            val rawTopUnits = minOf((segIdx + 1).toFloat(), clampedTotal)
                            if (rawTopUnits <= segIdx.toFloat()) continue
                            val segTopY = innerBottom - rawTopUnits * unitHeight
                            val isTopSegment = segIdx == actualCount - 1

                            if (isTopSegment) {
                                // Curved gentle meniscus wave on top surface
                                val waveAmp = if (isSelected) 3.dp.toPx() else 1.8.dp.toPx()
                                val liquidPath = Path().apply {
                                    moveTo(innerLeft, segBottomY + 1.5f)
                                    lineTo(innerLeft, segTopY)
                                    val steps = 12
                                    for (s in 1..steps) {
                                        val frac = s.toFloat() / steps
                                        val x = innerLeft + innerWidth * frac
                                        val waveY = segTopY + sin(wavePhase + frac * PI.toFloat() * 2f) * waveAmp
                                        lineTo(x, waveY)
                                    }
                                    lineTo(innerRight, segBottomY + 1.5f)
                                    close()
                                }
                                drawPath(
                                    path = liquidPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(color.highlight, color.base, color.deep),
                                        startY = segTopY - waveAmp,
                                        endY = segBottomY
                                    )
                                )
                                // Glossy top liquid meniscus rim sheen
                                drawOval(
                                    color = Color.White.copy(alpha = 0.28f),
                                    topLeft = Offset(innerLeft + innerWidth * 0.1f, segTopY - 2.dp.toPx()),
                                    size = Size(innerWidth * 0.8f, 4.5.dp.toPx())
                                )
                            } else {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(color.base, color.deep),
                                        startY = segTopY,
                                        endY = segBottomY
                                    ),
                                    topLeft = Offset(innerLeft, segTopY - 0.8f),
                                    size = Size(innerWidth, (segBottomY - segTopY) + 1.8f)
                                )
                            }

                            // Subtle horizontal divider sheen between different adjacent colors
                            if (segIdx > 0 && tube.segments[segIdx - 1] != color) {
                                drawLine(
                                    color = Color.White.copy(alpha = 0.20f),
                                    start = Offset(innerLeft, segBottomY),
                                    end = Offset(innerRight, segBottomY),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                        }

                        // Rising tiny translucent micro-bubbles inside liquid
                        val topLiquidY = innerBottom - clampedTotal * unitHeight
                        val liquidHeight = (innerBottom - topLiquidY).coerceAtLeast(1f)
                        for (b in 0..2) {
                            val progress = ((wavePhase / (2.0 * PI).toFloat()) + b * 0.33f) % 1f
                            val bx = innerLeft + innerWidth * (0.25f + b * 0.24f) +
                                sin(wavePhase + b * 2f) * 2.dp.toPx()
                            val by = innerBottom - progress * liquidHeight
                            val br = (1.6f + (b % 2) * 0.9f).dp.toPx()
                            drawCircle(
                                color = Color.White.copy(alpha = 0.26f * (1f - progress)),
                                radius = br,
                                center = Offset(bx, by)
                            )
                        }
                    }
                }

                // Specular glass highlight streak along left inner wall
                val streakX = bodyLeft + bodyWidth * 0.17f
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            ext.tubeHighlight,
                            ext.tubeHighlight.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        startY = bodyTop + 8.dp.toPx(),
                        endY = bodyBottom - bottomRadius * 0.6f
                    ),
                    start = Offset(streakX, bodyTop + 8.dp.toPx()),
                    end = Offset(streakX, bodyBottom - bottomRadius * 0.7f),
                    strokeWidth = (bodyWidth * 0.11f).coerceIn(2.5.dp.toPx(), 5.5.dp.toPx()),
                    cap = StrokeCap.Round
                )

                // Soft right-edge interior glass shading
                val shadowX = bodyRight - bodyWidth * 0.12f
                drawLine(
                    color = ext.tubeShadow,
                    start = Offset(shadowX, bodyTop + 10.dp.toPx()),
                    end = Offset(shadowX, bodyBottom - bottomRadius * 0.7f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Crisp glass outline (highlights on selection / completion / hint)
                val outlineColor = when {
                    isSelected -> primaryColor
                    isHintSource -> primaryColor.copy(alpha = hintPulse)
                    isHintTarget -> secondaryColor.copy(alpha = hintPulse)
                    tube.isCompleted -> ext.completedRim
                    else -> ext.tubeRim
                }
                val outlineWidth = if (isSelected || tube.isCompleted || isHintSource || isHintTarget) {
                    2.6.dp.toPx()
                } else {
                    1.8.dp.toPx()
                }

                drawPath(
                    path = tubeBodyPath,
                    color = outlineColor,
                    style = Stroke(width = outlineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Flared laboratory test-tube lip at top
                val lipRectHeight = rimHeight.coerceAtLeast(6.dp.toPx())
                drawRoundRect(
                    color = ext.tubeInner.copy(alpha = 0.55f),
                    topLeft = Offset(0f, 1.dp.toPx()),
                    size = Size(w, lipRectHeight),
                    cornerRadius = CornerRadius(lipRectHeight / 2f, lipRectHeight / 2f)
                )
                drawRoundRect(
                    color = outlineColor,
                    topLeft = Offset(0f, 1.dp.toPx()),
                    size = Size(w, lipRectHeight),
                    cornerRadius = CornerRadius(lipRectHeight / 2f, lipRectHeight / 2f),
                    style = Stroke(width = outlineWidth)
                )

                // Sparkle burst when this tube just completed
                if (burstProgress.value < 0.99f && topColor != null) {
                    val p = burstProgress.value
                    val center = Offset(w / 2f, bodyTop)
                    for (spark in 0 until 8) {
                        val angle = (spark * 45.0) * PI / 180.0
                        val dist = p * w * 0.85f
                        val sx = center.x + (cos(angle) * dist).toFloat()
                        val sy = center.y + (sin(angle) * dist * 0.65f).toFloat()
                        drawCircle(
                            color = if (spark % 2 == 0) ext.completedRim.copy(alpha = 1f - p) else topColor.highlight.copy(alpha = 1f - p),
                            radius = (3.5.dp.toPx() * (1f - p * 0.6f)).coerceAtLeast(1f),
                            center = Offset(sx, sy)
                        )
                    }
                }
            }

            // Optional Colorblind Accessibility Symbols layered over each segment
            if (symbolsEnabled && tube.segments.isNotEmpty()) {
                val usableHeight = tubeHeight * 0.78f
                val slotHeight = usableHeight / TubeState.CAPACITY
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 8.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        for (segIdx in tube.segments.lastIndex downTo 0) {
                            val color = tube.segments[segIdx]
                            Box(
                                modifier = Modifier.height(slotHeight),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = color.symbolTag,
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
