package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.SproutMood
import com.example.ui.theme.Charcoal
import com.example.ui.theme.Coral
import com.example.ui.theme.Earth
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.Mint
import com.example.ui.theme.SageGreen
import com.example.ui.theme.Sunlight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sprout — Original 3D-shaded interactive animated tree mascot for PlantVision AI.
 * Features rounded volumetric leafy canopy, small wooden trunk with root feet,
 * tiny expressive arms, large glossy eyes, rosy cheeks, and signature double sprout leaf on top.
 * Implements all 8 animation states: IDLE, HAPPY, CURIOUS, THINKING, CELEBRATING,
 * CONCERNED, SLEEPING, and ENCOURAGING.
 */
@Composable
fun SproutMascot(
    mood: SproutMood,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp,
    onTap: (() -> Unit)? = null
) {
    var tapPulse by remember { mutableStateOf(false) }
    val tapScale by animateFloatAsState(
        targetValue = if (tapPulse) 1.08f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        finishedListener = { tapPulse = false },
        label = "sprout_tap_scale"
    )

    val infinite = rememberInfiniteTransition(label = "sprout_motion")

    val breathPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    SproutMood.SLEEPING -> 4200
                    SproutMood.CELEBRATING -> 1100
                    SproutMood.HAPPY -> 1500
                    else -> 2800
                },
                easing = LinearEasing
            )
        ),
        label = "breath_phase"
    )

    val blinkCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing)
        ),
        label = "blink_cycle"
    )

    val particleCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particle_cycle"
    )

    val waveAngle by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_angle"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(size)
            .testTag("sprout_mascot")
            .semantics { contentDescription = "Sprout mascot feeling ${mood.label}" }
            .then(
                if (onTap != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button
                    ) {
                        tapPulse = true
                        onTap()
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f

            val sinB = sin(breathPhase)
            val cosB = cos(breathPhase)

            // Mood-driven body kinematics
            val jumpOffsetY = when (mood) {
                SproutMood.CELEBRATING -> -kotlin.math.abs(sinB) * h * 0.11f
                SproutMood.HAPPY -> -kotlin.math.abs(sinB) * h * 0.055f
                SproutMood.ENCOURAGING -> -kotlin.math.abs(sinB) * h * 0.03f
                else -> sinB * h * 0.015f
            }

            val swayDeg = when (mood) {
                SproutMood.CURIOUS -> sinB * 7f
                SproutMood.SLEEPING -> sinB * 4.5f
                SproutMood.CONCERNED -> -3.5f + sinB * 1.5f
                SproutMood.CELEBRATING -> sinB * 6f
                else -> sinB * 2.5f
            }

            val breathScaleX = (1f + sinB * 0.022f) * tapScale
            val breathScaleY = (1f - sinB * 0.022f) * tapScale

            // Ground shadow responds to jump height
            val shadowScale = (1f + jumpOffsetY / (h * 0.35f)).coerceIn(0.65f, 1.05f)
            drawOval(
                color = ForestGreen.copy(alpha = 0.16f * shadowScale),
                topLeft = Offset(cx - w * 0.28f * shadowScale, h * 0.87f),
                size = Size(w * 0.56f * shadowScale, h * 0.085f * shadowScale)
            )

            // Celebrating animated falling leaves particles
            if (mood == SproutMood.CELEBRATING) {
                drawCelebrationLeaves(w, h, particleCycle)
            }

            // Sleeping floating Zs
            if (mood == SproutMood.SLEEPING) {
                drawSleepMotes(w, h, particleCycle)
            }

            // Thinking botanical thought bubbles
            if (mood == SproutMood.THINKING) {
                drawThoughtBubbles(w, h, particleCycle)
            }

            withTransform({
                translate(left = 0f, top = jumpOffsetY)
                rotate(degrees = swayDeg, pivot = Offset(cx, h * 0.84f))
                scale(scaleX = breathScaleX, scaleY = breathScaleY, pivot = Offset(cx, h * 0.78f))
            }) {
                // 1. Small wooden trunk with gentle 3D shading & little root feet
                drawWoodenTrunkAndRoots(cx, w, h)

                // 2. Tiny wooden arms with mood gestures
                drawSproutArms(cx, w, h, mood, waveAngle, sinB)

                // 3. Rounded 3D volumetric leafy canopy
                drawLeafyCanopy(cx, w, h, mood)

                // 4. Distinctive top sprout double-leaf
                drawTopSproutLeaf(cx, w, h, mood, sinB, cosB)

                // 5. Large expressive eyes, rosy cheeks & animated mouth
                val isBlinking = mood != SproutMood.SLEEPING && blinkCycle > 0.94f
                drawSproutFace(cx, w, h, mood, isBlinking, sinB, cosB)
            }
        }
    }
}

