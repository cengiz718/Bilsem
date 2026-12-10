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
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralError
import com.example.ui.theme.MintTertiary
import com.example.ui.theme.PlumViolet
import com.example.ui.theme.SkyCyan
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val xFrac: Float,
    val yOffset: Float,
    val speed: Float,
    val sizeDp: Float,
    val color: Color,
    val phase: Float
)

@Composable
fun ConfettiOverlay(
    modifier: Modifier = Modifier,
    particleCount: Int = 36
) {
    val palette = remember {
        listOf(CobaltPrimary, AmberSecondary, MintTertiary, CoralError, PlumViolet, SkyCyan)
    }
    val particles = remember(particleCount) {
        val rng = Random(42)
        List(particleCount) {
            ConfettiParticle(
                xFrac = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = 0.6f + rng.nextFloat() * 0.9f,
                sizeDp = 7f + rng.nextFloat() * 7f,
                color = palette[it % palette.size],
                phase = rng.nextFloat() * 6.28f
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "confetti")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_progress"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        particles.forEach { p ->
            val yFrac = (p.yOffset + progress * p.speed) % 1.1f - 0.05f
            val x = p.xFrac * size.width + sin(progress * 6.28f + p.phase) * 18f
            val y = yFrac * size.height
            val s = p.sizeDp.dp.toPx()
            rotate(degrees = progress * 360f * p.speed + p.phase * 50f, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color.copy(alpha = 0.85f),
                    topLeft = Offset(x - s / 2f, y - s / 3f),
                    size = Size(s, s * 0.65f)
                )
            }
        }
    }
}
