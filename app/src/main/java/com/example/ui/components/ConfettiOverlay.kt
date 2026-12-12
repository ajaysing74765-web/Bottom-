package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.domain.LiquidColor
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val startXFraction: Float,
    val phaseOffset: Float,
    val speed: Float,
    val swayAmplitude: Float,
    val widthDp: Float,
    val heightDp: Float,
    val color: Color,
    val spinRate: Float
)

@Composable
fun ConfettiOverlay(
    modifier: Modifier = Modifier
) {
    val pieces = remember {
        val rng = Random(2026)
        val palette = LiquidColor.entries.map { it.base }
        List(44) {
            ConfettiPiece(
                startXFraction = rng.nextFloat(),
                phaseOffset = rng.nextFloat(),
                speed = 0.65f + rng.nextFloat() * 0.75f,
                swayAmplitude = 14f + rng.nextFloat() * 26f,
                widthDp = 5f + rng.nextFloat() * 5f,
                heightDp = 9f + rng.nextFloat() * 7f,
                color = palette[it % palette.size],
                spinRate = 180f + rng.nextFloat() * 360f
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "confetti")
    val clock by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_clock"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        for (piece in pieces) {
            val progress = (clock * piece.speed + piece.phaseOffset) % 1f
            val y = -30f + progress * (size.height + 60f)
            val sway = sin(progress * 4f * PI.toFloat() + piece.phaseOffset * 6f) * piece.swayAmplitude
            val x = piece.startXFraction * size.width + sway
            val alpha = when {
                progress < 0.1f -> progress / 0.1f
                progress > 0.85f -> (1f - progress) / 0.15f
                else -> 1f
            }.coerceIn(0f, 1f)

            val w = piece.widthDp * density
            val h = piece.heightDp * density
            rotate(degrees = progress * piece.spinRate, pivot = Offset(x, y)) {
                drawRect(
                    color = piece.color.copy(alpha = alpha * 0.88f),
                    topLeft = Offset(x - w / 2f, y - h / 2f),
                    size = Size(w, h)
                )
            }
        }
    }
}
