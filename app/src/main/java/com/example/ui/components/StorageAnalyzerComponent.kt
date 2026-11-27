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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CacheDirectoryInfo
import com.example.model.LargeFile
import com.example.model.LargeFileCategory
import com.example.model.StorageAnalyzerState
import com.example.model.StorageFilter
import com.example.model.StorageInfo
import com.example.model.formatByteSize
import com.example.ui.theme.ApkOrange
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
import com.example.ui.theme.VideoIndigo
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StorageAnalyzerComponent(
    storageInfo: StorageInfo,
    analyzerState: StorageAnalyzerState,
    cacheDirectories: List<CacheDirectoryInfo>,
    largeFiles: List<LargeFile>,
    onScanStorage: () -> Unit,
    onClearCache: () -> Unit,
    onSelectFilter: (StorageFilter) -> Unit,
    onDismissReclaimed: () -> Unit,
    onClearDirectory: (String) -> Unit,
    onDeleteFile: (LargeFile) -> Unit,
    showPostOpSupport: Boolean = false,
    onOpenDonate: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val totalCacheBytes = remember(storageInfo, cacheDirectories) {
        maxOf(storageInfo.reclaimableCacheBytes, cacheDirectories.sumOf { it.sizeBytes })
    }
    val totalLargeFilesBytes = remember(largeFiles) {
        largeFiles.sumOf { it.sizeBytes }
    }

    val showCaches = analyzerState.selectedFilter == StorageFilter.ALL ||
        analyzerState.selectedFilter == StorageFilter.CACHE

    val filteredLargeFiles = remember(largeFiles, analyzerState.selectedFilter) {
        when (analyzerState.selectedFilter) {
            StorageFilter.ALL -> largeFiles
            StorageFilter.CACHE -> largeFiles.filter { it.category == LargeFileCategory.CACHE || it.category == LargeFileCategory.OBB }
            StorageFilter.VIDEO -> largeFiles.filter { it.category == LargeFileCategory.VIDEO }
            StorageFilter.APK -> largeFiles.filter { it.category == LargeFileCategory.APK }
            StorageFilter.OTHER -> largeFiles.filter { it.category == LargeFileCategory.OTHER }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Storage Analyzer Control & Visual Breakdown Hero Card
        item(key = "storage_analyzer_hero") {
            StorageAnalyzerHeroCard(
                storageInfo = storageInfo,
                analyzerState = analyzerState,
                reclaimableCacheBytes = totalCacheBytes,
                largeFilesBytes = totalLargeFilesBytes,
                onScanStorage = onScanStorage,
                onClearCache = onClearCache,
                onDismissReclaimed = onDismissReclaimed,
                showPostOpSupport = showPostOpSupport,
                onOpenDonate = onOpenDonate
            )
        }

        // 2. Category Filter Bar
        item(key = "storage_filter_bar") {
            StorageFilterChipRow(
                selectedFilter = analyzerState.selectedFilter,
                onSelectFilter = onSelectFilter
            )
        }

        // 3. Cache Clusters Section
        if (showCaches) {
            item(key = "cache_section_header") {
                SectionHeaderRow(
                    title = stringResource(R.string.cache_dirs_title),
                    badge = "${cacheDirectories.size}"
                )
            }

            if (cacheDirectories.isEmpty()) {
                item(key = "cache_empty_card") {
                    CleanEmptyCard(message = stringResource(R.string.no_cache_dirs))
                }
            } else {
                items(
                    items = cacheDirectories,
                    key = { "cache_${it.directoryPath}" }
                ) { dir ->
                    CacheDirectoryItemRow(
                        dirInfo = dir,
                        onClear = { onClearDirectory(dir.directoryPath) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }

        // 4. Large Files Scanner Section
        item(key = "large_files_header") {
            SectionHeaderRow(
                title = stringResource(R.string.big_file_hunter_title),
                badge = "${filteredLargeFiles.size}"
            )
        }

        if (filteredLargeFiles.isEmpty()) {
            item(key = "large_files_empty") {
                CleanEmptyCard(message = stringResource(R.string.no_large_files))
            }
        } else {
            items(
                items = filteredLargeFiles,
                key = { "file_${it.filePath}" }
            ) { file ->
                LargeFileItemRow(
                    file = file,
                    onDelete = { onDeleteFile(file) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorageAnalyzerHeroCard(
    storageInfo: StorageInfo,
    analyzerState: StorageAnalyzerState,
    reclaimableCacheBytes: Long,
    largeFilesBytes: Long,
    onScanStorage: () -> Unit,
    onClearCache: () -> Unit,
    onDismissReclaimed: () -> Unit,
    showPostOpSupport: Boolean = false,
    onOpenDonate: () -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scanIconSpin")
    val radarRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarRotation"
    )

    val animatedScanProgress by animateFloatAsState(
        targetValue = analyzerState.scanProgress,
        animationSpec = tween(400, easing = FastOutSlowInEasing),
        label = "storageScanProgress"
    )

    val safeTotal = storageInfo.totalBytes.coerceAtLeast(1L).toFloat()
    val rawVideo = (storageInfo.videoBytes / safeTotal).coerceIn(0f, 1f)
    val rawApk = (storageInfo.apkBytes / safeTotal).coerceIn(0f, 1f)
    val rawCache = (storageInfo.cacheBytes / safeTotal).coerceIn(0f, 1f)
    val rawGhost = (storageInfo.ghostBytes / safeTotal).coerceIn(0f, 1f)
    val accountedUsedBytes = (storageInfo.videoBytes + storageInfo.apkBytes + storageInfo.cacheBytes + storageInfo.ghostBytes)
        .coerceAtMost(storageInfo.usedBytes)
    val otherUsedBytes = (storageInfo.usedBytes - accountedUsedBytes).coerceAtLeast(0L)
    val rawOtherUsed = (otherUsedBytes / safeTotal).coerceIn(0f, 1f)
    val rawFree = (storageInfo.safeFreeBytes / safeTotal).coerceIn(0f, 1f)

    val animVideo by animateFloatAsState(rawVideo, tween(650), label = "segVideo")
    val animApk by animateFloatAsState(rawApk, tween(650), label = "segApk")
    val animCache by animateFloatAsState(rawCache, tween(650), label = "segCache")
    val animGhost by animateFloatAsState(rawGhost, tween(650), label = "segGhost")
    val animOtherUsed by animateFloatAsState(rawOtherUsed, tween(650), label = "segOtherUsed")
    val animFree by animateFloatAsState(rawFree, tween(650), label = "segFree")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("storage_analyzer_card"),
        colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(CyanPrimary.copy(alpha = 0.45f), CardBorderNavy)
            )
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(MedicalGlowBlue, RoundedCornerShape(12.dp))
                            .border(1.dp, CyanPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = null,
                            tint = CyanPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.storage_analyzer_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.storage_analyzer_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Used / Total mono pill
                Box(
                    modifier = Modifier
                        .background(SurfaceElevated, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${formatByteSize(storageInfo.usedBytes)} / ${formatByteSize(storageInfo.totalBytes)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyanPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Animated Multi-Segment Visual Storage Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .clip(CircleShape)
                    .background(CardBorderNavy)
            ) {
                val sum = animVideo + animApk + animCache + animGhost + animOtherUsed + animFree
                if (sum > 0.001f) {
                    if (animVideo > 0.002f) {
                        Box(modifier = Modifier.weight(animVideo).fillMaxHeight().background(VideoIndigo))
                    }
                    if (animApk > 0.002f) {
                        Box(modifier = Modifier.weight(animApk).fillMaxHeight().background(ApkOrange))
                    }
                    if (animCache > 0.002f) {
                        Box(modifier = Modifier.weight(animCache).fillMaxHeight().background(CyanPrimary))
                    }
                    if (animGhost > 0.002f) {
                        Box(modifier = Modifier.weight(animGhost).fillMaxHeight().background(CriticalRed))
                    }
                    if (animOtherUsed > 0.002f) {
                        Box(modifier = Modifier.weight(animOtherUsed).fillMaxHeight().background(TextSecondary.copy(alpha = 0.45f)))
                    }
                    if (animFree > 0.002f) {
                        Box(modifier = Modifier.weight(animFree).fillMaxHeight().background(HealthyGreen))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Color Legends
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StorageLegendDot(VideoIndigo, stringResource(R.string.legend_video), formatByteSize(storageInfo.videoBytes))
                StorageLegendDot(ApkOrange, stringResource(R.string.legend_apk), formatByteSize(storageInfo.apkBytes))
                StorageLegendDot(CyanPrimary, stringResource(R.string.legend_cache), formatByteSize(storageInfo.cacheBytes))
                StorageLegendDot(CriticalRed, stringResource(R.string.legend_ghost), formatByteSize(storageInfo.ghostBytes))
                StorageLegendDot(HealthyGreen, stringResource(R.string.legend_free), formatByteSize(storageInfo.safeFreeBytes))
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Dual Summary Metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatTile(
                    label = stringResource(R.string.storage_analyzer_reclaimable),
                    value = formatByteSize(reclaimableCacheBytes),
                    accent = if (reclaimableCacheBytes > 0L) CyanPrimary else HealthyGreen,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatTile(
                    label = stringResource(R.string.storage_analyzer_large_files_total),
                    value = formatByteSize(largeFilesBytes),
                    accent = if (largeFilesBytes > 0L) WarningAmber else HealthyGreen,
                    modifier = Modifier.weight(1f)
                )
            }

            // Live Scan Progress Area
            AnimatedVisibility(
                visible = analyzerState.isScanning,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                        .background(DeepBackground, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    val stepRes = when (analyzerState.scanStageIndex) {
                        0 -> R.string.storage_scan_step_internal
                        1 -> R.string.storage_scan_step_external
                        2 -> R.string.storage_scan_step_large
                        else -> R.string.storage_scan_step_done
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(stepRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPrimary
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

            // Reclaimed Success Confirmation Banner
            AnimatedVisibility(
                visible = analyzerState.lastReclaimedBytes > 0L && !analyzerState.isScanning,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                        .background(HealthyGreen.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                        .border(1.dp, HealthyGreen.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = HealthyGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.storage_analyzer_reclaimed_banner,
                                formatByteSize(analyzerState.lastReclaimedBytes)
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = HealthyGreen
                        )
                    }
                    IconButton(
                        onClick = onDismissReclaimed,
                        modifier = Modifier
                            .size(32.dp)
                            .tvFocusable(shape = CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.close_guide),
                            tint = HealthyGreen,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = analyzerState.lastReclaimedBytes > 0L && !analyzerState.isScanning && showPostOpSupport,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                PostOperationSupportCard(
                    onOpenDonate = onOpenDonate,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Action Buttons: SCAN STORAGE & CLEAR CACHE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onScanStorage,
                    enabled = !analyzerState.isScanning && !analyzerState.isClearingCache,
                    border = BorderStroke(1.2.dp, CyanPrimary.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .tvFocusable(shape = RoundedCornerShape(14.dp))
                        .testTag("storage_analyzer_scan_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Radar,
                        contentDescription = null,
                        tint = CyanPrimary,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(if (analyzerState.isScanning) radarRotation else 0f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (analyzerState.isScanning) {
                            stringResource(R.string.storage_analyzer_scanning)
                        } else {
                            stringResource(R.string.storage_analyzer_scan_action)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onClearCache,
                    enabled = reclaimableCacheBytes > 0L && !analyzerState.isClearingCache && !analyzerState.isScanning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanPrimary,
                        contentColor = OnAccentContent,
                        disabledContainerColor = SurfaceElevated,
                        disabledContentColor = TextSecondary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .heightIn(min = 48.dp)
                        .tvFocusable(shape = RoundedCornerShape(14.dp))
                        .testTag("storage_analyzer_clear_cache_button")
                ) {
                    if (analyzerState.isClearingCache) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = OnAccentContent
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.storage_analyzer_clearing),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.CleaningServices,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val label = if (reclaimableCacheBytes > 0L) {
                            "${stringResource(R.string.storage_analyzer_clear_cache)} (${formatByteSize(reclaimableCacheBytes)})"
                        } else {
                            stringResource(R.string.storage_analyzer_nothing_to_clear)
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(DeepBackground, RoundedCornerShape(14.dp))
            .border(1.dp, CardBorderNavy, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

@Composable
private fun StorageLegendDot(color: Color, name: String, formattedSize: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = "$name · $formattedSize",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun StorageFilterChipRow(
    selectedFilter: StorageFilter,
    onSelectFilter: (StorageFilter) -> Unit
) {
    val filters = listOf(
        StorageFilter.ALL to R.string.storage_filter_all,
        StorageFilter.CACHE to R.string.storage_filter_cache,
        StorageFilter.VIDEO to R.string.storage_filter_video,
        StorageFilter.APK to R.string.storage_filter_apk,
        StorageFilter.OTHER to R.string.storage_filter_other
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        filters.forEach { (filter, labelRes) ->
            val selected = selectedFilter == filter
            Box(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .tvClickable(
                        shape = RoundedCornerShape(12.dp),
                        onClick = { onSelectFilter(filter) }
                    )
                    .background(
                        color = if (selected) CyanPrimary else SurfaceNavy,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = if (selected) CyanPrimary else CardBorderNavy,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("storage_filter_${filter.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) OnAccentContent else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(title: String, badge: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
        Box(
            modifier = Modifier
                .background(SurfaceElevated, CircleShape)
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = badge,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = CyanPrimary
            )
        }
    }
}

@Composable
private fun CleanEmptyCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceNavy.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CardBorderNavy)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = HealthyGreen,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun CacheDirectoryItemRow(
    dirInfo: CacheDirectoryInfo,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceNavy, RoundedCornerShape(16.dp))
            .border(1.dp, CardBorderNavy, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(MedicalGlowBlue, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint = CyanPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            val dirTitle = stringResource(dirInfo.kind.titleRes)
            Column {
                Text(
                    text = dirTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.storage_dir_items_format, dirInfo.fileCount, dirInfo.directoryPath),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = formatByteSize(dirInfo.sizeBytes),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = CyanPrimary
            )
            Button(
                onClick = onClear,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanPrimary,
                    contentColor = OnAccentContent
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .tvFocusable(shape = RoundedCornerShape(10.dp))
                    .testTag("clear_dir_${dirInfo.kind.name.lowercase()}")
            ) {
                Text(
                    text = stringResource(R.string.clear_dir_action),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun LargeFileItemRow(
    file: LargeFile,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeColor = when (file.category) {
        LargeFileCategory.VIDEO -> VideoIndigo
        LargeFileCategory.APK -> ApkOrange
        LargeFileCategory.CACHE, LargeFileCategory.OBB -> CyanPrimary
        LargeFileCategory.OTHER -> WarningAmber
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceNavy, RoundedCornerShape(16.dp))
            .border(1.dp, CardBorderNavy, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(badgeColor.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (file.category) {
                        LargeFileCategory.VIDEO -> Icons.Default.PlayCircle
                        LargeFileCategory.APK -> Icons.Default.InstallMobile
                        LargeFileCategory.CACHE, LargeFileCategory.OBB -> Icons.Default.FolderOpen
                        LargeFileCategory.OTHER -> Icons.AutoMirrored.Filled.InsertDriveFile
                    },
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = file.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${stringResource(file.category.labelRes)} • ${file.filePath}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = formatByteSize(file.sizeBytes),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = CriticalRed
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(44.dp)
                    .tvFocusable(shape = CircleShape, glowColor = CriticalRed)
                    .background(CriticalRed.copy(alpha = 0.14f), CircleShape)
                    .testTag("delete_file_${file.fileName}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = stringResource(R.string.delete_large_file_desc),
                    tint = CriticalRed,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
