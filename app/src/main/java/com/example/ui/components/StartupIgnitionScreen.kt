package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.EngineSoundPlayer
import com.example.i18n.AppStrings
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

private const val SPLASH_DURATION_MS = 2700
private const val MAX_DISPLAY_RPM = 4000f

private val CockpitDeep = Color(0xFF071A20)
private val CockpitMid = Color(0xFF0B353F)
private val BrandTealGlow = Color(0xFF0E697B)
private val GaugeTeal = Color(0xFF2ED3E2)
private val GaugeOk = Color(0xFF2DD4BF)
private val GaugeAmber = Color(0xFFF59E0B)

/**
 * Evaluates a realistic RPM curve synced to `res/raw/engine_start.wav`.
 * 0.00 - 0.08s: relay click / wake-up
 * 0.08 - 0.72s: starter cranking (~280-460 RPM pulses)
 * 0.72 - 1.08s: ignition catch & rev flare (~2450 RPM peak)
 * 1.08 - 1.88s: smooth settle down to idle
 * 1.88 - 2.60s: calm steady idle (~830 RPM)
 */
private fun rpmAtTime(seconds: Float): Float {
    return when {
        seconds < 0.08f -> (seconds / 0.08f) * 120f
        seconds < 0.72f -> {
            val u = (seconds - 0.08f) / 0.64f
            val base = 240f + 220f * u
            val pulse = sin(seconds * 2f * PI.toFloat() * 6.2f) * 68f
            (base + pulse).coerceAtLeast(100f)
        }
        seconds < 1.08f -> {
            val u = ((seconds - 0.72f) / 0.36f).coerceIn(0f, 1f)
            val eased = u * u * (3f - 2f * u)
            460f + (2460f - 460f) * eased
        }
        seconds < 1.88f -> {
            val u = (seconds - 1.08f) / 0.80f
            830f + (2460f - 830f) * exp(-3.4f * u) + 50f * sin(u * PI.toFloat() * 1.4f) * exp(-2.8f * u)
        }
        else -> {
            val ripple = sin(seconds * 14f) * 16f
            830f + ripple
        }
    }
}

