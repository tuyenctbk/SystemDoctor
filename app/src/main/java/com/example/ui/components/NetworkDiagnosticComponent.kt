package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.HealthStatus
import com.example.model.NetworkDiagnosticReport
import com.example.ui.theme.CardBorderNavy
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DeepBackground
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MedicalGlowBlue
import com.example.ui.theme.OnAccentContent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NetworkDiagnosticComponent(
    report: NetworkDiagnosticReport,
    onRunDiagnostic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColor = when {
        !report.isConnected -> CriticalRed
        report.overallStatus == HealthStatus.CRITICAL -> CriticalRed
        report.overallStatus == HealthStatus.WARNING -> WarningAmber
        else -> HealthyGreen
    }

    val animatedProgress by animateFloatAsState(
        targetValue = report.scanProgress,
        animationSpec = tween(360, easing = FastOutSlowInEasing),
        label = "netDiagProgress"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("network_diagnostic_card"),
        colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(listOf(statusColor.copy(alpha = 0.55f), CardBorderNavy))
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header + Action Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(MedicalGlowBlue, RoundedCornerShape(12.dp))
                            .border(1.dp, CyanPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (report.isConnected) Icons.Default.NetworkCheck else Icons.Default.WifiOff,
                            contentDescription = null,
                            tint = if (report.isConnected) CyanPrimary else CriticalRed,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.net_diag_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.net_diag_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Button(
                    onClick = onRunDiagnostic,
                    enabled = !report.isRunning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanPrimary,
                        contentColor = OnAccentContent,
                        disabledContainerColor = SurfaceElevated,
                        disabledContentColor = TextSecondary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .tvFocusable(shape = RoundedCornerShape(12.dp))
                        .testTag("network_diagnostic_run_button")
                ) {
                    if (report.isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = CyanPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.net_diag_running),
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.net_diag_run_action),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ConnectivityManager Link & Transport Badges
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusTagChip(
                    label = stringResource(report.transport.labelRes).uppercase(Locale.getDefault()),
                    accent = if (report.isConnected) CyanPrimary else CriticalRed,
                    icon = if (report.isConnected) Icons.Default.Wifi else Icons.Default.WifiOff
                )
                StatusTagChip(
                    label = if (report.isValidated) {
                        stringResource(R.string.net_diag_validated)
                    } else {
                        stringResource(R.string.net_diag_unvalidated)
                    },
                    accent = if (report.isValidated && report.isConnected) HealthyGreen else WarningAmber
                )
                if (report.isConnected) {
                    StatusTagChip(
                        label = if (report.isMetered) {
                            stringResource(R.string.net_diag_metered)
                        } else {
                            stringResource(R.string.net_diag_unmetered)
                        },
                        accent = if (report.isMetered) WarningAmber else TextSecondary
                    )
                }
            }

            // Live Stage Progress
            AnimatedVisibility(
                visible = report.isRunning,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .background(DeepBackground, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    val stageRes = when (report.activeStageIndex) {
                        0 -> R.string.net_diag_step_cm
                        1 -> R.string.net_diag_step_ping
                        2 -> R.string.net_diag_step_bandwidth
                        else -> R.string.net_diag_step_done
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(stageRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(animatedProgress * 100).toInt()}%",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = CyanPrimary,
                        trackColor = CardBorderNavy
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Simple Dual Gauge Panel: Latency (ms) & Bandwidth (Mbps)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepBackground, RoundedCornerShape(18.dp))
                    .border(1.dp, CardBorderNavy, RoundedCornerShape(18.dp))
                    .padding(vertical = 16.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val latencyColor = when {
                    !report.isConnected || report.pingMs <= 0 -> CriticalRed
                    report.pingMs <= 45 -> HealthyGreen
                    report.pingMs <= 95 -> WarningAmber
                    else -> CriticalRed
                }
                SimpleDiagnosticGauge(
                    title = stringResource(R.string.net_diag_latency_gauge),
                    valueText = if (report.isConnected && report.pingMs > 0) "${report.pingMs}" else "—",
                    unitText = stringResource(R.string.net_diag_ping_unit),
                    subtitle = if (report.isConnected && report.jitterMs > 0) {
                        "${stringResource(R.string.jitter_label)}: ${report.jitterMs} ${stringResource(R.string.net_diag_ping_unit)}"
                    } else if (report.isConnected) {
                        stringResource(R.string.active)
                    } else stringResource(R.string.offline),
                    progress = report.latencyGaugeProgress,
                    accentColor = latencyColor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("net_diag_latency_gauge")
                )

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(92.dp)
                        .background(CardBorderNavy)
                )

                val bwColor = when {
                    !report.isConnected -> CriticalRed
                    report.downloadBandwidthMbps >= 25.0 -> CyanPrimary
                    report.downloadBandwidthMbps >= 10.0 -> HealthyGreen
                    else -> WarningAmber
                }
                val bwUnit = stringResource(R.string.net_diag_bw_unit)
                SimpleDiagnosticGauge(
                    title = stringResource(R.string.net_diag_bandwidth_gauge),
                    valueText = if (report.isConnected && report.downloadBandwidthMbps > 0.0) {
                        String.format(Locale.US, "%.1f", report.downloadBandwidthMbps)
                    } else "—",
                    unitText = bwUnit,
                    subtitle = if (report.isConnected && report.linkDownstreamMbps > 0.0) {
                        "↓ ${String.format(Locale.US, "%.0f", report.linkDownstreamMbps)} $bwUnit"
                    } else if (report.isConnected) {
                        stringResource(R.string.active)
                    } else stringResource(R.string.offline),
                    progress = report.bandwidthGaugeProgress,
                    accentColor = bwColor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("net_diag_bandwidth_gauge")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Secondary Ping / Loss / Link Capacity Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepBackground, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.net_diag_min_max_ping),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = if (report.isConnected && report.minPingMs > 0) {
                            "${report.minPingMs} / ${report.maxPingMs} ms"
                        } else "—",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.packet_loss),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f%%", report.packetLossPct),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (report.packetLossPct <= 1.0 && report.isConnected) HealthyGreen else WarningAmber
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.net_diag_link_capacity),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = CyanPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (report.isConnected && report.linkDownstreamMbps > 0.0) {
                                "↓${String.format(Locale.US, "%.0f", report.linkDownstreamMbps)} / ↑${String.format(Locale.US, "%.0f", report.linkUpstreamMbps)}"
                            } else "—",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyanPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleDiagnosticGauge(
    title: String,
    valueText: String,
    unitText: String,
    subtitle: String,
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val animatedSweepProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "simpleNetGauge"
    )

    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(112.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                val strokeWidth = 9.dp.toPx()
                val radius = (size.minDimension - strokeWidth) / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                drawArc(
                    color = CardBorderNavy,
                    startAngle = 150f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                val sweep = animatedSweepProgress * 240f
                if (sweep > 1f) {
                    rotate(degrees = 150f, pivot = center) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colorStops = arrayOf(
                                    0f to accentColor.copy(alpha = 0.45f),
                                    0.7f to accentColor,
                                    1f to accentColor
                                ),
                                center = center
                            ),
                            startAngle = 0f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = Size(radius * 2f, radius * 2f),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = valueText,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = unitText,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatusTagChip(
    label: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Row(
        modifier = Modifier
            .background(accent.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}
