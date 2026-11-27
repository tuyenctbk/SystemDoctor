package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit
) {
    var revealed by remember { mutableStateOf(false) }
    var stageIndex by remember { mutableIntStateOf(0) }
    var targetProgress by remember { mutableFloatStateOf(0.10f) }
    var finished by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    fun finishOnce() {
        if (!finished) {
            finished = true
            onSplashFinished()
        }
    }

    val emblemScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.78f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "splashEmblemScale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "splashContentAlpha"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "splashProgress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "splashSonar")
    val sonarWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sonarWave"
    )
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )
    val ecgSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ecgSweep"
    )

    LaunchedEffect(Unit) {
        try { focusRequester.requestFocus() } catch (_: Exception) { }
        revealed = true
        delay(380)
        stageIndex = 1
        targetProgress = 0.62f
        delay(520)
        stageIndex = 2
        targetProgress = 1.0f
        delay(480)
        finishOnce()
    }

    val splashBg = colorResource(id = R.color.splash_bg)
    val splashCyan = Color(0xFF00E5FF)
    val splashEmerald = Color(0xFF00E676)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(splashBg)
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.Enter || event.key == Key.DirectionCenter)
                ) {
                    finishOnce()
                    true
                } else {
                    false
                }
            }
            .clickable { finishOnce() }
            .testTag("splash_screen_root"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.42f)
            val maxGlowRadius = size.minDimension * 0.65f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        splashCyan.copy(alpha = 0.18f),
                        splashEmerald.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxGlowRadius
                ),
                center = center,
                radius = maxGlowRadius
            )

            // Horizontal ECG telemetry heartbeat baseline across splash
            val midY = center.y
            val leftEdge = center.x - 170.dp.toPx()
            val rightEdge = center.x + 170.dp.toPx()
            val pulseCenter = center.x
            val ecgPath = Path().apply {
                moveTo(leftEdge, midY)
                lineTo(pulseCenter - 110.dp.toPx(), midY)
                lineTo(pulseCenter - 95.dp.toPx(), midY - 18.dp.toPx())
                lineTo(pulseCenter - 82.dp.toPx(), midY + 22.dp.toPx())
                lineTo(pulseCenter - 70.dp.toPx(), midY)
                lineTo(pulseCenter + 70.dp.toPx(), midY)
                lineTo(pulseCenter + 82.dp.toPx(), midY - 22.dp.toPx())
                lineTo(pulseCenter + 95.dp.toPx(), midY + 18.dp.toPx())
                lineTo(pulseCenter + 110.dp.toPx(), midY)
                lineTo(rightEdge, midY)
            }
            drawPath(
                path = ecgPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        splashCyan.copy(alpha = 0.35f),
                        splashEmerald.copy(alpha = 0.55f),
                        splashCyan.copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    startX = leftEdge,
                    endX = rightEdge
                ),
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(28f, 10f), ecgSweep * -76f)
                )
            )

            val r1 = 62.dp.toPx() + (sonarWave * 115.dp.toPx())
            drawCircle(
                color = splashCyan.copy(alpha = (1f - sonarWave) * 0.42f),
                radius = r1,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            val wave2 = (sonarWave + 0.5f) % 1f
            val r2 = 62.dp.toPx() + (wave2 * 115.dp.toPx())
            drawCircle(
                color = splashEmerald.copy(alpha = (1f - wave2) * 0.30f),
                radius = r2,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .scale(emblemScale),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 3.dp.toPx()
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                splashCyan,
                                splashEmerald,
                                Color.Transparent
                            )
                        ),
                        startAngle = orbitAngle,
                        sweepAngle = 220f,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .border(1.5.dp, splashCyan.copy(alpha = 0.5f), RoundedCornerShape(28.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_system_doctor_emblem),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.app_name).uppercase(),
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.sp,
                color = Color(0xFFF1F5F9),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.splash_tagline),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.6.sp,
                color = splashCyan,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(34.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(5.dp)
                    .clip(CircleShape),
                color = splashCyan,
                trackColor = Color(0xFF1A2842)
            )

            Spacer(modifier = Modifier.height(14.dp))

            val stageRes = when (stageIndex) {
                0 -> R.string.splash_step_engine
                1 -> R.string.splash_step_storage
                else -> R.string.splash_step_ready
            }

            AnimatedContent(
                targetState = stageRes,
                transitionSpec = {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                },
                label = "splashStageText"
            ) { resId ->
                Text(
                    text = stringResource(resId),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (resId == R.string.splash_step_ready) splashEmerald else Color(0xFF94A3B8),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
