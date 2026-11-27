package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.model.BatteryHealthReport
import com.example.model.HealthStatus
import com.example.ui.theme.CardBorderNavy
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DeepBackground
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MedicalGlowBlue
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatteryHealthComponent(
    report: BatteryHealthReport,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColor = when (report.overallStatus) {
        HealthStatus.HEALTHY -> HealthyGreen
        HealthStatus.WARNING -> WarningAmber
        HealthStatus.CRITICAL -> CriticalRed
    }

    val chargeColor = when {
        !report.isBatteryPresent -> CyanPrimary
        report.isCharging -> CyanPrimary
        report.chargePercent <= 15 -> CriticalRed
        report.chargePercent <= 30 -> WarningAmber
        else -> HealthyGreen
    }

    val tempColor = when {
        report.temperatureC >= 45.0 -> CriticalRed
        report.temperatureC >= 38.5 -> WarningAmber
        else -> HealthyGreen
    }
    val tempLabel = when {
        report.temperatureC >= 45.0 -> stringResource(R.string.bat_health_temp_hot)
        report.temperatureC >= 38.5 -> stringResource(R.string.bat_health_temp_warm)
        else -> stringResource(R.string.bat_health_temp_cool)
    }

    val animatedChargeFraction by animateFloatAsState(
        targetValue = (report.chargePercent / 100f).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "batteryChargeArc"
    )
    val animatedTempProgress by animateFloatAsState(
        targetValue = ((report.temperatureC - 15.0) / 45.0).toFloat().coerceIn(0.06f, 1f),
        animationSpec = tween(550),
        label = "batteryTempBar"
    )
    val animatedCycleWear by animateFloatAsState(
        targetValue = (report.cycleCount.toFloat() / report.estimatedDesignLifeCycles.coerceAtLeast(100))
            .coerceIn(0.03f, 1f),
        animationSpec = tween(550),
        label = "batteryCycleBar"
    )

    val headerIcon = when {
        !report.isBatteryPresent -> Icons.Default.Power
        report.overallStatus == HealthStatus.CRITICAL -> Icons.Default.BatteryAlert
        report.isCharging -> Icons.Default.BatteryChargingFull
        else -> Icons.Default.BatteryFull
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("battery_health_card"),
        colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(listOf(statusColor.copy(alpha = 0.55f), CardBorderNavy))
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
                            .border(1.dp, chargeColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = headerIcon,
                            contentDescription = null,
                            tint = chargeColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.bat_health_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.bat_health_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                OutlinedButton(
                    onClick = onRefresh,
                    border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MedicalGlowBlue,
                        contentColor = CyanPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .tvFocusable(shape = RoundedCornerShape(12.dp))
                        .testTag("battery_health_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.bat_health_refresh),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Overall Health & Source Metadata Strip
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val conditionText = stringResource(report.condition.labelRes)
                val chargingText = stringResource(report.chargingState.labelRes)
                val powerSourceText = stringResource(report.powerSourceType.labelRes)
                BatteryMetaBadge(
                    label = if (report.isBatteryPresent) {
                        "${conditionText.uppercase(Locale.getDefault())} · ${chargingText.uppercase(Locale.getDefault())}"
                    } else {
                        stringResource(R.string.bat_health_ac_no_battery).uppercase(Locale.getDefault())
                    },
                    accent = statusColor
                )
                BatteryMetaBadge(
                    label = "$powerSourceText · ${report.technology}",
                    accent = CyanPrimary
                )
                if (report.voltageMv > 0) {
                    BatteryMetaBadge(
                        label = stringResource(R.string.bat_health_voltage_format, report.voltageMv),
                        accent = TextSecondary
                    )
                }
                if (report.currentMa != 0) {
                    BatteryMetaBadge(
                        label = stringResource(R.string.bat_health_current_format, report.currentMa),
                        accent = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Visual Row: Current Charge Ring + Temperature / Cycle Estimation Breakdown
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepBackground, RoundedCornerShape(18.dp))
                    .border(1.dp, CardBorderNavy, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Current Charge Circular Gauge
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.testTag("battery_charge_gauge")
                ) {
                    Box(
                        modifier = Modifier.size(98.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                            val stroke = 9.dp.toPx()
                            val radius = (size.minDimension - stroke) / 2f
                            val center = Offset(size.width / 2f, size.height / 2f)

                            drawArc(
                                color = CardBorderNavy,
                                startAngle = 140f,
                                sweepAngle = 260f,
                                useCenter = false,
                                topLeft = Offset(center.x - radius, center.y - radius),
                                size = Size(radius * 2f, radius * 2f),
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )

                            val sweep = animatedChargeFraction * 260f
                            if (sweep > 1f) {
                                rotate(degrees = 140f, pivot = center) {
                                    drawArc(
                                        brush = Brush.sweepGradient(
                                            colorStops = arrayOf(
                                                0f to chargeColor.copy(alpha = 0.5f),
                                                0.75f to chargeColor,
                                                1f to chargeColor
                                            ),
                                            center = center
                                        ),
                                        startAngle = 0f,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        topLeft = Offset(center.x - radius, center.y - radius),
                                        size = Size(radius * 2f, radius * 2f),
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (report.isBatteryPresent) {
                                    "${report.chargePercent}%"
                                } else {
                                    stringResource(R.string.bat_health_ac_short)
                                },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(report.chargingState.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = chargeColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.bat_health_charge_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                // Right Column: Temperature + Cycle Estimation
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Temperature Sub-panel
                    Column(modifier = Modifier.testTag("battery_temperature_panel")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.DeviceThermostat,
                                    contentDescription = null,
                                    tint = tempColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.bat_health_temp_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = "${String.format(Locale.US, "%.1f°C", report.temperatureC)} · $tempLabel",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = tempColor
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { animatedTempProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = tempColor,
                            trackColor = CardBorderNavy
                        )
                    }

                    // Cycle Estimation Sub-panel
                    Column(modifier = Modifier.testTag("battery_cycle_panel")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Autorenew,
                                    contentDescription = null,
                                    tint = CyanPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.bat_health_cycle_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .background(CyanPrimary.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (report.isCycleEstimated) R.string.bat_health_cycle_estimated
                                        else R.string.bat_health_cycle_hardware
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (report.isBatteryPresent) {
                                    "${if (report.isCycleEstimated) "~" else ""}${stringResource(R.string.bat_health_cycles_unit, report.cycleCount)} / ${report.estimatedDesignLifeCycles}"
                                } else {
                                    stringResource(R.string.bat_health_ac_no_battery)
                                },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "${stringResource(R.string.bat_health_est_capacity)}: ${report.estimatedCapacityPct}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (report.estimatedCapacityPct >= 85) HealthyGreen else WarningAmber
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { animatedCycleWear },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (report.cycleCount >= 400) WarningAmber else CyanPrimary,
                            trackColor = CardBorderNavy
                        )

                        if (report.isBatteryPresent && report.isCycleEstimated) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${stringResource(R.string.bat_health_next_cycle_progress)}: ${report.cycleProgressToNextPct}% / 100%",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryMetaBadge(
    label: String,
    accent: Color
) {
    Box(
        modifier = Modifier
            .background(accent.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}
