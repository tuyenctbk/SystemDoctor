package com.example.ui.components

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MemoryInfo
import com.example.model.NetworkInfo
import com.example.model.QuickScanResult
import com.example.model.ScanPhase
import com.example.model.StorageInfo
import com.example.ui.theme.CardBorderNavy
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DeepBackground
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnAccentContent
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun RealtimeGaugesSection(
    storageInfo: StorageInfo,
    memoryInfo: MemoryInfo,
    networkInfo: NetworkInfo,
    onInfoClick: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "gaugeLivePulse")
    val dotScale by pulseTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gaugeDotScale"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, CardBorderNavy)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.gauges_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size((6 * dotScale).dp)
                            .background(HealthyGreen, CircleShape)
                    )
                }

                IconButton(
                    onClick = onInfoClick,
                    modifier = Modifier
                        .size(40.dp)
                        .tvFocusable(shape = CircleShape)
                        .testTag("gauges_help_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = stringResource(R.string.gauge_help_title),
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val storageScore = storageInfo.healthScore.toFloat()
                val memoryLoadPct = (memoryInfo.usedPercentage * 100f).coerceIn(0f, 100f)
                val networkScore = networkInfo.qualityScore

                GaugeCard(
                    title = stringResource(R.string.storage_health),
                    score = storageScore,
                    unit = "%",
                    color = when {
                        storageScore >= 70f -> CyanPrimary
                        storageScore >= 40f -> WarningAmber
                        else -> CriticalRed
                    },
                    modifier = Modifier.weight(1f)
                )

                GaugeCard(
                    title = stringResource(R.string.memory_load),
                    score = memoryLoadPct,
                    unit = "%",
                    color = when {
                        memoryLoadPct < 65f -> HealthyGreen
                        memoryLoadPct < 85f -> WarningAmber
                        else -> CriticalRed
                    },
                    modifier = Modifier.weight(1f)
                )

                GaugeCard(
                    title = stringResource(R.string.network_quality),
                    score = networkScore,
                    unit = "%",
                    color = when {
                        networkScore >= 70f -> CyanPrimary
                        networkScore >= 40f -> WarningAmber
                        else -> CriticalRed
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepBackground, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(R.string.stream_recommendation_prefix)}: ${stringResource(networkInfo.streamingSuggestionRes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (networkInfo.isConnected) HealthyGreen else CriticalRed,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (networkInfo.pingMs > 0) {
                        "${networkInfo.pingMs}ms / ${networkInfo.jitterMs}ms"
                    } else {
                        "— / —"
                    },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun GaugeCard(
    title: String,
    score: Float,
    unit: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val animatedScore by animateFloatAsState(
        targetValue = score.coerceIn(0f, 100f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "GaugeScore"
    )

    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 7.dp.toPx()
                val radius = (size.minDimension - strokeWidth) / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                drawArc(
                    color = CardBorderNavy,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                val sweep = (animatedScore / 100f) * 270f
                if (sweep > 0.5f) {
                    rotate(degrees = 135f, pivot = center) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colorStops = arrayOf(
                                    0f to color.copy(alpha = 0.45f),
                                    0.75f to color,
                                    1f to color
                                ),
                                center = center
                            ),
                            startAngle = 0f,
                            sweepAngle = sweep.coerceIn(0f, 270f),
                            useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = Size(radius * 2f, radius * 2f),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            Text(
                text = "${animatedScore.toInt()}$unit",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BentoQuickScanHero(
    scanResult: QuickScanResult,
    onStartScan: () -> Unit,
    onResetScan: () -> Unit,
    showPostOpSupport: Boolean = false,
    onOpenDonate: () -> Unit = {}
) {
    val isScanning = scanResult.phase != ScanPhase.IDLE && scanResult.phase != ScanPhase.COMPLETED
    val infiniteTransition = rememberInfiniteTransition(label = "HeroGlow")
    val borderGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "HeroGlowAlpha"
    )
    val scanLineProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ScanLineProgress"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = scanResult.progress,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "quickScanBarProgress"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                brush = Brush.verticalGradient(colors = listOf(SurfaceNavy, DeepBackground)),
                shape = RoundedCornerShape(24.dp)
            )
            .drawBehind {
                val gridSpacing = 36.dp.toPx()
                val gridColor = CardBorderNavy.copy(alpha = 0.28f)
                var y = 0f
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += gridSpacing
                }
                var x = 0f
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += gridSpacing
                }

                if (isScanning) {
                    val lineY = size.height * scanLineProgress
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                CyanPrimary.copy(alpha = 0.22f),
                                CyanPrimary,
                                CyanPrimary.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            startY = lineY - 12.dp.toPx(),
                            endY = lineY + 12.dp.toPx()
                        ),
                        topLeft = Offset(0f, lineY - 12.dp.toPx()),
                        size = Size(size.width, 24.dp.toPx())
                    )
                }
            }
            .border(
                width = 1.dp,
                color = if (isScanning) CyanPrimary.copy(alpha = borderGlowAlpha)
                else if (scanResult.phase == ScanPhase.COMPLETED) HealthyGreen.copy(alpha = 0.6f)
                else CardBorderNavy,
                shape = RoundedCornerShape(24.dp)
            )
            .padding(20.dp)
    ) {
        AnimatedContent(
            targetState = scanResult.phase,
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
            label = "QuickScanPhaseTransition"
        ) { phase ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val heroAccent = if (phase == ScanPhase.COMPLETED) HealthyGreen else CyanPrimary
                Icon(
                    imageVector = if (phase == ScanPhase.COMPLETED) Icons.Default.CheckCircle else Icons.Default.OfflineBolt,
                    contentDescription = null,
                    tint = heroAccent,
                    modifier = Modifier
                        .size(44.dp)
                        .drawBehind {
                            drawCircle(
                                color = heroAccent.copy(alpha = 0.18f),
                                radius = size.minDimension * 0.85f
                            )
                        }
                )

                Spacer(modifier = Modifier.height(12.dp))

                when (phase) {
                    ScanPhase.IDLE -> {
                        Text(
                            text = stringResource(R.string.ready_for_quick_scan),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.quick_scan_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onStartScan,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanPrimary,
                                contentColor = OnAccentContent
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth(0.8f)
                                .heightIn(min = 48.dp)
                                .tvFocusable(shape = RoundedCornerShape(14.dp))
                                .testTag("hero_quick_scan_button")
                        ) {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.start_quick_scan),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    ScanPhase.COMPLETED -> {
                        Text(
                            text = stringResource(R.string.scan_report_healthy),
                            style = MaterialTheme.typography.titleLarge,
                            color = HealthyGreen,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when {
                                scanResult.networkLatencyMs > 0 -> stringResource(
                                    R.string.quick_scan_complete_summary,
                                    com.example.model.formatByteSize(scanResult.reclaimableBytes),
                                    scanResult.networkLatencyMs
                                )
                                scanResult.reclaimableBytes > 0L -> stringResource(
                                    R.string.toast_reclaimed_format,
                                    com.example.model.formatByteSize(scanResult.reclaimableBytes)
                                )
                                else -> stringResource(R.string.scan_report_healthy_desc)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (scanResult.networkLatencyMs > 0) {
                                stringResource(R.string.scan_report_network_desc)
                            } else {
                                stringResource(R.string.net_tier_offline)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (scanResult.networkLatencyMs > 0) TextSecondary else WarningAmber,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(0.88f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onResetScan,
                                border = BorderStroke(1.dp, CardBorderNavy),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .tvFocusable(shape = RoundedCornerShape(14.dp))
                                    .testTag("reset_scan_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.reset_report),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary
                                )
                            }
                            Button(
                                onClick = onStartScan,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyanPrimary,
                                    contentColor = OnAccentContent
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .tvFocusable(shape = RoundedCornerShape(14.dp))
                                    .testTag("rerun_scan_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.re_run_scan),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                        if (showPostOpSupport) {
                            Spacer(modifier = Modifier.height(12.dp))
                            PostOperationSupportCard(
                                onOpenDonate = onOpenDonate,
                                modifier = Modifier.fillMaxWidth(0.92f)
                            )
                        }
                    }

                    else -> {
                        val phaseText = when (phase) {
                            ScanPhase.STORAGE_CHECK -> stringResource(R.string.scan_phase_storage)
                            ScanPhase.MEM_ANALYZE -> stringResource(R.string.scan_phase_memory)
                            ScanPhase.NETWORK_PING -> stringResource(R.string.scan_phase_network)
                            ScanPhase.GHOST_HUNT -> stringResource(R.string.scan_phase_ghost)
                            else -> stringResource(R.string.scan_phase_init)
                        }
                        Text(
                            text = phaseText,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .height(6.dp)
                                .clip(CircleShape),
                            color = CyanPrimary,
                            trackColor = CardBorderNavy
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${(animatedProgress * 100).toInt()}%",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyanPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