private fun DrawScope.drawWoodenTrunkAndRoots(cx: Float, w: Float, h: Float) {
    val trunkTop = h * 0.62f
    val trunkBottom = h * 0.85f
    val trunkWidthTop = w * 0.17f
    val trunkWidthBottom = w * 0.24f

    val trunkPath = Path().apply {
        moveTo(cx - trunkWidthTop * 0.5f, trunkTop)
        cubicTo(
            cx - trunkWidthTop * 0.55f, h * 0.75f,
            cx - trunkWidthBottom * 0.65f, h * 0.82f,
            cx - trunkWidthBottom * 0.82f, trunkBottom
        )
        // Little left root foot
        quadraticTo(cx - trunkWidthBottom * 0.45f, h * 0.89f, cx - w * 0.03f, h * 0.855f)
        // Center arch between root feet
        quadraticTo(cx, h * 0.835f, cx + w * 0.03f, h * 0.855f)
        // Little right root foot
        quadraticTo(cx + trunkWidthBottom * 0.45f, h * 0.89f, cx + trunkWidthBottom * 0.82f, trunkBottom)
        cubicTo(
            cx + trunkWidthBottom * 0.65f, h * 0.82f,
            cx + trunkWidthTop * 0.55f, h * 0.75f,
            cx + trunkWidthTop * 0.5f, trunkTop
        )
        close()
    }

    drawPath(
        path = trunkPath,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF7D5836), Color(0xFFA97B4F), Color(0xFF6B4729)),
            startX = cx - trunkWidthBottom,
            endX = cx + trunkWidthBottom
        )
    )

    // Subtle bark highlights
    drawLine(
        color = Color(0xFF5A3B22).copy(alpha = 0.45f),
        start = Offset(cx - w * 0.025f, h * 0.70f),
        end = Offset(cx - w * 0.035f, h * 0.80f),
        strokeWidth = w * 0.012f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFFD2A87E).copy(alpha = 0.45f),
        start = Offset(cx + w * 0.02f, h * 0.69f),
        end = Offset(cx + w * 0.03f, h * 0.78f),
        strokeWidth = w * 0.01f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawSproutArms(
    cx: Float,
    w: Float,
    h: Float,
    mood: SproutMood,
    waveAngle: Float,
    sinB: Float
) {
    val armColor = Color(0xFF8B623D)
    val armStroke = Stroke(width = w * 0.042f, cap = StrokeCap.Round)

    val leftShoulder = Offset(cx - w * 0.11f, h * 0.71f)
    val rightShoulder = Offset(cx + w * 0.11f, h * 0.71f)

    val leftEnd = when (mood) {
        SproutMood.CELEBRATING -> Offset(cx - w * 0.29f, h * 0.56f + sinB * h * 0.03f)
        SproutMood.HAPPY -> Offset(cx - w * 0.27f, h * 0.64f)
        SproutMood.CONCERNED -> Offset(cx - w * 0.21f, h * 0.76f)
        SproutMood.SLEEPING -> Offset(cx - w * 0.20f, h * 0.77f)
        else -> Offset(cx - w * 0.24f, h * 0.72f + sinB * h * 0.015f)
    }

    val rightEnd = when (mood) {
        SproutMood.ENCOURAGING -> Offset(
            cx + w * 0.29f + waveAngle * w * 0.03f,
            h * 0.56f - waveAngle * h * 0.04f
        )
        SproutMood.CELEBRATING -> Offset(cx + w * 0.29f, h * 0.56f - sinB * h * 0.03f)
        SproutMood.THINKING -> Offset(cx + w * 0.13f, h * 0.63f) // Hand near chin
        SproutMood.HAPPY -> Offset(cx + w * 0.27f, h * 0.64f)
        SproutMood.CONCERNED -> Offset(cx + w * 0.21f, h * 0.76f)
        SproutMood.SLEEPING -> Offset(cx + w * 0.20f, h * 0.77f)
        else -> Offset(cx + w * 0.24f, h * 0.72f - sinB * h * 0.015f)
    }

    val leftPath = Path().apply {
        moveTo(leftShoulder.x, leftShoulder.y)
        quadraticTo((leftShoulder.x + leftEnd.x) * 0.5f, h * 0.74f, leftEnd.x, leftEnd.y)
    }
    val rightPath = Path().apply {
        moveTo(rightShoulder.x, rightShoulder.y)
        quadraticTo((rightShoulder.x + rightEnd.x) * 0.5f, h * 0.72f, rightEnd.x, rightEnd.y)
    }

    drawPath(leftPath, color = armColor, style = armStroke)
    drawPath(rightPath, color = armColor, style = armStroke)
}

