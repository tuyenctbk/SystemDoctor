package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BatteryHealthReport
import com.example.model.DisplayStats
import com.example.model.HardwareDiagnosticReport
import com.example.model.NetworkDiagnosticReport
import com.example.model.PermissionAudit
import com.example.ui.components.BatteryHealthComponent
import com.example.ui.components.HardwareDiagnosticComponent
import com.example.ui.components.NetworkDiagnosticComponent
import com.example.ui.components.SettingsSupportSection
import com.example.ui.components.tvClickable
import com.example.ui.components.tvFocusable
import com.example.ui.theme.CardBorderNavy
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DeepBackground
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MedicalGlowBlue
import com.example.ui.theme.OnAccentContent
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun DiagnosticsLabScreen(
    hardwareReport: HardwareDiagnosticReport,
    batteryHealth: BatteryHealthReport,
    networkReport: NetworkDiagnosticReport,
    displayStats: DisplayStats,
    permissionAudits: List<PermissionAudit>,
    autoOptimize: Boolean,
    isDarkMode: Boolean,
    isSupporter: Boolean,
    onRunHardwareDiagnostic: () -> Unit,
    onRefreshBatteryHealth: () -> Unit,
    onRunNetworkDiagnostic: () -> Unit,
    onOpenDonate: () -> Unit,
    onToggleAutoOptimize: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onTriggerPixelTest: (Int) -> Unit,
    onTriggerStrobe: () -> Unit,
    onTriggerColorCycle: () -> Unit,
    onRevokePermission: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 0. Hardware Diagnostic Component (CPU Temp, RAM Usage, Screen Refresh Rate)
        item {
            HardwareDiagnosticComponent(
                report = hardwareReport,
                onRunDiagnostic = onRunHardwareDiagnostic,
                batteryHealth = batteryHealth
            )
        }

        // 0b. Battery Health Component (Charge, Temperature & Cycle Estimation) integrated into Hardware Diagnostics
        item {
            BatteryHealthComponent(
                report = batteryHealth,
                onRefresh = onRefreshBatteryHealth
            )
        }

        // 1. Network Diagnostic Component (ConnectivityManager, Ping Latency & Bandwidth Gauges)
        item {
            NetworkDiagnosticComponent(
                report = networkReport,
                onRunDiagnostic = onRunNetworkDiagnostic
            )
        }

        // 2. Video Output Validation
        item {
            val resBadge = when {
                displayStats.width >= 3840 || displayStats.height >= 3840 -> stringResource(R.string.video_res_4k)
                displayStats.width >= 2560 || displayStats.height >= 2560 -> stringResource(R.string.video_res_qhd)
                displayStats.width >= 1920 || displayStats.height >= 1920 -> stringResource(R.string.video_res_fhd)
                else -> stringResource(R.string.video_res_hd)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, CardBorderNavy)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Tv, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.video_output_validation),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(MedicalGlowBlue, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.live_stats),
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = stringResource(R.string.physical_resolution), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                text = "${displayStats.width} × ${displayStats.height} ($resBadge)",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = stringResource(R.string.dynamic_refresh_rate), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                text = "${String.format(Locale.US, "%.1f", displayStats.refreshRateHz)} Hz",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = stringResource(R.string.active_hdr_standard), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                text = displayStats.activeHdrFormat,
                                style = MaterialTheme.typography.titleSmall,
                                color = HealthyGreen
                            )
                        }

                        Text(
                            text = stringResource(R.string.cable_signal_excellent),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // 3. Dead Pixel & Image Retention Repair Tools
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, CardBorderNavy)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.screen_repair_lab),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.screen_repair_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.dead_pixel_tester),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val colors = listOf(Color.Red, Color.Green, Color.Blue, Color.White, Color.Black)
                        val names = listOf("R", "G", "B", "W", "K")

                        colors.forEachIndexed { idx, col ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .tvClickable(
                                        shape = RoundedCornerShape(10.dp),
                                        onClick = { onTriggerPixelTest(idx) }
                                    )
                                    .background(col, RoundedCornerShape(10.dp))
                                    .border(1.dp, CardBorderNavy, RoundedCornerShape(10.dp))
                                    .testTag("pixel_test_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = names[idx],
                                    color = if (col == Color.White || col == Color.Green) Color.Black else Color.White,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onTriggerStrobe,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WarningAmber,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .tvFocusable(shape = RoundedCornerShape(14.dp), glowColor = WarningAmber)
                                .testTag("strobe_repair_button")
                        ) {
                            Icon(imageVector = Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.strobe_repair_action), style = MaterialTheme.typography.labelLarge)
                        }

                        Button(
                            onClick = onTriggerColorCycle,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanPrimary,
                                contentColor = OnAccentContent
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .tvFocusable(shape = RoundedCornerShape(14.dp))
                                .testTag("color_cycle_button")
                        ) {
                            Icon(imageVector = Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.color_cycle_action), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // 4. Privacy Permission Audits
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, CardBorderNavy)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.privacy_permission_audits),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.privacy_audit_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (permissionAudits.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DeepBackground, RoundedCornerShape(12.dp))
                                .border(1.dp, CardBorderNavy, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                                .testTag("permission_audits_empty"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = stringResource(R.string.no_permission_audit_apps),
                                style = MaterialTheme.typography.bodySmall,
                                color = HealthyGreen
                            )
                        }
                    } else {
                        permissionAudits.forEach { audit ->
                            Column(modifier = Modifier.padding(bottom = 10.dp)) {
                                Text(
                                    text = stringResource(audit.category.labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyanPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                audit.grantedApps.take(4).forEach { app ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .background(DeepBackground, RoundedCornerShape(12.dp))
                                            .border(1.dp, CardBorderNavy, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .background(WarningAmber, CircleShape)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = app.appLabel,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = app.packageName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        OutlinedButton(
                                            onClick = { onRevokePermission(app.packageName) },
                                            border = BorderStroke(1.dp, CardBorderNavy),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(containerColor = MedicalGlowBlue),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .heightIn(min = 40.dp)
                                                .tvFocusable(shape = RoundedCornerShape(10.dp))
                                                .testTag("revoke_${audit.category.name.lowercase()}_${app.packageName}")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.revoke_action),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CyanPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Settings Toggles (Persisted)
        item {
            SettingsToggleCard(
                icon = Icons.Default.PowerSettingsNew,
                title = stringResource(R.string.auto_optimize_title),
                description = stringResource(R.string.auto_optimize_desc),
                checked = autoOptimize,
                onToggle = onToggleAutoOptimize,
                switchTestTag = "auto_optimize_switch"
            )
        }

        item {
            SettingsToggleCard(
                icon = Icons.Default.DarkMode,
                title = stringResource(R.string.dark_mode_title),
                description = stringResource(R.string.dark_mode_desc),
                checked = isDarkMode,
                onToggle = onToggleDarkMode,
                switchTestTag = "dark_mode_switch"
            )
        }

        // 6. Static Permanent Support Development Section (Settings / Lab)
        item {
            SettingsSupportSection(
                isSupporter = isSupporter,
                onOpenDonate = onOpenDonate
            )
        }
    }
}

@Composable
private fun SettingsToggleCard(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onToggle: () -> Unit,
    switchTestTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvClickable(shape = RoundedCornerShape(20.dp), onClick = onToggle)
            .background(SurfaceNavy, RoundedCornerShape(20.dp))
            .border(1.dp, CardBorderNavy, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MedicalGlowBlue, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(text = description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = CyanPrimary,
                checkedTrackColor = MedicalGlowBlue,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = DeepBackground
            ),
            modifier = Modifier
                .focusProperties { canFocus = false }
                .testTag(switchTestTag)
        )
    }
}

private fun Modifier.dismissOnTvKey(onDismiss: () -> Unit): Modifier = onPreviewKeyEvent { event ->
    if (event.type == KeyEventType.KeyUp &&
        (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.Back)
    ) {
        onDismiss()
        true
    } else {
        false
    }
}

@Composable
fun DeadPixelTestOverlay(colorIndex: Int, onDismiss: () -> Unit) {
    BackHandler(onBack = onDismiss)
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { try { focusRequester.requestFocus() } catch (_: Exception) { } }

    val colors = listOf(Color.Red, Color.Green, Color.Blue, Color.White, Color.Black)
    val chosenColor = colors.getOrElse(colorIndex) { Color.Red }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(chosenColor)
            .focusRequester(focusRequester)
            .dismissOnTvKey(onDismiss)
            .clickable(onClick = onDismiss)
            .testTag("dead_pixel_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            Text(
                text = stringResource(R.string.pixel_test_overlay_text),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun StrobeRepairOverlay(onDismiss: () -> Unit) {
    BackHandler(onBack = onDismiss)
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { try { focusRequester.requestFocus() } catch (_: Exception) { } }

    val transition = rememberInfiniteTransition(label = "Strobe")
    val strobeColorAlpha by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(120, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "StrobeFlash"
    )

    val color = if (strobeColorAlpha > 0.5f) Color.White else Color.Black

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(color)
            .focusRequester(focusRequester)
            .dismissOnTvKey(onDismiss)
            .clickable(onClick = onDismiss)
            .testTag("strobe_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
                .padding(24.dp)
        ) {
            Text(text = stringResource(R.string.strobe_overlay_title), color = WarningAmber, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.strobe_overlay_desc),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ColorCycleOverlay(onDismiss: () -> Unit) {
    BackHandler(onBack = onDismiss)
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { try { focusRequester.requestFocus() } catch (_: Exception) { } }

    val colors = listOf(Color.Red, Color.Green, Color.Blue, Color.White, Color.Black)
    var activeIdx by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            activeIdx = (activeIdx + 1) % colors.size
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors[activeIdx])
            .focusRequester(focusRequester)
            .dismissOnTvKey(onDismiss)
            .clickable(onClick = onDismiss)
            .testTag("color_cycle_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
                .padding(24.dp)
        ) {
            Text(text = stringResource(R.string.color_cycle_title), color = CyanPrimary, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.color_cycle_desc),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}