@Composable
fun StartupIgnitionScreen(
    appName: String,
    soundEnabled: Boolean,
    prefsLoaded: Boolean,
    strings: AppStrings,
    onToggleSound: (Boolean) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val soundPlayer = remember { EngineSoundPlayer(context.applicationContext) }
    var audioStarted by remember { mutableStateOf(false) }

    val timeline = remember { Animatable(0f) } // 0f .. 2.7f seconds
    val logoScale = remember { Animatable(0.76f) }
    val contentAlpha = remember { Animatable(0f) }

    DisposableEffect(Unit) {
        onDispose {
            soundPlayer.stop()
        }
    }

    // Play engine start sound and sweep tachometer together once preferences load
    LaunchedEffect(prefsLoaded) {
        if (prefsLoaded && !audioStarted) {
            audioStarted = true
            if (soundEnabled) {
                soundPlayer.play(R.raw.engine_start)
            }
            timeline.animateTo(
                targetValue = SPLASH_DURATION_MS / 1000f,
                animationSpec = tween(durationMillis = SPLASH_DURATION_MS, easing = LinearEasing)
            )
            delay(80)
            onFinished()
        }
    }

    LaunchedEffect(Unit) {
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(Unit) {
        contentAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
        )
    }

    val currentTime by remember { derivedStateOf { timeline.value } }
    val currentRpm by remember { derivedStateOf { rpmAtTime(currentTime) } }
    val rpmFraction by remember { derivedStateOf { (currentRpm / MAX_DISPLAY_RPM).coerceIn(0f, 1f) } }
    val glowIntensity by remember {
        derivedStateOf {
            when {
                currentTime < 0.72f -> 0.25f + 0.15f * sin(currentTime * 36f).coerceAtLeast(0f)
                currentTime < 1.20f -> 0.45f + 0.55f * ((currentRpm - 500f) / 1960f).coerceIn(0f, 1f)
                else -> 0.48f
            }
        }
    }
    val accentColor by remember {
        derivedStateOf {
            val flareMix = ((currentRpm - 1450f) / 950f).coerceIn(0f, 1f)
            if (currentTime > 1.75f) {
                GaugeOk
            } else {
                lerp(GaugeTeal, GaugeAmber, flareMix)
            }
        }
    }
    // Subtle micro-vibration on starter catch / flare
    val engineShakeScale by remember {
        derivedStateOf {
            if (currentTime in 0.65f..1.18f) {
                1f + 0.028f * sin(currentTime * 48f) * ((currentRpm - 400f) / 2060f).coerceIn(0f, 1f)
            } else {
                1f
            }
        }
    }

    val skipInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        BrandTealGlow.copy(alpha = 0.55f + 0.25f * glowIntensity),
                        CockpitMid,
                        CockpitDeep
                    ),
                    radius = 980f
                )
            )
            .clickable(
                interactionSource = skipInteraction,
                indication = null
            ) {
                soundPlayer.stop()
                onFinished()
            }
            .testTag("startup_ignition_screen")
    ) {
        // Subtle sound mute/unmute button in top corner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(
                onClick = {
                    val next = !soundEnabled
                    onToggleSound(next)
                    if (!next) {
                        soundPlayer.stop()
                    } else {
                        soundPlayer.play(R.raw.engine_start)
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .testTag("startup_sound_toggle")
            ) {
                Icon(
                    imageVector = if (soundEnabled) {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    },
                    contentDescription = if (soundEnabled) "Mute startup sound" else "Unmute startup sound",
                    tint = Color.White.copy(alpha = 0.92f)
                )
            }
        }

        // Center dashboard ignition cluster
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp)
                .alpha(contentAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Force LTR so tachometer arc sweeps left-to-right like a real car gauge
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier.size(236.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Ambient halo behind logo synchronized to engine flare
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .scale(1f + glowIntensity * 0.18f)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.34f * glowIntensity),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // Tachometer sweep gauge
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val startAngle = 135f
                        val sweepTotal = 270f
                        val strokePx = 10.dp.toPx()
                        val inset = strokePx / 2f + 4.dp.toPx()
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                        val topLeft = Offset(inset, inset)

                        // Outer tick marks
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val outerTickR = size.minDimension / 2f - 2.dp.toPx()
                        val innerTickR = outerTickR - 8.dp.toPx()
                        val tickCount = 24
                        for (i in 0..tickCount) {
                            val frac = i.toFloat() / tickCount
                            val angleDeg = startAngle + sweepTotal * frac
                            val angleRad = Math.toRadians(angleDeg.toDouble())
                            val isMajor = i % 4 == 0
                            val p1 = Offset(
                                x = center.x + (cos(angleRad) * outerTickR).toFloat(),
                                y = center.y + (sin(angleRad) * outerTickR).toFloat()
                            )
                            val p2 = Offset(
                                x = center.x + (cos(angleRad) * (if (isMajor) innerTickR - 3.dp.toPx() else innerTickR)).toFloat(),
                                y = center.y + (sin(angleRad) * (if (isMajor) innerTickR - 3.dp.toPx() else innerTickR)).toFloat()
                            )
                            val tickLit = frac <= rpmFraction
                            drawLine(
                                color = if (tickLit) accentColor.copy(alpha = 0.95f) else Color.White.copy(alpha = if (isMajor) 0.28f else 0.14f),
                                start = p1,
                                end = p2,
                                strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Background track arc
                        drawArc(
                            color = Color.White.copy(alpha = 0.14f),
                            startAngle = startAngle,
                            sweepAngle = sweepTotal,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        // Active RPM arc
                        drawArc(
                            color = accentColor,
                            startAngle = startAngle,
                            sweepAngle = sweepTotal * rpmFraction.coerceAtLeast(0.015f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }

                    // Circular app logo medallion
                    Box(
                        modifier = Modifier
                            .size(134.dp)
                            .scale(logoScale.value * engineShakeScale)
                            .clip(CircleShape)
                            .background(BrandTealGlow)
                            .border(
                                width = 3.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.55f),
                                        accentColor.copy(alpha = 0.75f),
                                        Color.White.copy(alpha = 0.18f)
                                    )
                                ),
                                shape = CircleShape
                            )
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_arabeyti_fg_1798490881728),
                            contentDescription = appName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // App Name
            Text(
                text = appName,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = Color.White
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Crisp RPM digital cluster pill
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.White.copy(alpha = 0.10f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = String.format(Locale.US, "%,d RPM", currentRpm.toInt().coerceAtLeast(0)),
                            color = Color.White.copy(alpha = 0.92f),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = strings.greeting,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.68f)
            )
        }
    }
}
