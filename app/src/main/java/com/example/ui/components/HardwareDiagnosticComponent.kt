package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BatteryHealthReport
import com.example.model.HardwareDiagnosticReport
import com.example.model.HealthStatus
import com.example.model.formatByteSize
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
fun HardwareDiagnosticComponent(
    report: HardwareDiagnosticReport,
    onRunDiagnostic: () -> Unit,
    modifier: Modifier = Modifier,
    batteryHealth: BatteryHealthReport? = null
) {
    val overallColor = when (report.overallStatus) {
        HealthStatus.HEALTHY -> HealthyGreen
        HealthStatus.WARNING -> WarningAmber
        HealthStatus.CRITICAL -> CriticalRed
    }
    val overallLabel = when (report.overallStatus) {
        HealthStatus.HEALTHY -> stringResource(R.string.hw_diag_status_healthy)
        HealthStatus.WARNING -> stringResource(R.string.hw_diag_status_warning)
        HealthStatus.CRITICAL -> stringResource(R.string.hw_diag_status_critical)
    }

    val animatedScanProgress by animateFloatAsState(
        targetValue = report.scanProgress,
        animationSpec = tween(380, easing = FastOutSlowInEasing),
        label = "hwDiagScanProgress"
    )
    val animatedTempProgress by animateFloatAsState(
        targetValue = ((report.cpuTemperatureC - 20.0) / 70.0).toFloat().coerceIn(0.05f, 1f),
        animationSpec = tween(650),
        label = "hwTempBar"
    )
    val animatedRamProgress by animateFloatAsState(
        targetValue = report.ramUsedPercentage,
        animationSpec = tween(650),
        label = "hwRamBar"
    )
    val animatedRefreshProgress by animateFloatAsState(
        targetValue = (report.refreshRateHz / maxOf(report.maxSupportedRefreshRateHz, 60f)).coerceIn(0.15f, 1f),
        animationSpec = tween(650),
        label = "hwRefreshBar"
    )

    val pulseTransition = rememberInfiniteTransition(label = "hwPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hwPulseAlpha"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hardware_diagnostic_card"),
        colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(listOf(overallColor.copy(alpha = 0.55f), CardBorderNavy))
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header Row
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
                            imageVector = Icons.Default.MonitorHeart,
                            contentDescription = null,
                            tint = CyanPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.hw_diag_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(overallColor.copy(alpha = pulseAlpha), CircleShape)
                            )
                        }
                        Text(
                            text = stringResource(R.string.hw_diag_subtitle),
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
                        .testTag("hardware_diagnostic_run_button")
                ) {
                    if (report.isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = CyanPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.hw_diag_running),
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
                            text = stringResource(R.string.hw_diag_run_action),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Overall Health Status Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(overallColor.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .border(1.dp, overallColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = overallLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = overallColor
                )
                val hwSummaryMeta = if (batteryHealth != null) {
                    val batSummary = if (batteryHealth.isBatteryPresent) {
                        stringResource(
                            R.string.hw_diag_bat_short_format,
                            batteryHealth.chargePercent,
                            String.format(Locale.US, "%.1f°C", batteryHealth.temperatureC)
                        )
                    } else {
                        stringResource(R.string.hw_diag_ac_short)
                    }
                    "${report.cpuCoreCount}C · ${report.cpuArchitecture} · $batSummary"
                } else {
                    "${report.cpuCoreCount}C · ${report.cpuArchitecture}"
                }
                Text(
                    text = hwSummaryMeta,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }

            // Live Scan Progress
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
                    val stepRes = when (report.activeCheckIndex) {
                        0 -> R.string.hw_diag_step_cpu
                        1 -> R.string.hw_diag_step_ram
                        2 -> R.string.hw_diag_step_display
                        else -> R.string.hw_diag_step_done
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(stepRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(animatedScanProgress * 100).toInt()}%",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { animatedScanProgress },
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

            // 1. CPU Temperature Panel
            val cpuTempColor = when {
                report.cpuTemperatureC >= 75.0 -> CriticalRed
                report.cpuTemperatureC >= 58.0 -> WarningAmber
                else -> HealthyGreen
            }
            val thermalLabel = stringResource(report.thermalState.labelRes)
            val baseSourceLabel = stringResource(report.thermalSource.labelRes)
            val sourceLabel = if (report.thermalZoneTag.isNotBlank()) {
                "$baseSourceLabel (${report.thermalZoneTag})"
            } else {
                baseSourceLabel
            }
            HardwareMetricRow(
                icon = Icons.Default.DeviceThermostat,
                title = stringResource(R.string.hw_diag_cpu_temp_title),
                primaryReadout = String.format(Locale.US, "%.1f°C", report.cpuTemperatureC),
                statusBadge = thermalLabel.uppercase(Locale.getDefault()),
                accentColor = cpuTempColor,
                progress = animatedTempProgress,
                detailLeft = "${stringResource(R.string.hw_diag_thermal_state)}: $thermalLabel",
                detailRight = sourceLabel,
                testTag = "hw_diag_cpu_temp_tile"
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 2. RAM Usage Panel
            val ramColor = when {
                report.isLowMemory || report.ramUsedPercentage >= 0.88f -> CriticalRed
                report.ramUsedPercentage >= 0.72f -> WarningAmber
                else -> CyanPrimary
            }
            HardwareMetricRow(
                icon = Icons.Default.Memory,
                title = stringResource(R.string.hw_diag_ram_title),
                primaryReadout = "${(report.ramUsedPercentage * 100).toInt()}%  (${formatByteSize(report.ramUsedBytes)} / ${formatByteSize(report.ramTotalBytes)})",
                statusBadge = if (report.isLowMemory) {
                    stringResource(R.string.hw_diag_low_mem_warn)
                } else {
                    stringResource(R.string.hw_diag_low_mem_ok)
                },
                accentColor = ramColor,
                progress = animatedRamProgress,
                detailLeft = "${stringResource(R.string.hw_diag_ram_available)}: ${formatByteSize(report.ramAvailableBytes)}",
                detailRight = "${stringResource(R.string.hw_diag_ram_threshold)}: ${formatByteSize(report.ramThresholdBytes)}",
                testTag = "hw_diag_ram_tile"
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Screen Refresh Rate Panel
            val refreshColor = if (report.refreshRateHz >= 59f) HealthyGreen else WarningAmber
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepBackground, RoundedCornerShape(16.dp))
                    .border(1.dp, CardBorderNavy, RoundedCornerShape(16.dp))
                    .padding(14.dp)
                    .testTag("hw_diag_refresh_tile")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(refreshColor.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DisplaySettings,
                                contentDescription = null,
                                tint = refreshColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.hw_diag_refresh_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "${report.resolutionWidth}×${report.resolutionHeight} · ${report.hdrFormat}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Text(
                        text = String.format(Locale.US, "%.1f Hz", report.refreshRateHz),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = refreshColor
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { animatedRefreshProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = refreshColor,
                    trackColor = CardBorderNavy
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stringResource(R.string.hw_diag_frame_budget)}: ${String.format(Locale.US, "%.2f ms", report.frameBudgetMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        report.supportedRefreshRates.take(4).forEach { rate ->
                            val isActive = kotlin.math.abs(rate - report.refreshRateHz) < 0.5f
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (isActive) CyanPrimary.copy(alpha = 0.2f) else SurfaceElevated,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${String.format(Locale.US, "%.0f", rate)}Hz",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isActive) CyanPrimary else TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HardwareMetricRow(
    icon: ImageVector,
    title: String,
    primaryReadout: String,
    statusBadge: String,
    accentColor: Color,
    progress: Float,
    detailLeft: String,
    detailRight: String,
    testTag: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DeepBackground, RoundedCornerShape(16.dp))
            .border(1.dp, CardBorderNavy, RoundedCornerShape(16.dp))
            .padding(14.dp)
            .testTag(testTag)
    ) {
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
                        .size(34.dp)
                        .background(accentColor.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = primaryReadout,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .background(accentColor.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = statusBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = accentColor,
            trackColor = CardBorderNavy
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = detailLeft,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = detailRight,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
