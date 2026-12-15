package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.theme.Coral
import com.example.ui.theme.Cream
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.Mint
import com.example.ui.theme.SageGreen
import com.example.ui.theme.Sunlight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Evolving personal botanical garden hero backdrop.
 * Subtle decorative rewards (wildflowers, fluttering butterflies, sunlit motes, lush leaf garlands)
 * appear organically as the user's real plant collection, care actions, and cumulative XP grow.
 */
@Composable
fun EvolvingGardenBackdrop(
    xpBalance: Long,
    plantCount: Int,
    careActions: Long,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "garden_evolution")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "garden_phase"
    )
    val wingFlap by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "butterfly_wing"
    )

    val hasWildflowers = xpBalance >= 30L || plantCount >= 1
    val hasButterfly = xpBalance >= 90L || careActions >= 2
    val hasLushVines = xpBalance >= 200L || plantCount >= 3
    val hasGoldenMotes = xpBalance >= 350L || careActions >= 5

    Box(modifier = modifier) {
        Image(
            painter = painterResource(id = R.drawable.img_garden_backdrop_1797174077087),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Warm soft left-to-right veil so dashboard text & Sprout pop with effortless legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Cream.copy(alpha = 0.90f),
                            Cream.copy(alpha = 0.72f),
                            Cream.copy(alpha = 0.20f)
                        )
                    )
                )
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Stage 1 evolution: subtle blooming coral & sunlight wildflowers along bottom edge
            if (hasWildflowers) {
                val flowerPositions = listOf(
                    Triple(0.14f, 0.90f, Coral),
                    Triple(0.26f, 0.93f, Sunlight),
                    Triple(0.42f, 0.91f, Coral.copy(alpha = 0.85f)),
                    Triple(0.58f, 0.92f, Sunlight)
                )
                flowerPositions.forEachIndexed { idx, (xf, yf, petalColor) ->
                    val sway = sin(phase + idx) * 3f
                    val fx = w * xf + sway
                    val fy = h * yf
                    for (p in 0 until 5) {
                        val angle = p * (2f * PI / 5f)
                        drawCircle(
                            color = petalColor.copy(alpha = 0.85f),
                            radius = 5.5f,
                            center = Offset(fx + cos(angle).toFloat() * 6f, fy + sin(angle).toFloat() * 6f)
                        )
                    }
                    drawCircle(color = ForestGreen, radius = 3.2f, center = Offset(fx, fy))
                }
            }

            // Stage 2 evolution: gentle animated fluttering butterfly
            if (hasButterfly) {
                val bx = w * 0.72f + cos(phase).toFloat() * w * 0.08f
                val by = h * 0.24f + sin(phase * 2f).toFloat() * h * 0.06f
                rotate(degrees = sin(phase).toFloat() * 14f, pivot = Offset(bx, by)) {
                    drawOval(
                        color = Sunlight.copy(alpha = 0.92f),
                        topLeft = Offset(bx - 16f * wingFlap, by - 12f),
                        size = Size(16f * wingFlap, 18f)
                    )
                    drawOval(
                        color = Coral.copy(alpha = 0.85f),
                        topLeft = Offset(bx, by - 12f),
                        size = Size(16f * wingFlap, 18f)
                    )
                    drawLine(
                        color = ForestGreen,
                        start = Offset(bx, by - 10f),
                        end = Offset(bx, by + 10f),
                        strokeWidth = 2.5f
                    )
                }
            }

            // Stage 3 evolution: delicate hanging botanical leaf accents in upper corners
            if (hasLushVines) {
                for (i in 0..3) {
                    val lx = w * (0.04f + i * 0.055f)
                    val ly = h * (0.06f + i * 0.04f) + sin(phase + i).toFloat() * 3f
                    rotate(degrees = 25f + i * 10f, pivot = Offset(lx, ly)) {
                        drawOval(
                            color = if (i % 2 == 0) SageGreen.copy(alpha = 0.55f) else Mint.copy(alpha = 0.75f),
                            topLeft = Offset(lx - 10f, ly - 5f),
                            size = Size(20f, 10f)
                        )
                    }
                }
            }

            // Stage 4 evolution: warm golden sunlit dust motes
            if (hasGoldenMotes) {
                for (i in 0..5) {
                    val mx = w * (0.35f + i * 0.11f) + sin(phase + i * 1.1f).toFloat() * 12f
                    val my = h * (0.20f + (i % 3) * 0.22f) + cos(phase + i).toFloat() * 10f
                    val alpha = (0.25f + 0.35f * ((sin(phase + i) + 1f) / 2f)).toFloat()
                    drawCircle(
                        color = Sunlight.copy(alpha = alpha),
                        radius = 4.5f,
                        center = Offset(mx, my)
                    )
                }
            }
        }
    }
}
