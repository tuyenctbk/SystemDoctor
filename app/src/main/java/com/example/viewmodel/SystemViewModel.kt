package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private var quickScanJob: Job? = null
    private var storageScanJob: Job? = null
    private var hardwareDiagJob: Job? = null
    private var networkDiagJob: Job? = null

    val billingState: StateFlow<BillingUiState> = billingManager.uiState
    val billingEvents: SharedFlow<BillingFeedbackEvent> = billingManager.events
    val donationEngagement: StateFlow<DonationEngagementState> = engagementManager.state

    private val _hardwareDiagnostic = MutableStateFlow(HardwareDiagnosticReport())
    val hardwareDiagnostic: StateFlow<HardwareDiagnosticReport> = _hardwareDiagnostic.asStateFlow()

    private val _batteryHealth = MutableStateFlow(repository.readBatteryHealthReport())
    val batteryHealth: StateFlow<BatteryHealthReport> = _batteryHealth.asStateFlow()

    private val _networkDiagnostic = MutableStateFlow(NetworkDiagnosticReport())
    val networkDiagnostic: StateFlow<NetworkDiagnosticReport> = _networkDiagnostic.asStateFlow()

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            _batteryHealth.value = repository.readBatteryHealthReport(intent)
        }
    }

    private val _storageInfo = MutableStateFlow(repository.getStorageInfo())
    val storageInfo: StateFlow<StorageInfo> = _storageInfo.asStateFlow()

    private val _memoryInfo = MutableStateFlow(repository.getMemoryInfo())
    val memoryInfo: StateFlow<MemoryInfo> = _memoryInfo.asStateFlow()

    private val _cpuInfo = MutableStateFlow(repository.getCpuInfo())
    val cpuInfo: StateFlow<CpuInfo> = _cpuInfo.asStateFlow()

    private val _connectionInfo = MutableStateFlow(repository.getNetworkInfo())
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

    private val _remoteBattery = MutableStateFlow(repository.getRemoteBattery())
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
        viewModelScope.launch {
            val selectedPkgs = _installedApps.value.filter { it.isSelected }.map { it.packageName }.toSet()

            val storage = withContext(Dispatchers.IO) { repository.getStorageInfo() }
            val memory = withContext(Dispatchers.IO) { repository.getMemoryInfo() }
            val cpu = withContext(Dispatchers.IO) { repository.getCpuInfo() }
            val network = withContext(Dispatchers.IO) { repository.getNetworkInfo() }
            val caches = repository.getCacheDirectories()
            val files = repository.getLargeFiles()
            val apps = repository.getInstalledApps().map { app ->
                app.copy(isSelected = app.packageName in selectedPkgs)
            }
            val remote = withContext(Dispatchers.IO) { repository.getRemoteBattery() }
            val display = repository.getDisplayStats()
            val audits = repository.getPermissionAudits()
            val hwReport = repository.readHardwareDiagnosticReport()
            val batteryReport = repository.readBatteryHealthReport()
            val netSnap = withContext(Dispatchers.IO) { repository.readConnectivitySnapshot() }

            _storageInfo.value = storage
            _memoryInfo.value = memory
            _cpuInfo.value = cpu
            if (!_networkDiagnostic.value.hasRunTest) {
                _connectionInfo.value = network
            }
            _cacheDirectories.value = caches
            _largeFiles.value = files
            _installedApps.value = sortApps(apps, currentSortType)
            selectedAppCount = _installedApps.value.count { it.isSelected }
            _remoteBattery.value = remote
            _displayStats.value = display
            _permissionAudits.value = audits
            _hardwareDiagnostic.value = hwReport
            _batteryHealth.value = batteryReport
            _networkDiagnostic.value = _networkDiagnostic.value.copy(
                isConnected = netSnap.isConnected,
                isValidated = netSnap.isValidated,
                isMetered = netSnap.isMetered,
                transport = netSnap.transport,
                linkDownstreamMbps = netSnap.linkDownstreamMbps,
                linkUpstreamMbps = netSnap.linkUpstreamMbps
            )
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
            val freshBattery = repository.readBatteryHealthReport()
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

    fun refreshBatteryHealth() {
        _batteryHealth.value = repository.readBatteryHealthReport()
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

    fun runPerformanceOptimizer() {
        if (_optimizationResult.value.isOptimizing) return
        viewModelScope.launch {
            _optimizationResult.value = PerformanceOptimizationResult(isOptimizing = true)
            val result = repository.optimizePerformance()
            _optimizationResult.value = result
            _memoryInfo.value = withContext(Dispatchers.IO) { repository.getMemoryInfo() }
            _storageInfo.value = withContext(Dispatchers.IO) { repository.getStorageInfo() }
            _cacheDirectories.value = repository.getCacheDirectories()
            engagementManager.recordSuccessfulOperation()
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

    fun clearCacheDirectory(dirPath: String) {
        viewModelScope.launch {
            val realDeleted = repository.clearSpecificCacheDirectory(dirPath)
            _cacheDirectories.value = repository.getCacheDirectories()
            _largeFiles.value = repository.getLargeFiles()
            _storageInfo.value = withContext(Dispatchers.IO) { repository.getStorageInfo() }
            _storageAnalyzerState.value = _storageAnalyzerState.value.copy(
                lastReclaimedBytes = realDeleted
            )
            if (realDeleted > 0L) {
                engagementManager.recordSuccessfulOperation()
            }
        }
    }

    fun clearCacheAndGhostFiles(): Long {
        val current = _storageInfo.value
        val dirTotal = _cacheDirectories.value.sumOf { it.sizeBytes }
        val expectedReclaimed = maxOf(current.cacheBytes, dirTotal)

        if (_storageAnalyzerState.value.isClearingCache || expectedReclaimed <= 0L) {
            return 0L
        }

        viewModelScope.launch {
            _storageAnalyzerState.value = _storageAnalyzerState.value.copy(isClearingCache = true)
            val diskFreed = repository.clearAppOwnedCaches()
            delay(350)

            _cacheDirectories.value = repository.getCacheDirectories()
            _largeFiles.value = repository.getLargeFiles()
            _storageInfo.value = withContext(Dispatchers.IO) { repository.getStorageInfo() }
            _storageAnalyzerState.value = _storageAnalyzerState.value.copy(
                isClearingCache = false,
                lastReclaimedBytes = diskFreed
            )
            if (diskFreed > 0L) {
                engagementManager.recordSuccessfulOperation()
            }
        }
        return expectedReclaimed
    }

    fun startQuickScan() {
        quickScanJob?.cancel()
        quickScanJob = viewModelScope.launch {
            repository.runQuickScan().collect { result ->
                _scanResult.value = result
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

    fun toggleAppSelection(app: AppInfo) {
        val updated = _installedApps.value.map {
            if (it.packageName == app.packageName) {
                val nextState = !it.isSelected
                if (nextState && selectedAppCount >= 5) {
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
    }

    fun hibernateApp(packageName: String) {
        repository.forceStopSettings(packageName)
        viewModelScope.launch {
            delay(400)
            _memoryInfo.value = withContext(Dispatchers.IO) { repository.getMemoryInfo() }
        }
    }

    fun getUninstallIntentsForSelected(): List<Intent> {
        val selected = _installedApps.value.filter { it.isSelected }
        val intents = selected.map { repository.uninstallAppIntent(it.packageName) }

        _installedApps.value = _installedApps.value.map { it.copy(isSelected = false) }
        selectedAppCount = 0
        return intents
    }

    fun removeLargeFile(file: LargeFile) {
        viewModelScope.launch {
            val deleted = repository.deleteAppOwnedFileIfPossible(file.filePath)
            _largeFiles.value = repository.getLargeFiles()
            _storageInfo.value = withContext(Dispatchers.IO) { repository.getStorageInfo() }
            if (deleted) {
                _storageAnalyzerState.value = _storageAnalyzerState.value.copy(
                    lastReclaimedBytes = file.sizeBytes
                )
            }
        }
    }

    fun toggleAutoOptimize() {
        autoOptimizeOnBoot = !autoOptimizeOnBoot
        prefs.edit().putBoolean("auto_optimize_on_boot", autoOptimizeOnBoot).apply()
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
        prefs.edit().putBoolean("dark_mode_enabled", isDarkMode).apply()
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
