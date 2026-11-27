package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.BillingFeedbackEvent
import com.example.data.BillingUiState
import com.example.data.DonationBillingManager
import com.example.data.DonationEngagementManager
import com.example.data.DonationEngagementState
import com.example.data.DonationTier
import com.example.data.OptimizationWorker
import com.example.data.SystemRepository
import com.example.model.*
import com.example.ui.theme.isAppDarkMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class SystemViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("system_doctor_prefs", Context.MODE_PRIVATE)
    private val repository = SystemRepository(application)
    private val engagementManager = DonationEngagementManager(application)
    private val billingManager = DonationBillingManager(application) {
        engagementManager.markSupporterUnlocked()
    }

    private var refreshJob: Job? = null
    private var quickScanJob: Job? = null
    private var storageScanJob: Job? = null
    private var hardwareDiagJob: Job? = null
    private var networkDiagJob: Job? = null

    val billingState: StateFlow<BillingUiState> = billingManager.uiState
    val billingEvents: SharedFlow<BillingFeedbackEvent> = billingManager.events
    val donationEngagement: StateFlow<DonationEngagementState> = engagementManager.state

    private val _hardwareDiagnostic = MutableStateFlow(HardwareDiagnosticReport())
    val hardwareDiagnostic: StateFlow<HardwareDiagnosticReport> = _hardwareDiagnostic.asStateFlow()

    private val _batteryHealth = MutableStateFlow(BatteryHealthReport())
    val batteryHealth: StateFlow<BatteryHealthReport> = _batteryHealth.asStateFlow()

    private val _networkDiagnostic = MutableStateFlow(NetworkDiagnosticReport())
    val networkDiagnostic: StateFlow<NetworkDiagnosticReport> = _networkDiagnostic.asStateFlow()

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val intentCopy = intent?.let { Intent(it) }
            viewModelScope.launch {
                val updated = withContext(Dispatchers.IO) {
                    repository.readBatteryHealthReport(intentCopy)
                }
                _batteryHealth.value = updated
            }
        }
    }

    private val _storageInfo = MutableStateFlow(StorageInfo(0L, 0L, 0L, 0L, 0L, 0L))
    val storageInfo: StateFlow<StorageInfo> = _storageInfo.asStateFlow()

    private val _memoryInfo = MutableStateFlow(MemoryInfo(0L, 0L, 0))
    val memoryInfo: StateFlow<MemoryInfo> = _memoryInfo.asStateFlow()

    private val _cpuInfo = MutableStateFlow(
        CpuInfo(
            usagePercentage = 0,
            coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            clockSpeedGhz = 0.0,
            temperatureC = 0.0,
            architecture = Build.SUPPORTED_ABIS.firstOrNull() ?: "ARM64",
            loadAverage = "—"
        )
    )
    val cpuInfo: StateFlow<CpuInfo> = _cpuInfo.asStateFlow()

    private val _connectionInfo = MutableStateFlow(ConnectionInfo(0.0, 0, 0, 0.0, false))
    val connectionInfo: StateFlow<ConnectionInfo> = _connectionInfo.asStateFlow()

    private val _cacheDirectories = MutableStateFlow<List<CacheDirectoryInfo>>(emptyList())
    val cacheDirectories: StateFlow<List<CacheDirectoryInfo>> = _cacheDirectories.asStateFlow()

    private val _storageAnalyzerState = MutableStateFlow(StorageAnalyzerState())
    val storageAnalyzerState: StateFlow<StorageAnalyzerState> = _storageAnalyzerState.asStateFlow()

    private val _optimizationResult = MutableStateFlow(PerformanceOptimizationResult())
    val optimizationResult: StateFlow<PerformanceOptimizationResult> = _optimizationResult.asStateFlow()

    private val _isMeasuringNetwork = MutableStateFlow(false)
    val isMeasuringNetwork: StateFlow<Boolean> = _isMeasuringNetwork.asStateFlow()

    private val _largeFiles = MutableStateFlow<List<LargeFile>>(emptyList())
    val largeFiles: StateFlow<List<LargeFile>> = _largeFiles.asStateFlow()

    enum class AppSortType {
        SIZE, LAST_USED
    }

    var currentSortType by mutableStateOf(AppSortType.SIZE)
        private set

    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedApps: StateFlow<List<AppInfo>> = _installedApps.asStateFlow()

    private val _remoteBattery = MutableStateFlow(BatteryInfo(-1, Build.MODEL ?: "", false))
    val remoteBattery: StateFlow<BatteryInfo> = _remoteBattery.asStateFlow()

    private val _displayStats = MutableStateFlow(repository.getDisplayStats())
    val displayStats: StateFlow<DisplayStats> = _displayStats.asStateFlow()

    private val _permissionAudits = MutableStateFlow<List<PermissionAudit>>(emptyList())
    val permissionAudits: StateFlow<List<PermissionAudit>> = _permissionAudits.asStateFlow()

    private val _scanResult = MutableStateFlow(QuickScanResult())
    val scanResult: StateFlow<QuickScanResult> = _scanResult.asStateFlow()

    var selectedAppCount by mutableIntStateOf(0)
        private set

    var autoOptimizeOnBoot by mutableStateOf(prefs.getBoolean("auto_optimize_on_boot", true))
        private set

    var isDarkMode by mutableStateOf(prefs.getBoolean("dark_mode_enabled", true))
        private set

    init {
        isAppDarkMode = isDarkMode
        engagementManager.recordAppLaunch()
        try {
            ContextCompat.registerReceiver(
                getApplication(),
                batteryReceiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        } catch (_: Exception) { }
        syncPeriodicWorkSchedule(autoOptimizeOnBoot)
        refreshAllMetrics()
    }

    fun refreshAllMetrics() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val selectedPkgs = _installedApps.value.filter { it.isSelected }.map { it.packageName }.toSet()

            coroutineScope {
                val storageDef = async(Dispatchers.IO) { repository.getStorageInfo() }
                val memoryDef = async(Dispatchers.IO) { repository.getMemoryInfo() }
                val cpuDef = async(Dispatchers.IO) { repository.getCpuInfo() }
                val networkDef = async(Dispatchers.IO) { repository.getNetworkInfo() }
                val cachesDef = async { repository.getCacheDirectories() }
                val filesDef = async { repository.getLargeFiles() }
                val appsDef = async {
                    repository.getInstalledApps().map { app ->
                        app.copy(isSelected = app.packageName in selectedPkgs && isUninstallableApp(app))
                    }
                }
                val remoteDef = async(Dispatchers.IO) { repository.getRemoteBattery() }
                val auditsDef = async { repository.getPermissionAudits() }
                val hwDef = async { repository.readHardwareDiagnosticReport() }
                val batteryDef = async(Dispatchers.IO) { repository.readBatteryHealthReport() }
                val netSnapDef = async(Dispatchers.IO) { repository.readConnectivitySnapshot() }

                _storageInfo.value = storageDef.await()
                _memoryInfo.value = memoryDef.await()
                _cpuInfo.value = cpuDef.await()
                val network = networkDef.await()
                if (!_networkDiagnostic.value.hasRunTest && _connectionInfo.value.pingMs == 0) {
                    _connectionInfo.value = network
                } else if (!network.isConnected) {
                    _connectionInfo.value = network
                }
                _cacheDirectories.value = cachesDef.await()
                _largeFiles.value = filesDef.await()
                _installedApps.value = sortApps(appsDef.await(), currentSortType)
                selectedAppCount = _installedApps.value.count { it.isSelected }
                _remoteBattery.value = remoteDef.await()
                _displayStats.value = repository.getDisplayStats()
                _permissionAudits.value = auditsDef.await()

                val hwReport = hwDef.await()
                if (!_hardwareDiagnostic.value.isRunning) {
                    _hardwareDiagnostic.value = hwReport
                }
                _batteryHealth.value = batteryDef.await()

                val netSnap = netSnapDef.await()
                if (!_networkDiagnostic.value.isRunning) {
                    _networkDiagnostic.update {
                        it.copy(
                            isConnected = netSnap.isConnected,
                            isValidated = netSnap.isValidated,
                            isMetered = netSnap.isMetered,
                            transport = netSnap.transport,
                            linkDownstreamMbps = netSnap.linkDownstreamMbps,
                            linkUpstreamMbps = netSnap.linkUpstreamMbps
                        )
                    }
                }
            }
        }
    }

    fun runNetworkDiagnostic(onComplete: () -> Unit = {}) {
        networkDiagJob?.cancel()
        networkDiagJob = viewModelScope.launch {
            repository.runNetworkDiagnosticTest().collect { report ->
                _networkDiagnostic.value = report
                if (!report.isRunning && report.hasRunTest) {
                    _connectionInfo.value = ConnectionInfo(
                        downloadSpeedMbps = report.downloadBandwidthMbps,
                        pingMs = report.pingMs,
                        jitterMs = report.jitterMs,
                        packetLossPercentage = report.packetLossPct,
                        isConnected = report.isConnected
                    )
                    engagementManager.recordSuccessfulOperation()
                    onComplete()
                }
            }
        }
    }

    fun runHardwareDiagnostic(onComplete: () -> Unit = {}) {
        hardwareDiagJob?.cancel()
        hardwareDiagJob = viewModelScope.launch {
            _hardwareDiagnostic.value = _hardwareDiagnostic.value.copy(
                isRunning = true,
                scanProgress = 0.22f,
                activeCheckIndex = 0
            )
            delay(320)

            _hardwareDiagnostic.value = _hardwareDiagnostic.value.copy(
                scanProgress = 0.58f,
                activeCheckIndex = 1
            )
            delay(320)

            _hardwareDiagnostic.value = _hardwareDiagnostic.value.copy(
                scanProgress = 0.88f,
                activeCheckIndex = 2
            )
            val freshReport = repository.readHardwareDiagnosticReport()
            val freshBattery = withContext(Dispatchers.IO) { repository.readBatteryHealthReport() }
            delay(280)

            _hardwareDiagnostic.value = freshReport.copy(
                isRunning = false,
                scanProgress = 1f,
                activeCheckIndex = 3
            )
            _batteryHealth.value = freshBattery
            engagementManager.recordSuccessfulOperation()
            onComplete()
        }
    }

    fun refreshBatteryHealth(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _batteryHealth.value = withContext(Dispatchers.IO) { repository.readBatteryHealthReport() }
            onComplete()
        }
    }

    private fun sortApps(apps: List<AppInfo>, sortType: AppSortType): List<AppInfo> {
        return when (sortType) {
            AppSortType.SIZE -> apps.sortedByDescending { it.sizeBytes }
            AppSortType.LAST_USED -> apps.sortedByDescending { it.lastUsedTimestamp }
        }
    }

    fun setSortType(sortType: AppSortType) {
        currentSortType = sortType
        _installedApps.value = sortApps(_installedApps.value, sortType)
    }

    fun runNetworkPingTest() {
        if (_isMeasuringNetwork.value) return
        viewModelScope.launch {
            _isMeasuringNetwork.value = true
            val updated = repository.measureRealNetworkPing()
            _connectionInfo.value = updated
            _isMeasuringNetwork.value = false
        }
    }

    fun runPerformanceOptimizer(onComplete: (PerformanceOptimizationResult) -> Unit = {}) {
        if (_optimizationResult.value.isOptimizing) return
        viewModelScope.launch {
            _optimizationResult.value = PerformanceOptimizationResult(isOptimizing = true)
            val result = repository.optimizePerformance()
            _optimizationResult.value = result
            _memoryInfo.value = withContext(Dispatchers.IO) { repository.getMemoryInfo() }
            _storageInfo.value = withContext(Dispatchers.IO) { repository.getStorageInfo() }
            _cacheDirectories.value = repository.getCacheDirectories()
            _largeFiles.value = repository.getLargeFiles()
            engagementManager.recordSuccessfulOperation()
            onComplete(result)
        }
    }

    fun runStorageAnalyzerScan() {
        storageScanJob?.cancel()
        storageScanJob = viewModelScope.launch {
            _storageAnalyzerState.value = _storageAnalyzerState.value.copy(
                isScanning = true,
                scanProgress = 0.15f,
                scanStageIndex = 0,
                lastReclaimedBytes = 0L
            )
            delay(320)

            _storageAnalyzerState.value = _storageAnalyzerState.value.copy(
                scanProgress = 0.45f,
                scanStageIndex = 1
            )
            val scannedCaches = repository.getCacheDirectories()
            delay(360)

            _storageAnalyzerState.value = _storageAnalyzerState.value.copy(
                scanProgress = 0.8f,
                scanStageIndex = 2
            )
            val scannedLargeFiles = repository.getLargeFiles()
            val refreshedStorage = withContext(Dispatchers.IO) { repository.getStorageInfo() }
            delay(320)

            _cacheDirectories.value = scannedCaches
            _largeFiles.value = scannedLargeFiles
            _storageInfo.value = refreshedStorage

            _storageAnalyzerState.value = _storageAnalyzerState.value.copy(
                isScanning = false,
                scanProgress = 1f,
                scanStageIndex = 3,
                hasCompletedScan = true
            )
        }
    }

    fun setStorageFilter(filter: StorageFilter) {
        _storageAnalyzerState.value = _storageAnalyzerState.value.copy(selectedFilter = filter)
    }

    fun dismissReclaimedBanner() {
        _storageAnalyzerState.value = _storageAnalyzerState.value.copy(lastReclaimedBytes = 0L)
    }

    fun clearCacheDirectory(dirPath: String, onComplete: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val realDeleted = repository.clearSpecificCacheDirectory(dirPath)
            _cacheDirectories.value = repository.getCacheDirectories()
            _largeFiles.value = repository.getLargeFiles()
            _storageInfo.value = withContext(Dispatchers.IO) { repository.getStorageInfo() }
            _storageAnalyzerState.update { it.copy(lastReclaimedBytes = realDeleted) }
            if (realDeleted > 0L) {
                engagementManager.recordSuccessfulOperation()
            }
            onComplete(realDeleted)
        }
    }

    fun clearCacheAndGhostFiles(onComplete: (Long) -> Unit = {}) {
        val current = _storageInfo.value
        val dirTotal = _cacheDirectories.value.sumOf { it.sizeBytes }
        val expectedReclaimed = maxOf(current.reclaimableCacheBytes, dirTotal)

        if (_storageAnalyzerState.value.isClearingCache) return
        if (expectedReclaimed <= 0L) {
            onComplete(0L)
            return
        }

        viewModelScope.launch {
            _storageAnalyzerState.update { it.copy(isClearingCache = true) }
            val diskFreed = repository.clearAppOwnedCaches()
            delay(350)

            _cacheDirectories.value = repository.getCacheDirectories()
            _largeFiles.value = repository.getLargeFiles()
            _storageInfo.value = withContext(Dispatchers.IO) { repository.getStorageInfo() }
            _storageAnalyzerState.update {
                it.copy(
                    isClearingCache = false,
                    lastReclaimedBytes = diskFreed
                )
            }
            if (diskFreed > 0L) {
                engagementManager.recordSuccessfulOperation()
            }
            onComplete(diskFreed)
        }
    }

    fun startQuickScan() {
        quickScanJob?.cancel()
        quickScanJob = viewModelScope.launch {
            repository.runQuickScan().collect { result ->
                _scanResult.value = result
                result.connectionInfo?.let { measuredNet ->
                    _connectionInfo.value = measuredNet
                }
                if (result.phase == ScanPhase.COMPLETED) {
                    _storageInfo.value = withContext(Dispatchers.IO) { repository.getStorageInfo() }
                    _cacheDirectories.value = repository.getCacheDirectories()
                    _largeFiles.value = repository.getLargeFiles()
                    _memoryInfo.value = withContext(Dispatchers.IO) { repository.getMemoryInfo() }
                    engagementManager.recordSuccessfulOperation()
                }
            }
        }
    }

    fun resetQuickScan() {
        quickScanJob?.cancel()
        _scanResult.value = QuickScanResult()
    }

    fun isUninstallableApp(app: AppInfo): Boolean {
        return !app.isSystemApp && app.packageName != getApplication<Application>().packageName
    }

    fun toggleAppSelection(app: AppInfo, onLimitReached: () -> Unit = {}) {
        if (!isUninstallableApp(app)) return
        var hitLimit = false
        val updated = _installedApps.value.map {
            if (it.packageName == app.packageName) {
                val nextState = !it.isSelected
                if (nextState && selectedAppCount >= 5) {
                    hitLimit = true
                    it
                } else {
                    it.copy(isSelected = nextState)
                }
            } else {
                it
            }
        }
        _installedApps.value = updated
        selectedAppCount = updated.count { it.isSelected }
        if (hitLimit) {
            onLimitReached()
        }
    }

    fun hibernateApp(packageName: String) {
        repository.forceStopSettings(packageName)
        viewModelScope.launch {
            delay(400)
            _memoryInfo.value = withContext(Dispatchers.IO) { repository.getMemoryInfo() }
        }
    }

    fun getUninstallIntentsForSelected(): List<Intent> {
        val selected = _installedApps.value.filter { it.isSelected && isUninstallableApp(it) }
        val intents = selected.map { repository.uninstallAppIntent(it.packageName) }

        _installedApps.value = _installedApps.value.map { it.copy(isSelected = false) }
        selectedAppCount = 0
        return intents
    }

    fun removeLargeFile(file: LargeFile, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val deleted = repository.deleteAppOwnedFileIfPossible(file.filePath)
            _cacheDirectories.value = repository.getCacheDirectories()
            _largeFiles.value = repository.getLargeFiles()
            _storageInfo.value = withContext(Dispatchers.IO) { repository.getStorageInfo() }
            if (deleted) {
                _storageAnalyzerState.update { it.copy(lastReclaimedBytes = file.sizeBytes) }
                engagementManager.recordSuccessfulOperation()
            }
            onComplete(deleted)
        }
    }

    fun toggleAutoOptimize() {
        autoOptimizeOnBoot = !autoOptimizeOnBoot
        prefs.edit { putBoolean("auto_optimize_on_boot", autoOptimizeOnBoot) }
        syncPeriodicWorkSchedule(autoOptimizeOnBoot)
    }

    private fun syncPeriodicWorkSchedule(enabled: Boolean) {
        try {
            val wm = WorkManager.getInstance(getApplication())
            if (enabled) {
                val workRequest = PeriodicWorkRequestBuilder<OptimizationWorker>(
                    1, TimeUnit.HOURS
                ).build()
                wm.enqueueUniquePeriodicWork(
                    PERIODIC_OPT_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    workRequest
                )
            } else {
                wm.cancelUniqueWork(PERIODIC_OPT_WORK_NAME)
            }
        } catch (_: Exception) { }
    }

    fun toggleDarkMode() {
        isDarkMode = !isDarkMode
        isAppDarkMode = isDarkMode
        prefs.edit { putBoolean("dark_mode_enabled", isDarkMode) }
    }

    fun bindBillingActivity(contextOrActivity: Context) {
        billingManager.bindHostContext(contextOrActivity)
    }

    fun unbindBillingActivity(activity: Activity) {
        billingManager.unbindHostActivity(activity)
    }

    fun launchPlayDonation(contextOrActivity: Context? = null, tier: DonationTier) {
        billingManager.launchDonationPurchase(contextOrActivity, tier)
    }

    fun dismissHomeSupportBanner() {
        engagementManager.dismissHomeBanner()
    }

    fun dismissMilestonePrompt() {
        engagementManager.dismissActivePrompt()
    }

    override fun onCleared() {
        super.onCleared()
        try {
            getApplication<Application>().unregisterReceiver(batteryReceiver)
        } catch (_: Exception) { }
        billingManager.release()
    }

    companion object {
        const val PERIODIC_OPT_WORK_NAME = "system_doctor_periodic_opt"
    }
}
