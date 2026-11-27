package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CpuInfo
import com.example.model.DisplayStats
import com.example.model.MemoryInfo
import com.example.model.NetworkInfo
import com.example.model.QuickScanResult
import com.example.model.RemoteInfo
import com.example.model.StorageInfo
import com.example.model.formatByteSize
import com.example.ui.components.BentoCard
import com.example.ui.components.BentoQuickScanHero
import com.example.ui.components.CompactSupportBanner
import com.example.ui.components.RealtimeGaugesSection
import com.example.ui.components.tvClickable
import com.example.ui.components.tvFocusable
import com.example.ui.theme.CardBorderNavy
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.CyanPrimary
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

@Composable
fun DashboardScreen(
    storageInfo: StorageInfo,
    memoryInfo: MemoryInfo,
    cpuInfo: CpuInfo,
    networkInfo: NetworkInfo,
    remoteInfo: RemoteInfo,
    displayStats: DisplayStats,
    scanResult: QuickScanResult,
    onStartScan: () -> Unit,
    onResetScan: () -> Unit,
    onOpenStorageAnalyzer: () -> Unit,
    onQuickOptimize: () -> Unit,
    showSupportBanner: Boolean = false,
    showPostOpSupport: Boolean = false,
    onOpenDonate: () -> Unit = {},
    onDismissSupportBanner: () -> Unit = {}
) {
    var showGaugeHelpDialog by remember { mutableStateOf(false) }

    val memoryHealth = (100f - memoryInfo.usedPercentage * 100f).coerceIn(0f, 100f)
    val cpuHealth = (100f - cpuInfo.usagePercentage).coerceIn(0f, 100f)
    val storageHealth = (storageInfo.freePercentage * 100f).coerceIn(0f, 100f)
    val networkHealth = if (networkInfo.isConnected) {
        (100f - networkInfo.pingMs.coerceIn(0, 90)).coerceIn(10f, 100f)
    } else 0f

    // Aggregated Score: 35% memory, 25% cpu, 25% storage, 15% network
    val targetHealthScore = (
        memoryHealth * 0.35f +
            cpuHealth * 0.25f +
            storageHealth * 0.25f +
            networkHealth * 0.15f
        ).toInt().coerceIn(0, 100)

    val animatedHealthScore by animateIntAsState(
        targetValue = targetHealthScore,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "healthScoreInt"
    )

    val animatedStorageProgress by animateFloatAsState(
        targetValue = storageInfo.usedPercentage,
        animationSpec = tween(650),
        label = "dashStorageProgress"
    )
    val animatedCpuProgress by animateFloatAsState(
        targetValue = (cpuInfo.usagePercentage / 100f).coerceIn(0f, 1f),
        animationSpec = tween(650),
        label = "dashCpuProgress"
    )
    val animatedMemoryProgress by animateFloatAsState(
        targetValue = memoryInfo.usedPercentage,
        animationSpec = tween(650),
        label = "dashMemoryProgress"
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columnCount = if (maxWidth >= 820.dp) 3 else 2

        LazyVerticalGrid(
            columns = GridCells.Fixed(columnCount),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Gauges Section
            item(span = { GridItemSpan(columnCount) }) {
                RealtimeGaugesSection(
                    storageInfo = storageInfo,
                    memoryInfo = memoryInfo,
                    networkInfo = networkInfo,
                    onInfoClick = { showGaugeHelpDialog = !showGaugeHelpDialog }
                )
            }

            // Expandable Gauges Guide
            item(span = { GridItemSpan(columnCount) }) {
                AnimatedVisibility(
                    visible = showGaugeHelpDialog,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.gauge_help_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyanPrimary
                                )
                                IconButton(
                                    onClick = { showGaugeHelpDialog = false },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .tvFocusable(shape = CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.close_guide),
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            GuideItem(stringResource(R.string.gauge_help_storage_title), stringResource(R.string.gauge_help_storage_desc))
                            Spacer(modifier = Modifier.height(6.dp))
                            GuideItem(stringResource(R.string.gauge_help_memory_title), stringResource(R.string.gauge_help_memory_desc))
                            Spacer(modifier = Modifier.height(6.dp))
                            GuideItem(stringResource(R.string.gauge_help_network_title), stringResource(R.string.gauge_help_network_desc))
                        }
                    }
                }
            }

            // Non-intrusive Compact Support Banner (only after Satisfaction Safeguard criteria are met)
            if (showSupportBanner) {
                item(span = { GridItemSpan(columnCount) }) {
                    CompactSupportBanner(
                        onOpenDonate = onOpenDonate,
                        onDismiss = onDismissSupportBanner
                    )
                }
            }

            // Hero Quick Scan Card
            item(span = { GridItemSpan(columnCount) }) {
                BentoQuickScanHero(
                    scanResult = scanResult,
                    onStartScan = onStartScan,
                    onResetScan = onResetScan,
                    showPostOpSupport = showPostOpSupport,
                    onOpenDonate = onOpenDonate
                )
            }

            // Bento 1: Aggregated System Health Score
            item {
                val statusColor = when {
                    animatedHealthScore >= 75 -> HealthyGreen
                    animatedHealthScore >= 50 -> WarningAmber
                    else -> CriticalRed
                }
                val statusText = when {
                    animatedHealthScore >= 75 -> stringResource(R.string.health_status_good)
                    animatedHealthScore >= 50 -> stringResource(R.string.health_status_warning)
                    else -> stringResource(R.string.health_status_critical)
                }

                BentoCard(
                    title = stringResource(R.string.health_score_title),
                    modifier = Modifier.heightIn(min = 152.dp),
                    icon = Icons.Default.AutoAwesome,
                    iconColor = statusColor
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$animatedHealthScore%",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .background(statusColor.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor
                                )
                            }
                        }
                        Text(
                            text = if (animatedHealthScore >= 75) {
                                stringResource(R.string.health_optimal)
                            } else {
                                stringResource(R.string.health_suboptimal)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bento 2: Network Speed & Latency
            item {
                BentoCard(
                    title = stringResource(R.string.card_network_speed),
                    modifier = Modifier.heightIn(min = 152.dp),
                    icon = Icons.Default.Wifi
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = String.format(Locale.US, "%.1f", networkInfo.downloadSpeedMbps),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.net_diag_bw_unit),
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanPrimary,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(text = stringResource(R.string.stream_velocity), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = "${networkInfo.pingMs} ms",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = stringResource(R.string.packet_loss), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = String.format(Locale.US, "%.2f%%", networkInfo.packetLossPct),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (networkInfo.packetLossPct < 1.0) HealthyGreen else WarningAmber
                                )
                            }
                        }
                    }
                }
            }

            // Bento 3: Flash Storage Partition (clickable -> opens Storage Analyzer!)
            item {
                BentoCard(
                    title = stringResource(R.string.card_storage_capacity),
                    modifier = Modifier.heightIn(min = 152.dp),
                    icon = Icons.Default.Storage,
                    onClick = onOpenStorageAnalyzer
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${formatByteSize(storageInfo.usedBytes)} / ${formatByteSize(storageInfo.totalBytes)}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        LinearProgressIndicator(
                            progress = { animatedStorageProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape),
                            color = if (animatedStorageProgress > 0.85f) CriticalRed else CyanPrimary,
                            trackColor = CardBorderNavy
                        )

                        Text(
                            text = "${formatByteSize(storageInfo.safeFreeBytes)} ${stringResource(R.string.storage_left)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bento 4: CPU Performance
            item {
                BentoCard(
                    title = stringResource(R.string.card_cpu_usage),
                    modifier = Modifier.heightIn(min = 152.dp),
                    icon = Icons.Default.Memory
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${cpuInfo.usagePercentage}%",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (animatedCpuProgress > 0.8f) CriticalRed else CyanPrimary
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                val clockLabel = if (cpuInfo.clockSpeedGhz > 0.0) {
                                    "${cpuInfo.coreCount}C @ ${String.format(Locale.US, "%.1f", cpuInfo.clockSpeedGhz)}GHz"
                                } else {
                                    "${cpuInfo.coreCount}C"
                                }
                                Text(
                                    text = clockLabel,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f°C", cpuInfo.temperatureC),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (cpuInfo.temperatureC < 60.0) HealthyGreen else WarningAmber
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { animatedCpuProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape),
                            color = if (animatedCpuProgress > 0.8f) CriticalRed else CyanPrimary,
                            trackColor = CardBorderNavy
                        )

                        Text(
                            text = "${cpuInfo.architecture} · ${cpuInfo.loadAverage.take(12)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bento 5: RAM Allocation
            item {
                BentoCard(
                    title = stringResource(R.string.card_memory_allocation),
                    modifier = Modifier.heightIn(min = 152.dp),
                    icon = Icons.Default.Speed
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "${(animatedMemoryProgress * 100).toInt()}%",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (animatedMemoryProgress > 0.8f) CriticalRed else CyanPrimary
                            )
                            Text(
                                text = "${formatByteSize(memoryInfo.safeUsedBytes)} / ${formatByteSize(memoryInfo.totalBytes)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = TextSecondary
                            )
                        }

                        LinearProgressIndicator(
                            progress = { animatedMemoryProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape),
                            color = if (animatedMemoryProgress > 0.8f) CriticalRed else CyanPrimary,
                            trackColor = CardBorderNavy
                        )

                        Text(
                            text = "${memoryInfo.activeProcessCount} ${stringResource(R.string.active_processes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bento 6: Video Output & Remote Summary
            item {
                BentoCard(
                    title = stringResource(R.string.card_video_output),
                    modifier = Modifier.heightIn(min = 152.dp),
                    icon = Icons.Default.Tv
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${displayStats.width}×${displayStats.height}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${String.format(Locale.US, "%.0f", displayStats.refreshRateHz)} Hz",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                            Box(
                                modifier = Modifier
                                    .background(MedicalGlowBlue, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = displayStats.activeHdrFormat,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanPrimary
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SettingsRemote,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            val remoteBat = if (remoteInfo.batteryPct >= 0) {
                                "${remoteInfo.batteryPct}%"
                            } else {
                                stringResource(R.string.remote_ac_power)
                            }
                            Text(
                                text = "$remoteBat • ${if (remoteInfo.isConnected) stringResource(R.string.online) else stringResource(R.string.offline)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (remoteInfo.isConnected) HealthyGreen else CriticalRed,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Storage Analyzer Quick Launch Banner Card
            item(span = { GridItemSpan(columnCount) }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvClickable(shape = RoundedCornerShape(20.dp), onClick = onOpenStorageAnalyzer)
                        .testTag("fast_purge_card"),
                    colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, CardBorderNavy)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(MedicalGlowBlue, RoundedCornerShape(13.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CleaningServices,
                                    contentDescription = null,
                                    tint = CyanPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.fast_purge_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = stringResource(R.string.fast_purge_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .background(CyanPrimary, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.purge_action),
                                style = MaterialTheme.typography.labelLarge,
                                color = OnAccentContent
                            )
                        }
                    }
                }
            }
        }

        // Floating Quick Actions Dock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth(0.95f),
                colors = CardDefaults.cardColors(containerColor = SurfaceNavy.copy(alpha = 0.96f)),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.2.dp, CyanPrimary.copy(alpha = 0.65f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.quick_actions_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(0.8f)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onQuickOptimize,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanPrimary,
                                contentColor = OnAccentContent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .tvFocusable(shape = RoundedCornerShape(12.dp))
                                .testTag("quick_optimize_button")
                        ) {
                            Icon(imageVector = Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.quick_action_optimize),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Button(
                            onClick = onOpenStorageAnalyzer,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HealthyGreen,
                                contentColor = OnAccentContent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .tvFocusable(shape = RoundedCornerShape(12.dp))
                                .testTag("quick_storage_analyzer_button")
                        ) {
                            Icon(imageVector = Icons.Default.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.quick_action_scan),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideItem(title: String, desc: String) {
    Column {
        Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Text(text = desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