private fun DrawScope.drawLeafyCanopy(cx: Float, w: Float, h: Float, mood: SproutMood) {
    val canopyCenterY = h * 0.45f

    // Back canopy shadow puffs (gives plush 3D botanical silhouette)
    val puffs = listOf(
        Triple(Offset(cx - w * 0.23f, canopyCenterY + h * 0.03f), w * 0.18f, Color(0xFF4F825C)),
        Triple(Offset(cx + w * 0.23f, canopyCenterY + h * 0.03f), w * 0.18f, Color(0xFF4F825C)),
        Triple(Offset(cx - w * 0.18f, canopyCenterY - h * 0.11f), w * 0.18f, Color(0xFF639A70)),
        Triple(Offset(cx + w * 0.18f, canopyCenterY - h * 0.11f), w * 0.18f, Color(0xFF639A70)),
        Triple(Offset(cx, canopyCenterY - h * 0.16f), w * 0.21f, Color(0xFF72AA7E))
    )

    puffs.forEach { (center, radius, color) ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.98f), ForestGreen.copy(alpha = 0.85f)),
                center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                radius = radius * 1.4f
            ),
            radius = radius,
            center = center
        )
    }

    // Main central 3D plush canopy sphere
    val mainRadius = w * 0.29f
    val mainCenter = Offset(cx, canopyCenterY + h * 0.02f)
    val canopyHighlight = if (mood == SproutMood.CONCERNED) Color(0xFF8BB893) else Color(0xFFA2CE9E)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                canopyHighlight,
                SageGreen,
                Color(0xFF4E815B)
            ),
            center = Offset(mainCenter.x - mainRadius * 0.28f, mainCenter.y - mainRadius * 0.32f),
            radius = mainRadius * 1.45f
        ),
        radius = mainRadius,
        center = mainCenter
    )

    // Soft leaf cluster accents near crown
    drawOval(
        color = Mint.copy(alpha = 0.28f),
        topLeft = Offset(cx - w * 0.16f, canopyCenterY - h * 0.20f),
        size = Size(w * 0.16f, h * 0.085f)
    )
}

