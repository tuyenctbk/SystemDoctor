package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppInfo
import com.example.model.MemoryInfo
import com.example.model.PerformanceOptimizationResult
import com.example.model.formatByteSize
import com.example.ui.components.tvClickable
import com.example.ui.components.tvFocusable
import com.example.ui.theme.CardBorderNavy
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DeepBackground
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MedicalGlowBlue
import com.example.ui.theme.OnAccentContent
import com.example.ui.theme.OnDangerWhite
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.SystemViewModel

@Composable
fun AppManagerScreen(
    installedApps: List<AppInfo>,
    selectedCount: Int,
    memoryInfo: MemoryInfo,
    optimizationResult: PerformanceOptimizationResult,
    currentSortType: SystemViewModel.AppSortType,
    onSortTypeChange: (SystemViewModel.AppSortType) -> Unit,
    onOptimizeMemory: () -> Unit,
    onToggleApp: (AppInfo) -> Unit,
    onHibernate: (AppInfo) -> Unit,
    onUninstallBatch: () -> Unit
) {
    val ownPackageName = LocalContext.current.packageName
    var searchFilter by remember { mutableStateOf("") }
    val filteredApps = remember(installedApps, searchFilter) {
        if (searchFilter.isBlank()) installedApps
        else installedApps.filter {
            it.appLabel.contains(searchFilter, ignoreCase = true) ||
                it.packageName.contains(searchFilter, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Performance Optimizer Hero Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = CyanPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.perf_optimizer_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (optimizationResult.hasCompleted) {
                            stringResource(
                                R.string.perf_optimizer_summary_format,
                                optimizationResult.stoppedProcessCount,
                                formatByteSize(optimizationResult.reclaimedRamBytes)
                            )
                        } else {
                            stringResource(R.string.perf_optimizer_desc)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (optimizationResult.hasCompleted) HealthyGreen else TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            R.string.app_manager_ram_tasks_format,
                            formatByteSize(memoryInfo.safeUsedBytes),
                            formatByteSize(memoryInfo.totalBytes),
                            memoryInfo.activeProcessCount
                        ),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Button(
                    onClick = onOptimizeMemory,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanPrimary,
                        contentColor = OnAccentContent,
                        disabledContainerColor = SurfaceElevated,
                        disabledContentColor = TextSecondary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .tvFocusable(shape = RoundedCornerShape(14.dp))
                        .testTag("optimize_memory_button"),
                    enabled = !optimizationResult.isOptimizing
                ) {
                    if (optimizationResult.isOptimizing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = CyanPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (optimizationResult.isOptimizing) {
                            stringResource(R.string.optimizing_progress)
                        } else {
                            stringResource(R.string.optimize_now_action)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // Search, Sort & Batch Uninstall Panel
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, CardBorderNavy)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                OutlinedTextField(
                    value = searchFilter,
                    onValueChange = { searchFilter = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_apps_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_search_field"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanPrimary,
                        unfocusedBorderColor = CardBorderNavy,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = DeepBackground,
                        unfocusedContainerColor = DeepBackground
                    ),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.sort_by),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        SortChipButton(
                            label = stringResource(R.string.sort_size),
                            selected = currentSortType == SystemViewModel.AppSortType.SIZE,
                            onClick = { onSortTypeChange(SystemViewModel.AppSortType.SIZE) },
                            tag = "sort_size_button"
                        )
                        SortChipButton(
                            label = stringResource(R.string.sort_last_used),
                            selected = currentSortType == SystemViewModel.AppSortType.LAST_USED,
                            onClick = { onSortTypeChange(SystemViewModel.AppSortType.LAST_USED) },
                            tag = "sort_last_used_button"
                        )
                    }

                    Button(
                        onClick = onUninstallBatch,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CriticalRed,
                            contentColor = OnDangerWhite,
                            disabledContainerColor = SurfaceElevated,
                            disabledContentColor = TextSecondary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .tvFocusable(shape = RoundedCornerShape(12.dp), glowColor = CriticalRed)
                            .testTag("batch_uninstall_button"),
                        enabled = selectedCount > 0
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                R.string.uninstall_batch_button_format,
                                stringResource(R.string.uninstall_action),
                                selectedCount
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Installed Apps List
        if (filteredApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.SearchOff,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.no_apps_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(
                    items = filteredApps,
                    key = { it.packageName }
                ) { app ->
                    val isUninstallable = !app.isSystemApp && app.packageName != ownPackageName
                    AppRow(
                        app = app,
                        isUninstallable = isUninstallable,
                        onCheckedChange = { if (isUninstallable) onToggleApp(app) },
                        onHibernateClick = { onHibernate(app) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun SortChipButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) CyanPrimary else DeepBackground,
            contentColor = if (selected) OnAccentContent else TextSecondary
        ),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .tvFocusable(shape = RoundedCornerShape(10.dp))
            .testTag(tag)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun AppRow(
    app: AppInfo,
    onCheckedChange: (Boolean) -> Unit,
    onHibernateClick: () -> Unit,
    modifier: Modifier = Modifier,
    isUninstallable: Boolean = !app.isSystemApp
) {
    val rowModifier = if (isUninstallable) {
        modifier
            .fillMaxWidth()
            .tvClickable(
                shape = RoundedCornerShape(16.dp),
                onClick = { onCheckedChange(!app.isSelected) }
            )
    } else {
        modifier.fillMaxWidth()
    }

    Row(
        modifier = rowModifier
            .background(SurfaceNavy, RoundedCornerShape(16.dp))
            .border(1.dp, if (app.isSelected) CyanPrimary else CardBorderNavy, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = app.isSelected,
                enabled = isUninstallable,
                onCheckedChange = { if (isUninstallable) onCheckedChange(it) },
                colors = CheckboxDefaults.colors(
                    checkedColor = CyanPrimary,
                    uncheckedColor = CardBorderNavy,
                    disabledUncheckedColor = CardBorderNavy.copy(alpha = 0.4f),
                    checkmarkColor = OnAccentContent
                ),
                modifier = Modifier
                    .focusProperties { canFocus = false }
                    .testTag("app_checkbox_${app.packageName}")
            )

            Spacer(modifier = Modifier.width(6.dp))

            Column {
                Text(
                    text = app.appLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatByteSize(app.sizeBytes)} • ${app.packageName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        OutlinedButton(
            onClick = onHibernateClick,
            border = BorderStroke(1.dp, CardBorderNavy),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = MedicalGlowBlue),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
                .heightIn(min = 40.dp)
                .tvFocusable(shape = RoundedCornerShape(10.dp))
                .testTag("force_stop_${app.packageName}")
        ) {
            Text(
                text = stringResource(R.string.force_stop_action),
                style = MaterialTheme.typography.labelSmall,
                color = CyanPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
