package com.example.ui.screens

import androidx.compose.runtime.Composable
import com.example.model.CacheDirectoryInfo
import com.example.model.LargeFile
import com.example.model.StorageAnalyzerState
import com.example.model.StorageFilter
import com.example.model.StorageInfo
import com.example.ui.components.StorageAnalyzerComponent

@Composable
fun StorageHunterScreen(
    storageInfo: StorageInfo,
    analyzerState: StorageAnalyzerState,
    cacheDirectories: List<CacheDirectoryInfo>,
    largeFiles: List<LargeFile>,
    onScanStorage: () -> Unit,
    onPurgeCache: () -> Unit,
    onSelectFilter: (StorageFilter) -> Unit,
    onDismissReclaimed: () -> Unit,
    onClearDirectory: (String) -> Unit,
    onDeleteFile: (LargeFile) -> Unit,
    showPostOpSupport: Boolean = false,
    onOpenDonate: () -> Unit = {}
) {
    StorageAnalyzerComponent(
        storageInfo = storageInfo,
        analyzerState = analyzerState,
        cacheDirectories = cacheDirectories,
        largeFiles = largeFiles,
        onScanStorage = onScanStorage,
        onClearCache = onPurgeCache,
        onSelectFilter = onSelectFilter,
        onDismissReclaimed = onDismissReclaimed,
        onClearDirectory = onClearDirectory,
        onDeleteFile = onDeleteFile,
        showPostOpSupport = showPostOpSupport,
        onOpenDonate = onOpenDonate
    )
}