private fun DrawScope.drawTopSproutLeaf(
    cx: Float,
    w: Float,
    h: Float,
    mood: SproutMood,
    sinB: Float,
    cosB: Float
) {
    val stemBase = Offset(cx, h * 0.23f)
    val stemBend = when (mood) {
        SproutMood.CONCERNED -> w * 0.04f
        SproutMood.CURIOUS -> w * 0.03f * sinB
        else -> w * 0.015f * cosB
    }
    val stemTip = Offset(
        cx + stemBend,
        if (mood == SproutMood.CONCERNED) h * 0.175f else h * 0.135f
    )

    val stemPath = Path().apply {
        moveTo(stemBase.x, stemBase.y)
        quadraticTo(cx + stemBend * 0.4f, h * 0.18f, stemTip.x, stemTip.y)
    }
    drawPath(
        path = stemPath,
        color = Color(0xFF5D9468),
        style = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
    )

    val leafDroop = if (mood == SproutMood.CONCERNED) 22f else 0f

    // Right signature sprout leaf
    rotate(degrees = -28f + leafDroop + sinB * 5f, pivot = stemTip) {
        val rightLeaf = Path().apply {
            moveTo(stemTip.x, stemTip.y)
            cubicTo(
                stemTip.x + w * 0.03f, stemTip.y - h * 0.07f,
                stemTip.x + w * 0.13f, stemTip.y - h * 0.06f,
                stemTip.x + w * 0.13f, stemTip.y - h * 0.01f
            )
            cubicTo(
                stemTip.x + w * 0.11f, stemTip.y + h * 0.04f,
                stemTip.x + w * 0.03f, stemTip.y + h * 0.03f,
                stemTip.x, stemTip.y
            )
            close()
        }
        drawPath(
            path = rightLeaf,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFC8E7B4), SageGreen),
                start = stemTip,
                end = Offset(stemTip.x + w * 0.12f, stemTip.y)
            )
        )
    }

    // Smaller left companion leaf
    rotate(degrees = 26f - leafDroop - sinB * 4f, pivot = stemTip) {
        val leftLeaf = Path().apply {
            moveTo(stemTip.x, stemTip.y)
            cubicTo(
                stemTip.x - w * 0.02f, stemTip.y - h * 0.055f,
                stemTip.x - w * 0.10f, stemTip.y - h * 0.045f,
                stemTip.x - w * 0.10f, stemTip.y - h * 0.005f
            )
            cubicTo(
                stemTip.x - w * 0.08f, stemTip.y + h * 0.03f,
                stemTip.x - w * 0.02f, stemTip.y + h * 0.02f,
                stemTip.x, stemTip.y
            )
            close()
        }
        drawPath(
            path = leftLeaf,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFB5DC9F), Color(0xFF699D74)),
                start = stemTip,
                end = Offset(stemTip.x - w * 0.10f, stemTip.y)
            )
        )
    }
}

