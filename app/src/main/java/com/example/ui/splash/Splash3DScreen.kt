package com.example.ui.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.LocalAppStrings
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.SoftLavender
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class LightParticle(
    val xRatio: Float,
    val yRatio: Float,
    val radius: Float,
    val speed: Float,
    val phase: Float,
    val isGold: Boolean,
)

@Composable
fun Splash3DScreen(
    onStartSplashMusic: () -> Unit = {},
    onStopSplashMusic: () -> Unit = {},
    onFinished: () -> Unit,
) {
    val strings = LocalAppStrings.current

    val assemblyProgress = remember { Animatable(0f) }
    val glowAlpha = remember { Animatable(0f) }
    var showTitle by remember { mutableStateOf(false) }
    var showSubtitle by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    val finishOnce: () -> Unit = {
        if (!finished) {
            finished = true
            onStopSplashMusic()
            onFinished()
        }
    }

    val particles = remember {
        List(28) { idx ->
            LightParticle(
                xRatio = ((idx * 37) % 100) / 100f,
                yRatio = ((idx * 53 + 17) % 100) / 100f,
                radius = 1.6f + (idx % 4) * 1.1f,
                speed = 0.4f + (idx % 5) * 0.15f,
                phase = idx * 0.6f,
                isGold = idx % 3 == 0,
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_ambient")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "particle_drift",
    )

    val shimmer by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "halo_shimmer",
    )

    LaunchedEffect(Unit) {
        onStartSplashMusic()
        launch {
            assemblyProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            )
        }
        launch {
            delay(350)
            glowAlpha.animateTo(1f, tween(800))
        }
        delay(550)
        showTitle = true
        delay(350)
        showSubtitle = true
        delay(1250)
        finishOnce()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(MidnightNavy, DeepIndigo, Color(0xFF17183B), MidnightNavy)
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = finishOnce,
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("splash_screen"),
    ) {
        // Floating light particles + ambient halo
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SoftLavender.copy(alpha = 0.16f * shimmer * glowAlpha.value),
                        ChampagneGold.copy(alpha = 0.08f * glowAlpha.value),
                        Color.Transparent,
                    ),
                    center = Offset(w / 2f, h * 0.41f),
                    radius = size.minDimension * 0.55f,
                )
            )
            particles.forEach { p ->
                val dx = cos(drift * p.speed + p.phase) * 18f
                val dy = sin(drift * p.speed + p.phase) * 26f
                val px = p.xRatio * w + dx
                val py = p.yRatio * h + dy
                val alpha = (0.28f + 0.45f * (0.5f + 0.5f * sin(drift + p.phase))) * (0.4f + 0.6f * glowAlpha.value)
                drawCircle(
                    color = (if (p.isGold) ChampagneGold else SoftLavender).copy(alpha = alpha),
                    radius = p.radius.dp.toPx(),
                    center = Offset(px, py),
                )
            }
        }

        // Skip affordance for accessibility & fast launch
        TextButton(
            onClick = finishOnce,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("splash_skip_button"),
        ) {
            Text(
                text = strings.skipSplash,
                color = SoftLavender.copy(alpha = 0.85f),
                style = MaterialTheme.typography.labelLarge,
            )
        }

        // Center 3D assembling geometric YAWMI emblem + Kinetic Typography
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val t = assemblyProgress.value
            val inv = 1f - t

            Box(
                modifier = Modifier
                    .size(168.dp)
                    .graphicsLayer {
                        cameraDistance = 14f * density
                        rotationY = inv * 58f
                        rotationX = inv * -28f
                        scaleX = 0.68f + 0.32f * t
                        scaleY = 0.68f + 0.32f * t
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.34f

                    // Outer rotating 3D hexagonal prism facets assembling inward
                    for (i in 0 until 6) {
                        val angle = (i * 60f - 90f) * (PI / 180f).toFloat()
                        val nextAngle = ((i + 1) * 60f - 90f) * (PI / 180f).toFloat()
                        val spread = inv * 44.dp.toPx()
                        val ox = cos(angle + 0.52f) * spread
                        val oy = sin(angle + 0.52f) * spread

                        val p1 = Offset(cx + ox + cos(angle) * r, cy + oy + sin(angle) * r)
                        val p2 = Offset(cx + ox + cos(nextAngle) * r, cy + oy + sin(nextAngle) * r)
                        val pCenter = Offset(cx + ox * 0.6f, cy + oy * 0.6f)

                        val facetPath = Path().apply {
                            moveTo(pCenter.x, pCenter.y)
                            lineTo(p1.x, p1.y)
                            lineTo(p2.x, p2.y)
                            close()
                        }
                        val facetColor = when (i % 3) {
                            0 -> ChampagneGold.copy(alpha = 0.28f + 0.35f * t)
                            1 -> SoftLavender.copy(alpha = 0.24f + 0.28f * t)
                            else -> Color(0xFF283464).copy(alpha = 0.68f)
                        }
                        drawPath(facetPath, color = facetColor)
                        drawPath(
                            facetPath,
                            color = ChampagneGold.copy(alpha = 0.65f * t),
                            style = Stroke(width = 1.4.dp.toPx()),
                        )
                    }

                    // Inner golden crescent-and-diamond core
                    val coreR = r * 0.54f
                    val diamond = Path().apply {
                        moveTo(cx, cy - coreR)
                        lineTo(cx + coreR * 0.82f, cy)
                        lineTo(cx, cy + coreR)
                        lineTo(cx - coreR * 0.82f, cy)
                        close()
                    }
                    drawPath(
                        path = diamond,
                        brush = Brush.linearGradient(
                            colors = listOf(ChampagneGold, SoftLavender),
                            start = Offset(cx - coreR, cy - coreR),
                            end = Offset(cx + coreR, cy + coreR),
                        ),
                    )
                    drawCircle(
                        color = MidnightNavy,
                        radius = coreR * 0.34f,
                        center = Offset(cx + coreR * 0.16f, cy - coreR * 0.08f),
                    )
                    // Ambient highlight ring
                    drawCircle(
                        color = ChampagneGold.copy(alpha = 0.35f * shimmer * glowAlpha.value),
                        radius = r * 1.18f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            AnimatedVisibility(
                visible = showTitle,
                enter = fadeIn(tween(550)) + slideInVertically(tween(550)) { it / 3 },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "YAWMI | يومي",
                        color = PearlWhite,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedVisibility(
                visible = showSubtitle,
                enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 2 },
            ) {
                Text(
                    text = strings.splashSubtitle,
                    color = ChampagneGold.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Bottom signature credit
        AnimatedVisibility(
            visible = showSubtitle,
            enter = fadeIn(tween(600)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = strings.splashCredit,
                color = SoftLavender.copy(alpha = 0.72f),
                style = MaterialTheme.typography.bodyMedium,
                letterSpacing = 0.8.sp,
                modifier = Modifier.testTag("splash_credit_text"),
            )
        }
    }
}
