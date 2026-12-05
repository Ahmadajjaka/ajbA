package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.CompanionMoodState
import com.example.ui.theme.LocalYawmiColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight, battery-friendly animated 3D geometric Companion Orb that responds
 * to YAWMI Companion states (Greeting, Reminder, Celebration, Resting, Urgent Alert).
 */
@Composable
fun CompanionOrb3D(
    mood: CompanionMoodState,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    onClick: (() -> Unit)? = null,
) {
    val yawmiColors = LocalYawmiColors.current
    val targetPrimary = when (mood) {
        CompanionMoodState.GREETING -> yawmiColors.goldAccent
        CompanionMoodState.REMINDER -> yawmiColors.lavenderAccent
        CompanionMoodState.CELEBRATION -> yawmiColors.success
        CompanionMoodState.RESTING -> yawmiColors.info.copy(alpha = 0.78f)
        CompanionMoodState.URGENT_ALERT -> yawmiColors.danger
    }
    val targetSecondary = when (mood) {
        CompanionMoodState.GREETING -> yawmiColors.lavenderAccent
        CompanionMoodState.REMINDER -> yawmiColors.goldAccent
        CompanionMoodState.CELEBRATION -> yawmiColors.goldAccent
        CompanionMoodState.RESTING -> yawmiColors.lavenderAccent.copy(alpha = 0.65f)
        CompanionMoodState.URGENT_ALERT -> yawmiColors.warning
    }

    val coreColor by animateColorAsState(targetValue = targetPrimary, animationSpec = tween(500), label = "orb_p")
    val ringColor by animateColorAsState(targetValue = targetSecondary, animationSpec = tween(500), label = "orb_s")
    val targetScale = when (mood) {
        CompanionMoodState.CELEBRATION -> 1.10f
        CompanionMoodState.URGENT_ALERT -> 1.07f
        CompanionMoodState.RESTING -> 0.94f
        else -> 1.0f
    }
    val scaleFactor by animateFloatAsState(targetValue = targetScale, animationSpec = tween(420), label = "orb_scale")

    val infinite = rememberInfiniteTransition(label = "companion_orb_3d")
    val orbitDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    CompanionMoodState.URGENT_ALERT -> 2800
                    CompanionMoodState.CELEBRATION -> 3600
                    CompanionMoodState.RESTING -> 9500
                    else -> 6400
                },
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbit",
    )
    val breathe by infinite.animateFloat(
        initialValue = 0.93f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathe",
    )

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        )
    } else Modifier

    Box(
        modifier = modifier
            .size(size)
            .testTag("companion_orb_3d")
            .semantics { contentDescription = mood.enLabel }
            .then(clickMod),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val c = Offset(w / 2f, h / 2f)
            val baseR = (minOf(w, h) * 0.34f) * scaleFactor * breathe

            // 1. Ambient outer aura glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor.copy(alpha = 0.38f),
                        ringColor.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = c,
                    radius = minOf(w, h) * 0.50f,
                ),
                center = c,
                radius = minOf(w, h) * 0.50f,
            )

            // 2. Tilted 3D gyroscopic orbital rings
            val rad1 = orbitDeg * (PI / 180.0)
            val rad2 = -(orbitDeg * 0.72) * (PI / 180.0)
            val ringRadius = minOf(w, h) * 0.43f * scaleFactor

            // Ring 1 points projected with 3D perspective ellipse
            drawOval(
                color = ringColor.copy(alpha = 0.52f),
                topLeft = Offset(c.x - ringRadius, c.y - ringRadius * 0.42f),
                size = androidx.compose.ui.geometry.Size(ringRadius * 2f, ringRadius * 0.84f),
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
            )
            // Orbiting light pearl on Ring 1
            val pearl1 = Offset(
                x = c.x + (ringRadius * cos(rad1)).toFloat(),
                y = c.y + (ringRadius * 0.42f * sin(rad1)).toFloat(),
            )
            drawCircle(
                color = coreColor,
                radius = 2.6.dp.toPx(),
                center = pearl1,
            )

            // Ring 2 vertical tilted orbital
            drawOval(
                color = coreColor.copy(alpha = 0.40f),
                topLeft = Offset(c.x - ringRadius * 0.48f, c.y - ringRadius),
                size = androidx.compose.ui.geometry.Size(ringRadius * 0.96f, ringRadius * 2f),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
            )
            val pearl2 = Offset(
                x = c.x + (ringRadius * 0.48f * cos(rad2)).toFloat(),
                y = c.y + (ringRadius * sin(rad2)).toFloat(),
            )
            drawCircle(
                color = ringColor,
                radius = 2.2.dp.toPx(),
                center = pearl2,
            )

            // 3. 3D Shaded Core Sphere (top-left specular highlight + deep edge shadow)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        coreColor,
                        ringColor.copy(alpha = 0.92f),
                        yawmiColors.bgTop.copy(alpha = 0.85f),
                    ),
                    center = Offset(c.x - baseR * 0.34f, c.y - baseR * 0.34f),
                    radius = baseR * 1.45f,
                ),
                center = c,
                radius = baseR,
            )

            // Specular glossy dot
            drawCircle(
                color = Color.White.copy(alpha = 0.65f),
                radius = baseR * 0.22f,
                center = Offset(c.x - baseR * 0.32f, c.y - baseR * 0.34f),
            )

            // 4. Celebration sparkles when completed
            if (mood == CompanionMoodState.CELEBRATION) {
                for (i in 0 until 4) {
                    val a = rad1 + i * (PI / 2.0)
                    val sr = baseR * 1.42f
                    drawCircle(
                        color = yawmiColors.goldAccent.copy(alpha = 0.85f),
                        radius = 2.0.dp.toPx(),
                        center = Offset(c.x + (sr * cos(a)).toFloat(), c.y + (sr * sin(a)).toFloat()),
                    )
                }
            }
        }
    }
}