private fun DrawScope.drawSproutFace(
    cx: Float,
    w: Float,
    h: Float,
    mood: SproutMood,
    isBlinking: Boolean,
    sinB: Float,
    cosB: Float
) {
    val eyeY = h * 0.47f
    val eyeSpread = w * 0.105f
    val leftEyeCenter = Offset(cx - eyeSpread, eyeY)
    val rightEyeCenter = Offset(cx + eyeSpread, eyeY)
    val eyeRadius = w * 0.048f

    // Rosy terracotta/coral cheeks
    val cheekY = h * 0.535f
    val cheekAlpha = if (mood == SproutMood.HAPPY || mood == SproutMood.CELEBRATING) 0.72f else 0.48f
    drawOval(
        color = Coral.copy(alpha = cheekAlpha),
        topLeft = Offset(cx - w * 0.195f, cheekY),
        size = Size(w * 0.075f, h * 0.042f)
    )
    drawOval(
        color = Coral.copy(alpha = cheekAlpha),
        topLeft = Offset(cx + w * 0.12f, cheekY),
        size = Size(w * 0.075f, h * 0.042f)
    )

    // Eyes
    if (mood == SproutMood.SLEEPING || isBlinking) {
        val eyeStroke = Stroke(width = w * 0.02f, cap = StrokeCap.Round)
        listOf(leftEyeCenter, rightEyeCenter).forEach { c ->
            val closedPath = Path().apply {
                moveTo(c.x - eyeRadius * 0.85f, c.y)
                quadraticTo(c.x, c.y + eyeRadius * 0.75f, c.x + eyeRadius * 0.85f, c.y)
            }
            drawPath(closedPath, color = ForestGreen, style = eyeStroke)
        }
    } else if (mood == SproutMood.HAPPY || mood == SproutMood.CELEBRATING) {
        // Joyful sparkling crescent eyes / glossy happy eyes
        val pupilOffset = Offset(0f, -eyeRadius * 0.12f)
        drawGlossyEye(leftEyeCenter, eyeRadius, pupilOffset)
        drawGlossyEye(rightEyeCenter, eyeRadius, pupilOffset)
    } else {
        val pupilOffset = when (mood) {
            SproutMood.CURIOUS -> Offset(sinB * eyeRadius * 0.45f, cosB * eyeRadius * 0.15f)
            SproutMood.THINKING -> Offset(eyeRadius * 0.25f, -eyeRadius * 0.42f)
            SproutMood.CONCERNED -> Offset(0f, eyeRadius * 0.18f)
            else -> Offset(0f, 0f)
        }
        drawGlossyEye(leftEyeCenter, eyeRadius, pupilOffset)
        drawGlossyEye(rightEyeCenter, eyeRadius, pupilOffset)
    }

    // Worried eyebrows + small caring dewdrop when concerned
    if (mood == SproutMood.CONCERNED) {
        val browStroke = Stroke(width = w * 0.015f, cap = StrokeCap.Round)
        drawLine(
            color = ForestGreen,
            start = Offset(leftEyeCenter.x - eyeRadius, leftEyeCenter.y - eyeRadius * 1.1f),
            end = Offset(leftEyeCenter.x + eyeRadius * 0.6f, leftEyeCenter.y - eyeRadius * 1.55f),
            strokeWidth = browStroke.width,
            cap = StrokeCap.Round
        )
        drawLine(
            color = ForestGreen,
            start = Offset(rightEyeCenter.x - eyeRadius * 0.6f, rightEyeCenter.y - eyeRadius * 1.55f),
            end = Offset(rightEyeCenter.x + eyeRadius, rightEyeCenter.y - eyeRadius * 1.1f),
            strokeWidth = browStroke.width,
            cap = StrokeCap.Round
        )
    }

    // Mouth
    val mouthY = h * 0.54f
    val mouthStroke = Stroke(width = w * 0.02f, cap = StrokeCap.Round)
    when (mood) {
        SproutMood.CELEBRATING, SproutMood.HAPPY, SproutMood.ENCOURAGING -> {
            val smilePath = Path().apply {
                moveTo(cx - w * 0.055f, mouthY - h * 0.005f)
                quadraticTo(cx, mouthY + h * 0.06f, cx + w * 0.055f, mouthY - h * 0.005f)
            }
            if (mood == SproutMood.CELEBRATING) {
                drawPath(smilePath, color = ForestGreen)
            } else {
                drawPath(smilePath, color = ForestGreen, style = mouthStroke)
            }
        }
        SproutMood.CURIOUS -> {
            drawCircle(
                color = ForestGreen,
                radius = w * 0.022f,
                center = Offset(cx, mouthY + h * 0.018f),
                style = mouthStroke
            )
        }
        SproutMood.THINKING -> {
            drawLine(
                color = ForestGreen,
                start = Offset(cx - w * 0.032f, mouthY + h * 0.018f),
                end = Offset(cx + w * 0.035f, mouthY + h * 0.012f),
                strokeWidth = mouthStroke.width,
                cap = StrokeCap.Round
            )
        }
        SproutMood.CONCERNED -> {
            val worryPath = Path().apply {
                moveTo(cx - w * 0.045f, mouthY + h * 0.035f)
                quadraticTo(cx, mouthY - h * 0.005f, cx + w * 0.045f, mouthY + h * 0.035f)
            }
            drawPath(worryPath, color = ForestGreen, style = mouthStroke)
        }
        SproutMood.SLEEPING -> {
            drawCircle(
                color = ForestGreen.copy(alpha = 0.7f),
                radius = w * 0.015f,
                center = Offset(cx, mouthY + h * 0.018f)
            )
        }
        SproutMood.IDLE -> {
            val calmSmile = Path().apply {
                moveTo(cx - w * 0.042f, mouthY + h * 0.004f)
                quadraticTo(cx, mouthY + h * 0.038f, cx + w * 0.042f, mouthY + h * 0.004f)
            }
            drawPath(calmSmile, color = ForestGreen, style = mouthStroke)
        }
    }
}

