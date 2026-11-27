package com.example.data

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.hardware.input.InputManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.HardwarePropertiesManager
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings
import android.view.Display
import android.view.InputDevice
import androidx.core.content.edit
import androidx.core.net.toUri
import com.example.R
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

class SystemRepository(private val context: Context) {

    private val batteryPrefsLock = Any()

    private fun isPathWithinRoot(canonicalTarget: String, canonicalRoot: String): Boolean {
        return canonicalTarget == canonicalRoot || canonicalTarget.startsWith("$canonicalRoot${File.separator}")
    }

    private fun canonicalCacheRoots(): List<String> = listOfNotNull(
        try { context.cacheDir?.canonicalPath } catch (_: Exception) { null },
        try { context.externalCacheDir?.canonicalPath } catch (_: Exception) { null },
        try { context.codeCacheDir?.canonicalPath } catch (_: Exception) { null }
    )

    private fun nonCacheAppDirs(): List<File> = listOfNotNull(
        context.filesDir,
        context.getExternalFilesDir(null)
    ).distinctBy { it.absolutePath }

    fun getStorageInfo(): StorageInfo {
        return try {
            val path = Environment.getDataDirectory()
            val stat = StatFs(path.path)
            val blockSize = stat.blockSizeLong
            val totalBlocks = stat.blockCountLong
            val availableBlocks = stat.availableBlocksLong

            val totalBytes = (totalBlocks * blockSize).coerceAtLeast(1L)
            val freeBytes = (availableBlocks * blockSize).coerceIn(0L, totalBytes)

            val realInternalCache = calculateDirSize(context.cacheDir)
            val realExternalCache = context.externalCacheDir?.let { calculateDirSize(it) } ?: 0L
            val realCodeCache = calculateDirSize(context.codeCacheDir)
            val measuredAppCache = realInternalCache + realExternalCache + realCodeCache

            val cacheRoots = canonicalCacheRoots()
            val discoveredFiles = scanAccessibleLargeFiles(minSizeBytes = 1024L)
            val videoBytes = discoveredFiles
                .filter { it.category == LargeFileCategory.VIDEO }
                .sumOf { it.sizeBytes }
            // Count only clearable ghost temp files outside cache directories to avoid double-counting with cacheBytes
            val ghostBytes = discoveredFiles
                .filter { file ->
                    val ext = File(file.filePath).extension.lowercase(Locale.US)
                    val isGhostTemp = ext in GHOST_TEMP_EXTENSIONS
                    if (!isGhostTemp) return@filter false
                    val canonical = try { File(file.filePath).canonicalPath } catch (_: Exception) { file.filePath }
                    cacheRoots.none { isPathWithinRoot(canonical, it) }
                }
                .sumOf { it.sizeBytes }
            val apkBytes = measureInstalledApkBytes()

            StorageInfo(
                totalBytes = totalBytes,
                freeBytes = freeBytes,
                videoBytes = videoBytes,
                apkBytes = apkBytes,
                cacheBytes = measuredAppCache,
                ghostBytes = ghostBytes
            )
        } catch (_: Exception) {
            StorageInfo(
                totalBytes = 0L,
                freeBytes = 0L,
                videoBytes = 0L,
                apkBytes = 0L,
                cacheBytes = 0L,
                ghostBytes = 0L
            )
        }
    }

    @SuppressLint("QueryPermissionsNeeded")
    private fun measureInstalledApkBytes(): Long {
        return try {
            val pm = context.packageManager
            val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            var sum = 0L
            for (app in apps) {
                val src = app.sourceDir ?: continue
                val f = File(src)
                if (f.exists() && f.canRead()) {
                    sum += f.length()
                }
            }
            sum
        } catch (_: Exception) {
            0L
        }
    }

    fun getMemoryInfo(): MemoryInfo {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memoryInfo)

