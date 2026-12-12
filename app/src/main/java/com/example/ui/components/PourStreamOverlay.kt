package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.domain.ActivePourAnimation
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun PourStreamOverlay(
    activePour: ActivePourAnimation?,
    tubeAnchors: Map<Int, Offset>,
    overlayRootOffset: Offset,
    modifier: Modifier = Modifier
) {
    if (activePour == null) return
    val rawStart = tubeAnchors[activePour.fromIndex] ?: return
    val rawEnd = tubeAnchors[activePour.toIndex] ?: return

    val progress = remember(activePour.token) { Animatable(0f) }
    LaunchedEffect(activePour.token) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 390, easing = FastOutSlowInEasing)
        )
    }

    val start = Offset(rawStart.x - overlayRootOffset.x, rawStart.y - overlayRootOffset.y)
    val end = Offset(rawEnd.x - overlayRootOffset.x, rawEnd.y - overlayRootOffset.y)

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        val midX = (start.x + end.x) / 2f
        val arcLift = (72.dp.toPx() + kotlin.math.abs(end.x - start.x) * 0.16f).coerceAtMost(150.dp.toPx())
        val control = Offset(midX, minOf(start.y, end.y) - arcLift)

        // Draw animated pouring stream tail -> head along quadratic bezier
        val tHead = (p * 1.45f).coerceIn(0f, 1f)
        val tTail = ((p - 0.30f) * 1.45f).coerceIn(0f, 1f)

        if (tHead > tTail) {
            val streamPath = Path()
            val steps = 22
            for (i in 0..steps) {
                val t = tTail + (tHead - tTail) * (i.toFloat() / steps)
                val pt = quadBezier(start, control, end, t)
                if (i == 0) streamPath.moveTo(pt.x, pt.y) else streamPath.lineTo(pt.x, pt.y)
            }

            val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f)
            val strokePx = (5.5f + activePour.count * 1.2f).dp.toPx()

            // Outer liquid glow
            drawPath(
                path = streamPath,
                color = activePour.color.highlight.copy(alpha = alpha * 0.45f),
                style = Stroke(width = strokePx * 1.9f, cap = StrokeCap.Round)
            )
            // Core luminous liquid stream
            drawPath(
                path = streamPath,
                brush = Brush.linearGradient(
                    colors = listOf(activePour.color.highlight, activePour.color.base),
                    start = start,
                    end = end
                ),
                alpha = alpha.coerceAtLeast(0.15f),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        // Splash droplets at target opening during landing phase
        if (p > 0.42f) {
            val splashP = ((p - 0.42f) / 0.58f).coerceIn(0f, 1f)
            val splashAlpha = (1f - splashP).coerceIn(0f, 1f)
            val spread = 24.dp.toPx() * splashP
            val lift = -22.dp.toPx() * sin(splashP * PI.toFloat())
            val droplets = listOf(
                Offset(end.x - spread, end.y + lift),
                Offset(end.x + spread, end.y + lift * 0.85f),
                Offset(end.x - spread * 0.45f, end.y + lift * 1.25f),
                Offset(end.x + spread * 0.55f, end.y + lift * 1.15f)
            )
            for (d in droplets) {
                drawCircle(
                    color = activePour.color.highlight.copy(alpha = splashAlpha * 0.9f),
                    radius = (3.5.dp.toPx() * (1f - splashP * 0.45f)).coerceAtLeast(1f),
                    center = d
                )
            }
            // Soft ring ripple at target tube mouth
            drawCircle(
                color = Color.White.copy(alpha = splashAlpha * 0.45f),
                radius = 16.dp.toPx() * splashP,
                center = end,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

private fun quadBezier(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val u = 1f - t
    val x = u * u * p0.x + 2f * u * t * p1.x + t * t * p2.x
    val y = u * u * p0.y + 2f * u * t * p1.y + t * t * p2.y
    return Offset(x, y)
}