private fun DrawScope.drawGlossyEye(center: Offset, radius: Float, pupilOffset: Offset) {
    // Soft warm cream sclera ring
    drawCircle(color = Color(0xFFFFFDF7), radius = radius * 1.15f, center = center)
    // Deep warm chestnut/charcoal iris
    val pupilCenter = center + pupilOffset
    drawCircle(color = Charcoal, radius = radius * 0.88f, center = pupilCenter)
    // Primary specular highlight
    drawCircle(
        color = Color.White,
        radius = radius * 0.30f,
        center = Offset(pupilCenter.x - radius * 0.25f, pupilCenter.y - radius * 0.25f)
    )
    // Secondary micro highlight
    drawCircle(
        color = Color.White.copy(alpha = 0.8f),
        radius = radius * 0.14f,
        center = Offset(pupilCenter.x + radius * 0.22f, pupilCenter.y + radius * 0.22f)
    )
}

private fun DrawScope.drawCelebrationLeaves(w: Float, h: Float, progress: Float) {
    val seeds = listOf(
        Triple(0.16f, 0.22f, Sunlight),
        Triple(0.84f, 0.18f, SageGreen),
        Triple(0.24f, 0.10f, Coral),
        Triple(0.76f, 0.26f, Sunlight),
        Triple(0.12f, 0.42f, Mint),
        Triple(0.88f, 0.44f, SageGreen)
    )
    seeds.forEachIndexed { idx, (xFrac, startYFrac, color) ->
        val t = (progress + idx * 0.17f) % 1f
        val x = w * xFrac + sin(t * 2f * PI).toFloat() * w * 0.05f
        val y = h * (startYFrac + t * 0.55f)
        val alpha = (1f - t).coerceIn(0f, 1f)
        rotate(degrees = t * 240f + idx * 45f, pivot = Offset(x, y)) {
            drawOval(
                color = color.copy(alpha = alpha * 0.9f),
                topLeft = Offset(x - w * 0.032f, y - h * 0.016f),
                size = Size(w * 0.064f, h * 0.032f)
            )
        }
    }
}

private fun DrawScope.drawSleepMotes(w: Float, h: Float, progress: Float) {
    for (i in 0..2) {
        val t = (progress + i * 0.33f) % 1f
        val x = w * (0.72f + i * 0.06f)
        val y = h * (0.36f - t * 0.26f)
        val alpha = (1f - t) * 0.7f
        val r = w * (0.018f + t * 0.018f)
        drawRoundRect(
            color = Earth.copy(alpha = alpha),
            topLeft = Offset(x - r, y - r),
            size = Size(r * 2f, r * 2f),
            cornerRadius = CornerRadius(r, r)
        )
    }
}

private fun DrawScope.drawThoughtBubbles(w: Float, h: Float, progress: Float) {
    val pulse = sin(progress * 2f * PI).toFloat() * 0.15f
    val centers = listOf(
        Triple(Offset(w * 0.74f, h * 0.29f), w * 0.022f, 0.65f),
        Triple(Offset(w * 0.81f, h * 0.22f), w * 0.032f, 0.78f),
        Triple(Offset(w * 0.87f, h * 0.13f), w * 0.048f, 0.9f)
    )
    centers.forEach { (pos, r, alpha) ->
        drawCircle(
            color = Sunlight.copy(alpha = alpha * (0.85f + pulse)),
            radius = r * (1f + pulse),
            center = pos
        )
    }
}