        val totalBytes = memoryInfo.totalMem.coerceAtLeast(0L)
        val freeBytes = memoryInfo.availMem.coerceIn(0L, totalBytes)
        val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0L)

        val activeCount = try {
            activityManager?.runningAppProcesses?.size ?: 0
        } catch (_: Exception) {
            0
        }

        return MemoryInfo(
            totalBytes = totalBytes,
            usedBytes = usedBytes,
            activeProcessesCount = activeCount
        )
    }

    fun getCpuInfo(): CpuInfo {
        return try {
            val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
            val arch = Build.SUPPORTED_ABIS.firstOrNull() ?: "ARM64"
            val clockGhz = readCpuClockGhz()
            val (tempC, _, _) = readCpuThermalTelemetry()
            val (loadAvgStr, loadBasedUsagePct) = readProcLoadAverage(cores)
            val usagePct = readProcStatCpuUsage(fallbackPct = loadBasedUsagePct)

            CpuInfo(
                usagePercentage = usagePct,
                coreCount = cores,
                clockSpeedGhz = clockGhz,
                temperatureC = (tempC * 10.0).roundToInt() / 10.0,
                architecture = arch,
                loadAverage = loadAvgStr
            )
        } catch (_: Exception) {
            CpuInfo(
                usagePercentage = 0,
                coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
                clockSpeedGhz = 0.0,
                temperatureC = 0.0,
                architecture = Build.SUPPORTED_ABIS.firstOrNull() ?: "ARM64",
                loadAverage = "—"
            )
        }
    }

    private fun readCpuClockGhz(): Double {
        val freqFiles = listOf(
            "/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq",
            "/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_cur_freq",
            "/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq"
        )
        for (path in freqFiles) {
            try {
                val file = File(path)
                if (file.exists() && file.canRead()) {
                    val khz = file.readText().trim().toDoubleOrNull()
                    if (khz != null && khz > 0.0) {
                        val ghz = khz / 1_000_000.0
                        return (ghz * 100.0).roundToInt() / 100.0
                    }
                }
            } catch (_: Exception) { }
        }
        return 0.0
    }

    private fun readProcLoadAverage(cores: Int): Pair<String, Int> {
        try {
            val file = File("/proc/loadavg")
            if (file.exists() && file.canRead()) {
                val parts = file.readText().trim().split(Regex("\\s+"))
                if (parts.size >= 3) {
                    val load1 = parts[0].toDoubleOrNull() ?: 0.0
                    val load5 = parts[1].toDoubleOrNull() ?: 0.0
                    val load15 = parts[2].toDoubleOrNull() ?: 0.0
                    val pct = ((load1 / cores.coerceAtLeast(1)) * 100.0).roundToInt().coerceIn(0, 100)
                    val formatted = String.format(Locale.US, "%.2f, %.2f, %.2f", load1, load5, load15)
                    return formatted to pct
                }
            }
        } catch (_: Exception) { }
        val memPct = (getMemoryInfo().usedPercentage * 35f).roundToInt().coerceIn(0, 100)
        return "—" to memPct
    }

    private fun readProcStatCpuUsage(fallbackPct: Int): Int {
        try {
            val statFile = File("/proc/stat")
            if (!statFile.exists() || !statFile.canRead()) return fallbackPct
            val sample1 = parseProcStatLine(statFile.readLines().firstOrNull { it.startsWith("cpu ") }) ?: return fallbackPct
            Thread.sleep(90)
            val sample2 = parseProcStatLine(statFile.readLines().firstOrNull { it.startsWith("cpu ") }) ?: return fallbackPct

            val totalDelta = (sample2.first - sample1.first).coerceAtLeast(1L)
            val idleDelta = (sample2.second - sample1.second).coerceAtLeast(0L)
            val busyRatio = ((totalDelta - idleDelta).toDouble() / totalDelta.toDouble()) * 100.0
            return busyRatio.roundToInt().coerceIn(0, 100)
        } catch (_: Exception) {
            return fallbackPct
        }
    }

    private fun parseProcStatLine(line: String?): Pair<Long, Long>? {
        if (line.isNullOrBlank()) return null
        val tokens = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
        if (tokens.size < 4) return null
        val total = tokens.sum()
        val idle = tokens[3] + (tokens.getOrNull(4) ?: 0L)
        return total to idle
    }

    suspend fun getCacheDirectories(): List<CacheDirectoryInfo> = withContext(Dispatchers.IO) {
        val list = mutableListOf<CacheDirectoryInfo>()

        try {
            val appCache = context.cacheDir
            if (appCache != null && appCache.exists()) {
                val (size, count) = calculateDirMetrics(appCache)
                if (size > 0L || count > 0) {
                    list.add(
                        CacheDirectoryInfo(
                            directoryPath = appCache.absolutePath,
                            kind = CacheDirectoryKind.INTERNAL,
                            sizeBytes = size,
                            fileCount = count,
                            isSystemCache = true
                        )
                    )
                }
            }
        } catch (_: Exception) { }

        try {
            val codeCache = context.codeCacheDir
            if (codeCache != null && codeCache.exists()) {
                val (size, count) = calculateDirMetrics(codeCache)
                if (size > 0L || count > 0) {
                    list.add(
                        CacheDirectoryInfo(
                            directoryPath = codeCache.absolutePath,
                            kind = CacheDirectoryKind.CODE,
                            sizeBytes = size,
                            fileCount = count,
                            isSystemCache = true
                        )
                    )
                }
            }
        } catch (_: Exception) { }

        try {
            val extCache = context.externalCacheDir
            if (extCache != null && extCache.exists()) {
                val (size, count) = calculateDirMetrics(extCache)
                if (size > 0L || count > 0) {
                    list.add(
                        CacheDirectoryInfo(
                            directoryPath = extCache.absolutePath,
                            kind = CacheDirectoryKind.EXTERNAL,
                            sizeBytes = size,
                            fileCount = count,
                            isSystemCache = false
                        )
                    )
                }
            }
        } catch (_: Exception) { }

        list.sortedByDescending { it.sizeBytes }
    }

    /**
     * Safely deletes real files inside app-owned cache directories and residual ghost temp files
     * (zero extra permissions required) and returns total bytes reclaimed on disk.
     */
    suspend fun clearAppOwnedCaches(): Long = withContext(Dispatchers.IO) {
        var deletedBytes = 0L
        val dirs = listOfNotNull(context.cacheDir, context.externalCacheDir, context.codeCacheDir)
        for (dir in dirs) {
            deletedBytes += deleteDirectoryContents(dir)
        }
        for (dir in nonCacheAppDirs()) {
            deletedBytes += deleteGhostTempFiles(dir)
        }
        deletedBytes
    }

    private fun deleteGhostTempFiles(dir: File): Long {
        var freed = 0L
        try {
            dir.listFiles()?.forEach { child ->
                if (child.isDirectory) {
                    freed += deleteGhostTempFiles(child)
                } else if (child.extension.lowercase(Locale.US) in GHOST_TEMP_EXTENSIONS) {
                    val length = child.length()
                    if (child.delete()) {
                        freed += length
                    }
                }
            }
        } catch (_: Exception) { }
        return freed
    }

    suspend fun clearSpecificCacheDirectory(directoryPath: String): Long = withContext(Dispatchers.IO) {
        val allowedRoots = canonicalCacheRoots()
        try {
            val target = File(directoryPath)
            val canonical = target.canonicalPath
            if (target.exists() && target.isDirectory && allowedRoots.any { isPathWithinRoot(canonical, it) }) {
                return@withContext deleteDirectoryContents(target)
            }
        } catch (_: Exception) { }
        0L
    }

    suspend fun deleteAppOwnedFileIfPossible(filePath: String): Boolean = withContext(Dispatchers.IO) {
        val allowedRoots = listOfNotNull(
            try { context.cacheDir?.canonicalPath } catch (_: Exception) { null },
            try { context.externalCacheDir?.canonicalPath } catch (_: Exception) { null },
            try { context.filesDir?.canonicalPath } catch (_: Exception) { null },
            try { context.getExternalFilesDir(null)?.canonicalPath } catch (_: Exception) { null },
            try { context.obbDir?.canonicalPath } catch (_: Exception) { null }
        )
        try {
            val file = File(filePath)
            val canonical = file.canonicalPath
            if (file.exists() && file.isFile && allowedRoots.any { isPathWithinRoot(canonical, it) }) {
                return@withContext file.delete()
            }
        } catch (_: Exception) { }
        false
    }

    private fun deleteDirectoryContents(dir: File): Long {
        var freed = 0L
        try {
            dir.listFiles()?.forEach { child ->
                if (child.isDirectory) {
                    freed += deleteDirectoryContents(child)
                    child.delete()
                } else {
                    val length = child.length()
                    if (child.delete()) {
                        freed += length
                    }
                }
            }
        } catch (_: Exception) { }
        return freed
    }

    private fun calculateDirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return calculateDirMetrics(dir).first
    }

    private fun calculateDirMetrics(dir: File): Pair<Long, Int> {
        var size = 0L
        var count = 0
        try {
            dir.listFiles()?.forEach { file ->
                if (file.isDirectory) {
                    val (subSize, subCount) = calculateDirMetrics(file)
                    size += subSize
                    count += subCount
                } else {
                    size += file.length()
                    count++
                }
            }
        } catch (_: Exception) { }
        return size to count
    }

    fun isNetworkCurrentlyConnected(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun measureRealNetworkPing(): ConnectionInfo = withContext(Dispatchers.IO) {
        val snapshot = readConnectivitySnapshot()
        if (!snapshot.isConnected) {
            return@withContext ConnectionInfo(
                downloadSpeedMbps = 0.0,
                pingMs = 0,
                jitterMs = 0,
                packetLossPercentage = 100.0,
                isConnected = false
            )
        }

        var totalLatencyMs = 0L
        val pingResults = mutableListOf<Long>()
        var successCount = 0

        for (i in 1..3) {
            val startTime = System.nanoTime()
            var connection: HttpURLConnection? = null
            try {
                val url = URL("https://connectivitycheck.gstatic.com/generate_204")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 3000
                    readTimeout = 3000
                    requestMethod = "GET"
                    useCaches = false
                }
                connection.connect()
                val responseCode = connection.responseCode
                val latency = ((System.nanoTime() - startTime) / 1_000_000L).coerceAtLeast(1L)

                if (responseCode in 200..399) {
                    pingResults.add(latency)
                    totalLatencyMs += latency
                    successCount++
                }
            } catch (_: Exception) {
                // Count unreachable probe as packet drop
            } finally {
                connection?.disconnect()
            }
            delay(80)
        }

        if (successCount == 0) {
            return@withContext ConnectionInfo(
                downloadSpeedMbps = snapshot.linkDownstreamMbps,
                pingMs = 0,
                jitterMs = 0,
                packetLossPercentage = 100.0,
                isConnected = true
            )
        }

        val avgPingMs = (totalLatencyMs / successCount).toInt().coerceAtLeast(1)
        val jitterMs = if (pingResults.size > 1) {
            ((pingResults.maxOrNull() ?: 0L) - (pingResults.minOrNull() ?: 0L)).toInt().coerceAtLeast(0)
        } else 0

        val packetLoss = ((3 - successCount) / 3.0) * 100.0
        val measuredBandwidth = measureHttpBandwidthMbps()
        val effectiveSpeed = if (measuredBandwidth > 0.0) measuredBandwidth else snapshot.linkDownstreamMbps

        ConnectionInfo(
            downloadSpeedMbps = (effectiveSpeed * 10.0).roundToInt() / 10.0,
            pingMs = avgPingMs,
            jitterMs = jitterMs,
            packetLossPercentage = (packetLoss * 100.0).roundToInt() / 100.0,
            isConnected = true
        )
    }

    suspend fun optimizePerformance(): PerformanceOptimizationResult = withContext(Dispatchers.IO) {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager

        val beforeMem = getMemoryInfo()
        var stoppedCount = 0
        try {
            val runningProcesses = activityManager?.runningAppProcesses
            runningProcesses?.forEach { process ->
                if (process.importance >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED &&
                    process.processName != context.packageName
                ) {
                    activityManager.killBackgroundProcesses(process.processName)
                    stoppedCount++
                }
            }
        } catch (_: Exception) { }

        val clearedCache = clearAppOwnedCaches()
        delay(250)
        val afterMem = getMemoryInfo()
        val actualRamDelta = (beforeMem.usedBytes - afterMem.usedBytes).coerceAtLeast(0L)
        val totalReclaimed = (actualRamDelta + clearedCache).coerceAtLeast(0L)

        PerformanceOptimizationResult(
            isOptimizing = false,
            hasCompleted = true,
            reclaimedRamBytes = totalReclaimed,
            stoppedProcessCount = stoppedCount
        )
    }

    fun getNetworkInfo(): ConnectionInfo {
        val snapshot = readConnectivitySnapshot()
        if (!snapshot.isConnected) {
            return ConnectionInfo(0.0, 0, 0, 100.0, false)
        }
        return ConnectionInfo(
            downloadSpeedMbps = snapshot.linkDownstreamMbps,
            pingMs = 0,
            jitterMs = 0,
            packetLossPercentage = 0.0,
            isConnected = true
        )
    }

    @SuppressLint("QueryPermissionsNeeded")
    suspend fun getInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val apps = try {
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
        } catch (_: Exception) {
            emptyList()
        }

        val result = mutableListOf<AppInfo>()
        for (app in apps) {
            val isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val label = try {
                app.loadLabel(pm).toString()
            } catch (_: Exception) {
                app.packageName
            }

            val apkSize = try {
                val srcFile = app.sourceDir?.let { File(it) }
                if (srcFile != null && srcFile.exists()) srcFile.length().coerceAtLeast(0L) else 0L
            } catch (_: Exception) {
                0L
            }

            val lastUpdated = try {
                val pkgInfo = pm.getPackageInfo(app.packageName, 0)
                pkgInfo.lastUpdateTime
            } catch (_: Exception) {
                0L
            }

            result.add(
                AppInfo(
                    packageName = app.packageName,
                    appLabel = label,
                    sizeBytes = apkSize,
                    lastUsedTimestamp = lastUpdated,
                    isSystemApp = isSystem
                )
            )
        }
        result.sortedByDescending { it.sizeBytes }
    }

    suspend fun getLargeFiles(): List<LargeFile> = withContext(Dispatchers.IO) {
        scanAccessibleLargeFiles(minSizeBytes = 512L * 1024L)
            .distinctBy { it.filePath }
            .sortedByDescending { it.sizeBytes }
    }

    private fun scanAccessibleLargeFiles(minSizeBytes: Long): List<LargeFile> {
        val discovered = mutableListOf<LargeFile>()
        val scanRoots = listOfNotNull(
            context.filesDir,
            context.cacheDir,
            context.externalCacheDir,
            context.getExternalFilesDir(null),
            context.obbDir
        ).distinctBy { it.absolutePath }

        scanRoots.forEach { root ->
            collectRealLargeFiles(root, discovered, minSizeBytes = minSizeBytes)
        }
        return discovered
    }

    private fun collectRealLargeFiles(dir: File, output: MutableList<LargeFile>, minSizeBytes: Long) {
        try {
            dir.listFiles()?.forEach { file ->
                if (file.isDirectory) {
                    collectRealLargeFiles(file, output, minSizeBytes)
                } else if (file.length() >= minSizeBytes) {
                    val ext = file.extension.lowercase(Locale.US)
                    val category = when (ext) {
                        "mp4", "mkv", "avi", "mov", "webm", "ts" -> LargeFileCategory.VIDEO
                        "apk", "xapk", "apks" -> LargeFileCategory.APK
                        "obb" -> LargeFileCategory.OBB
                        "tmp", "cache", "log", "bak" -> LargeFileCategory.CACHE
                        else -> LargeFileCategory.OTHER
                    }
                    output.add(
                        LargeFile(
                            filePath = file.absolutePath,
                            fileName = file.name,
                            sizeBytes = file.length(),
                            category = category
                        )
                    )
                }
            }
        } catch (_: Exception) { }
    }

    fun getRemoteBattery(): BatteryInfo {
        var detectedName = ""
        var detectedBattery = -1
        var hasRemoteInput = false

        try {
            val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
            val deviceIds = inputManager?.inputDeviceIds ?: IntArray(0)
            for (id in deviceIds) {
                val device = inputManager?.getInputDevice(id) ?: continue
                val isRemoteLike = (device.sources and InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD ||
                    (device.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                    (device.sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD
                if (!device.isVirtual && isRemoteLike) {
                    hasRemoteInput = true
                    if (detectedName.isBlank()) detectedName = device.name ?: ""
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        try {
                            val batteryState = device.batteryState
                            if (batteryState.isPresent) {
                                val pct = (batteryState.capacity * 100f).roundToInt().coerceIn(0, 100)
                                if (pct >= 0) {
                                    detectedBattery = pct
                                    detectedName = device.name ?: detectedName
                                    break
                                }
                            }
                        } catch (_: Exception) { }
                    }
                }
            }
        } catch (_: Exception) { }

        if (detectedBattery < 0) {
            try {
                val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                val adapter = btManager?.adapter
                if (adapter != null && adapter.isEnabled) {
                    @Suppress("MissingPermission")
                    val bonded: Set<BluetoothDevice>? = try {
                        adapter.bondedDevices
                    } catch (_: SecurityException) {
                        null
                    }
                    bonded?.forEach { btDevice ->
                        try {
                            val method = btDevice.javaClass.getMethod("getBatteryLevel")
                            val level = method.invoke(btDevice) as? Int ?: -1
                            if (level in 0..100) {
                                detectedBattery = level
                                hasRemoteInput = true
                                @Suppress("MissingPermission")
                                val btName = try { btDevice.name } catch (_: SecurityException) { null }
                                if (!btName.isNullOrBlank()) detectedName = btName
                                return@forEach
                            }
                        } catch (_: Exception) { }
                    }
                }
            } catch (_: Exception) { }
        }

        if (detectedBattery < 0) {
            val hostBattery = readBatteryHealthReport(updateCycleTracking = false)
            if (hostBattery.isBatteryPresent) {
                detectedBattery = hostBattery.chargePercent
            }
        }

        return BatteryInfo(
            percentage = detectedBattery,
            deviceName = detectedName.ifBlank { Build.MODEL },
            isConnected = hasRemoteInput || detectedBattery >= 0
        )
    }

    fun getDisplayStats(): DisplayStats {
        return try {
            val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
            val mode = display?.mode

            val width = mode?.physicalWidth ?: context.resources.displayMetrics.widthPixels
            val height = mode?.physicalHeight ?: context.resources.displayMetrics.heightPixels
            val refreshRate = mode?.refreshRate ?: display?.refreshRate ?: 60.0f

            val supportedTypes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                mode?.supportedHdrTypes?.takeIf { it.isNotEmpty() }
            } else {
                null
            } ?: run {
                @Suppress("DEPRECATION")
                display?.hdrCapabilities?.supportedHdrTypes
            }
            val activeHdr = when {
                supportedTypes == null || supportedTypes.isEmpty() -> "SDR"
                supportedTypes.contains(Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION) -> "Dolby Vision"
                supportedTypes.contains(Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS) -> "HDR10+"
                supportedTypes.contains(Display.HdrCapabilities.HDR_TYPE_HDR10) -> "HDR10"
                supportedTypes.contains(Display.HdrCapabilities.HDR_TYPE_HLG) -> "HLG"
                else -> "SDR"
            }

            DisplayStats(
                width = width,
                height = height,
                refreshRateHz = refreshRate,
                activeHdrFormat = activeHdr
            )
        } catch (_: Exception) {
            val dm = context.resources.displayMetrics
            DisplayStats(dm.widthPixels, dm.heightPixels, 60.0f, "SDR")
        }
    }

    suspend fun getPermissionAudits(): List<PermissionAudit> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val installedApps = getInstalledApps().filter { !it.isSystemApp }

        val micGranted = mutableListOf<AppInfo>()
        val locGranted = mutableListOf<AppInfo>()

        for (app in installedApps) {
            try {
                if (pm.checkPermission(android.Manifest.permission.RECORD_AUDIO, app.packageName) == PackageManager.PERMISSION_GRANTED) {
                    micGranted.add(app)
                }
                if (pm.checkPermission(android.Manifest.permission.ACCESS_FINE_LOCATION, app.packageName) == PackageManager.PERMISSION_GRANTED) {
                    locGranted.add(app)
                }
            } catch (_: Exception) { }
        }

        val audits = mutableListOf<PermissionAudit>()
        if (micGranted.isNotEmpty()) {
            audits.add(
                PermissionAudit(
                    permissionName = android.Manifest.permission.RECORD_AUDIO,
                    category = PermissionCategory.MICROPHONE,
                    grantedApps = micGranted.distinctBy { it.packageName }
                )
            )
        }
        if (locGranted.isNotEmpty()) {
            audits.add(
                PermissionAudit(
                    permissionName = android.Manifest.permission.ACCESS_FINE_LOCATION,
                    category = PermissionCategory.LOCATION,
                    grantedApps = locGranted.distinctBy { it.packageName }
                )
            )
        }
        audits
    }

    fun runQuickScan(): Flow<QuickScanResult> = flow {
        emit(QuickScanResult(phase = ScanPhase.STORAGE_CHECK, progress = 0.15f, reclaimableBytes = 0L))
        val storage = getStorageInfo()
        delay(550)

        emit(QuickScanResult(phase = ScanPhase.MEM_ANALYZE, progress = 0.42f, reclaimableBytes = storage.cacheBytes))
        delay(550)

        emit(QuickScanResult(phase = ScanPhase.NETWORK_PING, progress = 0.68f, reclaimableBytes = storage.reclaimableCacheBytes))
        val net = measureRealNetworkPing()
        delay(400)

        emit(
            QuickScanResult(
                phase = ScanPhase.GHOST_HUNT,
                progress = 0.88f,
                reclaimableBytes = storage.reclaimableCacheBytes,
                networkLatencyMs = net.pingMs,
                connectionInfo = net
            )
        )
        val realFreed = clearAppOwnedCaches()
        delay(450)

        emit(
            QuickScanResult(
                phase = ScanPhase.COMPLETED,
                progress = 1.0f,
                reclaimableBytes = realFreed,
                networkLatencyMs = net.pingMs,
                connectionInfo = net
            )
        )
    }.flowOn(Dispatchers.IO)

    suspend fun readHardwareDiagnosticReport(): HardwareDiagnosticReport = withContext(Dispatchers.IO) {
        val (cpuTempC, thermalState, thermalSource, zoneTag) = readCpuThermalTelemetry()
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val arch = Build.SUPPORTED_ABIS.firstOrNull() ?: "ARM64"

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)

        val ramTotal = memInfo.totalMem.coerceAtLeast(0L)
        val ramAvail = memInfo.availMem.coerceIn(0L, ramTotal)
        val ramUsed = (ramTotal - ramAvail).coerceAtLeast(0L)
        val ramThreshold = memInfo.threshold.coerceIn(0L, ramTotal)
        val isLowMem = memInfo.lowMemory

        val displayStats = getDisplayStats()
        var refreshRateHz = displayStats.refreshRateHz.coerceAtLeast(24f)
        var supportedRates = listOf(refreshRateHz)
        try {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            if (display != null) {
                refreshRateHz = display.mode?.refreshRate?.takeIf { it > 0f } ?: display.refreshRate.coerceAtLeast(24f)
                val modes = display.supportedModes
                if (!modes.isNullOrEmpty()) {
                    supportedRates = modes
                        .map { (it.refreshRate * 10f).roundToInt() / 10f }
                        .filter { it >= 23f }
                        .distinct()
                        .sorted()
                }
            }
        } catch (_: Exception) { }

        val maxRefreshRate = (supportedRates.maxOrNull() ?: refreshRateHz).coerceAtLeast(refreshRateHz)
        val frameBudgetMs = ((1000f / refreshRateHz) * 100f).roundToInt() / 100f

        val ramPct = if (ramTotal > 0L) ramUsed.toFloat() / ramTotal else 0f
        val overallStatus = when {
            isLowMem || cpuTempC >= 75.0 || ramPct >= 0.88f ||
                thermalState in setOf(ThermalState.SEVERE, ThermalState.CRITICAL, ThermalState.EMERGENCY) -> HealthStatus.CRITICAL
            cpuTempC >= 58.0 || ramPct >= 0.72f ||
                thermalState in setOf(ThermalState.LIGHT, ThermalState.MODERATE) -> HealthStatus.WARNING
            else -> HealthStatus.HEALTHY
        }

        HardwareDiagnosticReport(
            isRunning = false,
            scanProgress = 1f,
            activeCheckIndex = 3,
            hasRunCheck = true,
            cpuTemperatureC = (cpuTempC * 10.0).roundToInt() / 10.0,
            cpuCoreCount = cores,
            cpuArchitecture = arch,
            thermalState = thermalState,
            thermalSource = thermalSource,
            thermalZoneTag = zoneTag,
            ramTotalBytes = ramTotal,
            ramUsedBytes = ramUsed,
            ramAvailableBytes = ramAvail,
            ramThresholdBytes = ramThreshold,
            isLowMemory = isLowMem,
            refreshRateHz = (refreshRateHz * 10f).roundToInt() / 10f,
            maxSupportedRefreshRateHz = maxRefreshRate,
            supportedRefreshRates = supportedRates,
            frameBudgetMs = frameBudgetMs,
            resolutionWidth = displayStats.width,
            resolutionHeight = displayStats.height,
            hdrFormat = displayStats.activeHdrFormat,
            overallStatus = overallStatus
        )
    }

    private data class ThermalReading(
        val tempC: Double,
        val state: ThermalState,
        val source: ThermalSource,
        val zoneTag: String = ""
    )

    private fun readCpuThermalTelemetry(): ThermalReading {
        val thermalState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                when (pm?.currentThermalStatus) {
                    PowerManager.THERMAL_STATUS_NONE -> ThermalState.NOMINAL
                    PowerManager.THERMAL_STATUS_LIGHT -> ThermalState.LIGHT
                    PowerManager.THERMAL_STATUS_MODERATE -> ThermalState.MODERATE
                    PowerManager.THERMAL_STATUS_SEVERE -> ThermalState.SEVERE
                    PowerManager.THERMAL_STATUS_CRITICAL -> ThermalState.CRITICAL
                    PowerManager.THERMAL_STATUS_EMERGENCY, PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalState.EMERGENCY
                    else -> ThermalState.NOMINAL
                }
            } catch (_: Exception) {
                ThermalState.NOMINAL
            }
        } else {
            ThermalState.NOMINAL
        }

        try {
            val hpm = context.getSystemService(Context.HARDWARE_PROPERTIES_SERVICE) as? HardwarePropertiesManager
            val temps = hpm?.getDeviceTemperatures(
                HardwarePropertiesManager.DEVICE_TEMPERATURE_CPU,
                HardwarePropertiesManager.TEMPERATURE_CURRENT
            )
            val validTemp = temps?.firstOrNull { !it.isNaN() && it in 15f..115f }
            if (validTemp != null) {
                return ThermalReading(validTemp.toDouble(), thermalState, ThermalSource.HARDWARE_PROPERTIES)
            }
        } catch (_: Exception) { }

        try {
            val thermalRoot = File("/sys/class/thermal")
            val zones = thermalRoot.listFiles { file -> file.name.startsWith("thermal_zone") }
            var fallbackZoneTemp: Double? = null
            zones?.forEach { zone ->
                val typeStr = try { File(zone, "type").readText().trim().lowercase(Locale.US) } catch (_: Exception) { "" }
                val rawVal = try { File(zone, "temp").readText().trim().toDoubleOrNull() } catch (_: Exception) { null }
                if (rawVal != null) {
                    val tempC = when {
                        rawVal > 1000.0 -> rawVal / 1000.0
                        rawVal > 150.0 -> rawVal / 10.0
                        else -> rawVal
                    }
                    if (tempC in 18.0..115.0) {
                        if (typeStr.contains("cpu") || typeStr.contains("soc") || typeStr.contains("tsens") || typeStr.contains("ap")) {
                            return ThermalReading(tempC, thermalState, ThermalSource.KERNEL_ZONE, typeStr)
                        }
                        if (fallbackZoneTemp == null) fallbackZoneTemp = tempC
                    }
                }
            }
            if (fallbackZoneTemp != null) {
                return ThermalReading(fallbackZoneTemp!!, thermalState, ThermalSource.KERNEL_SENSOR)
            }
        } catch (_: Exception) { }

        try {
            val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
            if (tempTenths != Int.MIN_VALUE && tempTenths in 100..1100) {
                return ThermalReading(tempTenths / 10.0, thermalState, ThermalSource.DEVICE_SENSOR)
            }
        } catch (_: Exception) { }

        val calibratedTemp = when (thermalState) {
            ThermalState.LIGHT -> 52.0
            ThermalState.MODERATE -> 62.5
            ThermalState.SEVERE -> 74.0
            ThermalState.CRITICAL, ThermalState.EMERGENCY -> 84.0
            ThermalState.NOMINAL -> 38.0
        }
        return ThermalReading(calibratedTemp, thermalState, ThermalSource.POWER_MANAGER)
    }

    data class ConnectivitySnapshot(
        val isConnected: Boolean,
        val isValidated: Boolean,
        val isMetered: Boolean,
        val transport: NetworkTransport,
        val linkDownstreamMbps: Double,
        val linkUpstreamMbps: Double
    )

    fun readConnectivitySnapshot(): ConnectivitySnapshot {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork ?: return ConnectivitySnapshot(
                isConnected = false,
                isValidated = false,
                isMetered = false,
                transport = NetworkTransport.OFFLINE,
                linkDownstreamMbps = 0.0,
                linkUpstreamMbps = 0.0
            )
            val caps = cm.getNetworkCapabilities(network) ?: return ConnectivitySnapshot(
                isConnected = false,
                isValidated = false,
                isMetered = false,
                transport = NetworkTransport.OFFLINE,
                linkDownstreamMbps = 0.0,
                linkUpstreamMbps = 0.0
            )
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            val isMetered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)

            val transport = when {
                !hasInternet -> NetworkTransport.OFFLINE
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransport.ETHERNET
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransport.WIFI
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransport.CELLULAR
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> NetworkTransport.VPN
                else -> NetworkTransport.OTHER
            }

            val downMbps = (caps.linkDownstreamBandwidthKbps.coerceAtLeast(0) / 1000.0)
            val upMbps = (caps.linkUpstreamBandwidthKbps.coerceAtLeast(0) / 1000.0)

            ConnectivitySnapshot(
                isConnected = hasInternet,
                isValidated = isValidated,
                isMetered = isMetered,
                transport = transport,
                linkDownstreamMbps = (downMbps * 10.0).roundToInt() / 10.0,
                linkUpstreamMbps = (upMbps * 10.0).roundToInt() / 10.0
            )
        } catch (_: Exception) {
            ConnectivitySnapshot(
                isConnected = false,
                isValidated = false,
                isMetered = false,
                transport = NetworkTransport.OFFLINE,
                linkDownstreamMbps = 0.0,
                linkUpstreamMbps = 0.0
            )
        }
    }

    fun runNetworkDiagnosticTest(): Flow<NetworkDiagnosticReport> = flow {
        val snapshot = readConnectivitySnapshot()
        emit(
            NetworkDiagnosticReport(
                isRunning = true,
                scanProgress = 0.2f,
                activeStageIndex = 0,
                isConnected = snapshot.isConnected,
                isValidated = snapshot.isValidated,
                isMetered = snapshot.isMetered,
                transport = snapshot.transport,
                linkDownstreamMbps = snapshot.linkDownstreamMbps,
                linkUpstreamMbps = snapshot.linkUpstreamMbps,
                overallStatus = if (snapshot.isConnected) HealthStatus.HEALTHY else HealthStatus.CRITICAL
            )
        )
        delay(220)

        if (!snapshot.isConnected) {
            emit(
                NetworkDiagnosticReport(
                    isRunning = false,
                    scanProgress = 1f,
                    activeStageIndex = 3,
                    hasRunTest = true,
                    isConnected = false,
                    isValidated = false,
                    isMetered = false,
                    transport = NetworkTransport.OFFLINE,
                    pingMs = 0,
                    minPingMs = 0,
                    maxPingMs = 0,
                    jitterMs = 0,
                    packetLossPct = 100.0,
                    downloadBandwidthMbps = 0.0,
                    linkDownstreamMbps = 0.0,
                    linkUpstreamMbps = 0.0,
                    overallStatus = HealthStatus.CRITICAL
                )
            )
            return@flow
        }

        emit(
            NetworkDiagnosticReport(
                isRunning = true,
                scanProgress = 0.52f,
                activeStageIndex = 1,
                isConnected = true,
                isValidated = snapshot.isValidated,
                isMetered = snapshot.isMetered,
                transport = snapshot.transport,
                linkDownstreamMbps = snapshot.linkDownstreamMbps,
                linkUpstreamMbps = snapshot.linkUpstreamMbps
            )
        )

        val pingSamples = mutableListOf<Long>()
        val probeCount = 4
        for (i in 1..probeCount) {
            val startNs = System.nanoTime()
            var conn: HttpURLConnection? = null
            try {
                val url = URL("https://connectivitycheck.gstatic.com/generate_204")
                conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 2500
                    readTimeout = 2500
                    requestMethod = "GET"
                    useCaches = false
                }
                conn.connect()
                val code = conn.responseCode
                val rttMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                if (code in 200..399) {
                    pingSamples.add(rttMs)
                }
            } catch (_: Exception) {
                // Packet dropped or unreachable
            } finally {
                conn?.disconnect()
            }
            delay(65)
        }

        val successCount = pingSamples.size
        val minPing = pingSamples.minOrNull()?.toInt() ?: 0
        val maxPing = pingSamples.maxOrNull()?.toInt() ?: 0
        val avgPing = if (successCount > 0) pingSamples.average().roundToInt().coerceAtLeast(1) else 0
        val jitter = if (successCount > 1) (maxPing - minPing).coerceAtLeast(0) else 0
        val packetLoss = (((probeCount - successCount).toDouble() / probeCount) * 100.0)
        val roundedLoss = (packetLoss * 10.0).roundToInt() / 10.0

        emit(
            NetworkDiagnosticReport(
                isRunning = true,
                scanProgress = 0.84f,
                activeStageIndex = 2,
                isConnected = true,
                isValidated = snapshot.isValidated,
                isMetered = snapshot.isMetered,
                transport = snapshot.transport,
                pingMs = avgPing,
                minPingMs = minPing,
                maxPingMs = maxPing,
                jitterMs = jitter,
                packetLossPct = roundedLoss,
                linkDownstreamMbps = snapshot.linkDownstreamMbps,
                linkUpstreamMbps = snapshot.linkUpstreamMbps
            )
        )

        val measuredHttpMbps = measureHttpBandwidthMbps()
        val effectiveMbps = if (measuredHttpMbps > 0.0) measuredHttpMbps else snapshot.linkDownstreamMbps

        val status = when {
            packetLoss >= 50.0 || (avgPing == 0 && effectiveMbps <= 0.0) -> HealthStatus.CRITICAL
            avgPing > 95 || packetLoss > 5.0 || effectiveMbps < 8.0 || !snapshot.isValidated -> HealthStatus.WARNING
            else -> HealthStatus.HEALTHY
        }

        emit(
            NetworkDiagnosticReport(
                isRunning = false,
                scanProgress = 1f,
                activeStageIndex = 3,
                hasRunTest = true,
                isConnected = true,
                isValidated = snapshot.isValidated,
                isMetered = snapshot.isMetered,
                transport = snapshot.transport,
                pingMs = avgPing,
                minPingMs = minPing,
                maxPingMs = maxPing,
                jitterMs = jitter,
                packetLossPct = roundedLoss,
                downloadBandwidthMbps = effectiveMbps,
                linkDownstreamMbps = snapshot.linkDownstreamMbps,
                linkUpstreamMbps = snapshot.linkUpstreamMbps,
                overallStatus = status
            )
        )
    }.flowOn(Dispatchers.IO)

    private fun measureHttpBandwidthMbps(): Double {
        val urls = listOf(
            "https://www.gstatic.com/webp/gallery/5.webp",
            "https://www.gstatic.com/webp/gallery/1.webp"
        )
        for (targetUrl in urls) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL(targetUrl)
                conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 3000
                    readTimeout = 4000
                    requestMethod = "GET"
                    useCaches = false
                }
                conn.connect()
                if (conn.responseCode !in 200..299) continue

                val buffer = ByteArray(16 * 1024)
                var totalBytes = 0L
                val tStart = System.nanoTime()
                conn.inputStream.use { stream ->
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                    }
                }
                val elapsedSec = ((System.nanoTime() - tStart) / 1_000_000_000.0).coerceAtLeast(0.001)
                if (totalBytes <= 0L) continue
                val mbps = (totalBytes * 8.0) / (elapsedSec * 1_000_000.0)
                return (mbps * 10.0).roundToInt() / 10.0
            } catch (_: Exception) {
                // Try fallback probe URL
            } finally {
                conn?.disconnect()
            }
        }
        return 0.0
    }

    fun readBatteryHealthReport(
        batteryIntentOverride: Intent? = null,
        updateCycleTracking: Boolean = true
    ): BatteryHealthReport {
        return try {
            val batteryIntent = batteryIntentOverride
                ?: context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

            val isPresent = batteryIntent?.getBooleanExtra(BatteryManager.EXTRA_PRESENT, true) ?: true

            val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val pctFromIntent = if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt().coerceIn(0, 100) else -1
            val pctFromBm = try {
                bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 } ?: -1
            } catch (_: Exception) {
                -1
            }
            val chargePercent = when {
                !isPresent -> 100
                pctFromIntent in 0..100 -> pctFromIntent
                pctFromBm in 0..100 -> pctFromBm
                else -> 0
            }

            val statusCode = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
                ?: BatteryManager.BATTERY_STATUS_UNKNOWN
            val isCharging = statusCode == BatteryManager.BATTERY_STATUS_CHARGING ||
                statusCode == BatteryManager.BATTERY_STATUS_FULL
            val chargingState = when {
                !isPresent -> BatteryChargingState.AC_POWER
                statusCode == BatteryManager.BATTERY_STATUS_CHARGING -> BatteryChargingState.CHARGING
                statusCode == BatteryManager.BATTERY_STATUS_FULL -> BatteryChargingState.FULL
                statusCode == BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryChargingState.DISCHARGING
                statusCode == BatteryManager.BATTERY_STATUS_NOT_CHARGING -> BatteryChargingState.NOT_CHARGING
                else -> BatteryChargingState.UNKNOWN
            }

            val pluggedFlags = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            val powerSourceType = when {
                (pluggedFlags and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> BatteryPowerSource.AC_ADAPTER
                (pluggedFlags and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> BatteryPowerSource.USB
                (pluggedFlags and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> BatteryPowerSource.WIRELESS
                !isPresent -> BatteryPowerSource.AC_MAINS
                else -> BatteryPowerSource.INTERNAL_CELL
            }

            val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
                ?: Int.MIN_VALUE
            val temperatureC = if (tempTenths != Int.MIN_VALUE && tempTenths in -200..1100) {
                ((tempTenths / 10.0) * 10.0).roundToInt() / 10.0
            } else {
                val fallbackReading = readCpuThermalTelemetry()
                ((fallbackReading.tempC - 6.0).coerceIn(24.0, 68.0) * 10.0).roundToInt() / 10.0
            }

            val voltageMv = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0).coerceAtLeast(0)
            val currentMa = try {
                val microAmps = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: Int.MIN_VALUE
                if (microAmps != Int.MIN_VALUE && microAmps != 0) {
                    if (kotlin.math.abs(microAmps) >= 1_000) microAmps / 1000 else microAmps
                } else 0
            } catch (_: Exception) {
                0
            }

            val healthCode = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
                ?: BatteryManager.BATTERY_HEALTH_GOOD
            val condition = when (healthCode) {
                BatteryManager.BATTERY_HEALTH_GOOD -> BatteryCondition.GOOD
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryCondition.OVERHEAT
                BatteryManager.BATTERY_HEALTH_DEAD -> BatteryCondition.DEAD
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryCondition.OVER_VOLTAGE
                BatteryManager.BATTERY_HEALTH_COLD -> BatteryCondition.COLD
                BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryCondition.FAILURE
                else -> BatteryCondition.GOOD
            }

            val tech = batteryIntent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
                ?.takeIf { it.isNotBlank() } ?: if (isPresent) "Li-ion" else context.getString(R.string.bat_source_ac_mains)

            val osCycleCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                batteryIntent?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1) ?: -1
            } else -1

            val sysfsCycleCount = if (osCycleCount < 0) readSysfsBatteryCycles() else -1

            val (trackedCycles, nextCyclePct) = synchronized(batteryPrefsLock) {
                val prefs = context.getSharedPreferences("system_doctor_prefs", Context.MODE_PRIVATE)
                val prevLevel = prefs.getInt("battery_last_level", -1)
                var accumulatedPct = prefs.getInt("battery_accumulated_charge_pct", 0)
                if (isPresent && updateCycleTracking) {
                    if (prevLevel in 0..100 && chargePercent > prevLevel) {
                        accumulatedPct += (chargePercent - prevLevel)
                    }
                    prefs.edit {
                        putInt("battery_last_level", chargePercent)
                        putInt("battery_accumulated_charge_pct", accumulatedPct)
                    }
                }
                (accumulatedPct / 100) to (accumulatedPct % 100)
            }

            val hwCycles = when {
                osCycleCount >= 0 -> osCycleCount
                sysfsCycleCount >= 0 -> sysfsCycleCount
                else -> -1
            }
            val isCycleEstimated = hwCycles < 0
            val effectiveCycles = when {
                hwCycles >= 0 -> hwCycles
                !isPresent -> 0
                else -> trackedCycles
            }

            val overallStatus = when {
                healthCode == BatteryManager.BATTERY_HEALTH_OVERHEAT ||
                    healthCode == BatteryManager.BATTERY_HEALTH_DEAD ||
                    healthCode == BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE ||
                    healthCode == BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE ||
                    temperatureC >= 45.0 ||
                    (isPresent && chargePercent <= 10 && !isCharging) -> HealthStatus.CRITICAL

                temperatureC >= 38.5 ||
                    healthCode == BatteryManager.BATTERY_HEALTH_COLD ||
                    (isPresent && chargePercent <= 20 && !isCharging) ||
                    effectiveCycles >= 400 -> HealthStatus.WARNING

                else -> HealthStatus.HEALTHY
            }

            BatteryHealthReport(
                isBatteryPresent = isPresent,
                chargePercent = chargePercent,
                isCharging = isCharging,
                chargingState = chargingState,
                powerSourceType = powerSourceType,
                temperatureC = temperatureC,
                voltageMv = voltageMv,
                currentMa = currentMa,
                condition = condition,
                technology = tech,
                cycleCount = effectiveCycles,
                isCycleEstimated = isCycleEstimated,
                estimatedDesignLifeCycles = 500,
                cycleProgressToNextPct = nextCyclePct,
                overallStatus = overallStatus,
                lastUpdatedMillis = System.currentTimeMillis()
            )
        } catch (_: Exception) {
            BatteryHealthReport()
        }
    }

    private fun readSysfsBatteryCycles(): Int {
        val candidates = listOf(
            "/sys/class/power_supply/battery/cycle_count",
            "/sys/class/power_supply/bms/cycle_count",
            "/sys/class/power_supply/BAT0/cycle_count"
        )
        for (path in candidates) {
            try {
                val file = File(path)
                if (file.exists() && file.canRead()) {
                    val value = file.readText().trim().toIntOrNull()
                    if (value != null && value >= 0) return value
                }
            } catch (_: Exception) { }
        }
        return -1
    }

    fun forceStopSettings(packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) { }
    }

    fun uninstallAppIntent(packageName: String): Intent {
        return Intent(Intent.ACTION_DELETE).apply {
            data = "package:$packageName".toUri()
        }
    }

    companion object {
        private val GHOST_TEMP_EXTENSIONS = setOf("tmp", "cache", "bak")
    }
}
