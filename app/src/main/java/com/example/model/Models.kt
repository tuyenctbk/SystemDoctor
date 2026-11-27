package com.example.model

import androidx.annotation.StringRes
import com.example.R
import java.util.Locale

enum class HealthStatus {
    HEALTHY,
    WARNING,
    CRITICAL
}

enum class StorageFilter {
    ALL,
    CACHE,
    VIDEO,
    APK,
    OTHER
}

enum class ThermalState(@param:StringRes val labelRes: Int) {
    NOMINAL(R.string.thermal_nominal),
    LIGHT(R.string.thermal_light),
    MODERATE(R.string.thermal_moderate),
    SEVERE(R.string.thermal_severe),
    CRITICAL(R.string.thermal_critical),
    EMERGENCY(R.string.thermal_emergency)
}

enum class ThermalSource(@param:StringRes val labelRes: Int) {
    HARDWARE_PROPERTIES(R.string.thermal_source_hpm),
    KERNEL_ZONE(R.string.thermal_source_kernel_zone),
    KERNEL_SENSOR(R.string.thermal_source_kernel_sensor),
    DEVICE_SENSOR(R.string.thermal_source_device_sensor),
    POWER_MANAGER(R.string.thermal_source_power_manager)
}

enum class NetworkTransport(@param:StringRes val labelRes: Int) {
    ETHERNET(R.string.transport_ethernet),
    WIFI(R.string.transport_wifi),
    CELLULAR(R.string.transport_cellular),
    VPN(R.string.transport_vpn),
    OTHER(R.string.transport_network),
    OFFLINE(R.string.transport_offline)
}

enum class BatteryChargingState(@param:StringRes val labelRes: Int) {
    AC_POWER(R.string.bat_status_ac),
    CHARGING(R.string.bat_status_charging),
    FULL(R.string.bat_status_full),
    DISCHARGING(R.string.bat_status_discharging),
    NOT_CHARGING(R.string.bat_status_not_charging),
    UNKNOWN(R.string.bat_status_unknown)
}

enum class BatteryPowerSource(@param:StringRes val labelRes: Int) {
    AC_ADAPTER(R.string.bat_source_ac_adapter),
    USB(R.string.bat_source_usb),
    WIRELESS(R.string.bat_source_wireless),
    AC_MAINS(R.string.bat_source_ac_mains),
    INTERNAL_CELL(R.string.bat_source_internal_cell)
}

enum class BatteryCondition(@param:StringRes val labelRes: Int) {
    GOOD(R.string.bat_cond_good),
    OVERHEAT(R.string.bat_cond_overheat),
    DEAD(R.string.bat_cond_dead),
    OVER_VOLTAGE(R.string.bat_cond_over_voltage),
    COLD(R.string.bat_cond_cold),
    FAILURE(R.string.bat_cond_failure)
}

enum class CacheDirectoryKind(@param:StringRes val titleRes: Int) {
    INTERNAL(R.string.cache_dir_internal),
    CODE(R.string.cache_dir_code),
    EXTERNAL(R.string.cache_dir_external)
}

enum class LargeFileCategory(@param:StringRes val labelRes: Int) {
    VIDEO(R.string.file_type_video),
    APK(R.string.file_type_apk),
    OBB(R.string.file_type_obb),
    CACHE(R.string.file_type_cache),
    OTHER(R.string.file_type_other)
}

enum class PermissionCategory(@param:StringRes val labelRes: Int) {
    MICROPHONE(R.string.perm_audit_mic),
    LOCATION(R.string.perm_audit_location)
}

data class StorageAnalyzerState(
    val isScanning: Boolean = false,
    val scanProgress: Float = 0f,
    val scanStageIndex: Int = 0,
    val isClearingCache: Boolean = false,
    val lastReclaimedBytes: Long = 0L,
    val selectedFilter: StorageFilter = StorageFilter.ALL,
    val hasCompletedScan: Boolean = false
)

data class StorageInfo(
    val totalBytes: Long,
    val freeBytes: Long,
    val videoBytes: Long,
    val apkBytes: Long,
    val cacheBytes: Long,
    val ghostBytes: Long
) {
    val safeFreeBytes: Long get() = freeBytes.coerceIn(0L, totalBytes.coerceAtLeast(1L))
    val usedBytes: Long get() = (totalBytes - safeFreeBytes).coerceAtLeast(0L)
    val freePercentage: Float get() = if (totalBytes > 0) (safeFreeBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 1f
    val usedPercentage: Float get() = if (totalBytes > 0) (usedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
    val reclaimableCacheBytes: Long get() = (cacheBytes + ghostBytes).coerceAtLeast(0L)
    val healthScore: Int
        get() = ((freePercentage * 70f) + (if (reclaimableCacheBytes < 500L * 1024 * 1024) 30f else 15f))
            .toInt()
            .coerceIn(10, 100)
}

data class MemoryInfo(
    val totalBytes: Long,
    val usedBytes: Long,
    val activeProcessesCount: Int
) {
    val safeUsedBytes: Long get() = usedBytes.coerceIn(0L, totalBytes.coerceAtLeast(1L))
    val freeBytes: Long get() = (totalBytes - safeUsedBytes).coerceAtLeast(0L)
    val usedPercentage: Float get() = if (totalBytes > 0) (safeUsedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
    val activeProcessCount: Int get() = activeProcessesCount
}

data class ConnectionInfo(
    val downloadSpeedMbps: Double,
    val pingMs: Int,
    val jitterMs: Int,
    val packetLossPercentage: Double,
    val isConnected: Boolean
) {
    val packetLossPct: Double get() = packetLossPercentage

    val qualityScore: Float
        get() = when {
            !isConnected || packetLossPercentage >= 100.0 -> 0f
            pingMs > 0 -> (100f - pingMs.coerceIn(0, 90) - (packetLossPercentage.toFloat() * 0.5f)).coerceIn(10f, 100f)
            downloadSpeedMbps >= 25.0 -> 90f
            downloadSpeedMbps >= 10.0 -> 80f
            downloadSpeedMbps > 0.0 -> 70f
            else -> 60f
        }

    @get:StringRes
    val streamCapabilityRes: Int
        get() = when {
            !isConnected -> R.string.net_tier_offline
            downloadSpeedMbps >= 25.0 -> R.string.net_tier_4k_dv
            downloadSpeedMbps >= 15.0 -> R.string.net_tier_4k_uhd
            downloadSpeedMbps >= 5.0 -> R.string.net_tier_1080p
            else -> R.string.net_tier_720p
        }

    @get:StringRes
    val streamingSuggestionRes: Int
        get() = when {
            !isConnected -> R.string.net_tier_offline
            packetLossPercentage > 1.5 || pingMs > 100 || jitterMs > 20 -> R.string.net_stream_basic
            downloadSpeedMbps >= 25.0 && (pingMs == 0 || pingMs <= 35) && jitterMs <= 8 && packetLossPercentage <= 0.1 -> R.string.net_stream_optimal
            downloadSpeedMbps >= 15.0 && (pingMs == 0 || pingMs <= 55) && jitterMs <= 12 && packetLossPercentage <= 0.5 -> R.string.net_stream_excellent
            downloadSpeedMbps >= 5.0 && (pingMs == 0 || pingMs <= 85) && jitterMs <= 18 && packetLossPercentage <= 1.0 -> R.string.net_stream_good
            else -> R.string.net_stream_sufficient
        }
}

typealias NetworkInfo = ConnectionInfo
typealias RemoteInfo = BatteryInfo

data class AppInfo(
    val packageName: String,
    val appLabel: String,
    val sizeBytes: Long,
    val lastUsedTimestamp: Long,
    val isSystemApp: Boolean,
    val isSelected: Boolean = false
)

data class LargeFile(
    val filePath: String,
    val fileName: String,
    val sizeBytes: Long,
    val category: LargeFileCategory
)

data class CpuInfo(
    val usagePercentage: Int,
    val coreCount: Int,
    val clockSpeedGhz: Double,
    val temperatureC: Double,
    val architecture: String,
    val loadAverage: String
)

data class CacheDirectoryInfo(
    val directoryPath: String,
    val kind: CacheDirectoryKind,
    val sizeBytes: Long,
    val fileCount: Int,
    val isSystemCache: Boolean
)

data class PerformanceOptimizationResult(
    val isOptimizing: Boolean = false,
    val hasCompleted: Boolean = false,
    val reclaimedRamBytes: Long = 0L,
    val stoppedProcessCount: Int = 0
)

data class BatteryInfo(
    val percentage: Int,
    val deviceName: String,
    val isConnected: Boolean
) {
    val batteryPct: Int get() = percentage
    val modelName: String get() = deviceName
}

data class DisplayStats(
    val width: Int,
    val height: Int,
    val refreshRateHz: Float,
    val activeHdrFormat: String
)

data class PermissionAudit(
    val permissionName: String,
    val category: PermissionCategory,
    val grantedApps: List<AppInfo>
)

enum class ScanPhase {
    IDLE,
    STORAGE_CHECK,
    MEM_ANALYZE,
    NETWORK_PING,
    GHOST_HUNT,
    COMPLETED
}

data class QuickScanResult(
    val phase: ScanPhase = ScanPhase.IDLE,
    val progress: Float = 0f,
    val reclaimableBytes: Long = 0,
    val networkLatencyMs: Int = 0,
    val connectionInfo: ConnectionInfo? = null
)

data class HardwareDiagnosticReport(
    val isRunning: Boolean = false,
    val scanProgress: Float = 0f,
    val activeCheckIndex: Int = 0,
    val hasRunCheck: Boolean = false,
    val cpuTemperatureC: Double = 0.0,
    val cpuCoreCount: Int = 1,
    val cpuArchitecture: String = "",
    val thermalState: ThermalState = ThermalState.NOMINAL,
    val thermalSource: ThermalSource = ThermalSource.POWER_MANAGER,
    val thermalZoneTag: String = "",
    val ramTotalBytes: Long = 0L,
    val ramUsedBytes: Long = 0L,
    val ramAvailableBytes: Long = 0L,
    val ramThresholdBytes: Long = 0L,
    val isLowMemory: Boolean = false,
    val refreshRateHz: Float = 60f,
    val maxSupportedRefreshRateHz: Float = 60f,
    val supportedRefreshRates: List<Float> = listOf(60f),
    val frameBudgetMs: Float = 16.67f,
    val resolutionWidth: Int = 1920,
    val resolutionHeight: Int = 1080,
    val hdrFormat: String = "SDR",
    val overallStatus: HealthStatus = HealthStatus.HEALTHY
) {
    val ramUsedPercentage: Float
        get() = if (ramTotalBytes > 0L) (ramUsedBytes.toFloat() / ramTotalBytes).coerceIn(0f, 1f) else 0f
}

data class NetworkDiagnosticReport(
    val isRunning: Boolean = false,
    val scanProgress: Float = 0f,
    val activeStageIndex: Int = 0,
    val hasRunTest: Boolean = false,
    val isConnected: Boolean = false,
    val isValidated: Boolean = false,
    val isMetered: Boolean = false,
    val transport: NetworkTransport = NetworkTransport.OFFLINE,
    val pingMs: Int = 0,
    val minPingMs: Int = 0,
    val maxPingMs: Int = 0,
    val jitterMs: Int = 0,
    val packetLossPct: Double = 0.0,
    val downloadBandwidthMbps: Double = 0.0,
    val linkDownstreamMbps: Double = 0.0,
    val linkUpstreamMbps: Double = 0.0,
    val overallStatus: HealthStatus = HealthStatus.HEALTHY
) {
    val latencyGaugeProgress: Float
        get() = if (!isConnected || pingMs <= 0) 0f
        else (1f - (pingMs.coerceIn(0, 180) / 180f)).coerceIn(0.08f, 1f)

    val bandwidthGaugeProgress: Float
        get() = if (!isConnected || downloadBandwidthMbps <= 0.0) 0f
        else (downloadBandwidthMbps / 100.0).toFloat().coerceIn(0.06f, 1f)
}

data class BatteryHealthReport(
    val isBatteryPresent: Boolean = true,
    val chargePercent: Int = 0,
    val isCharging: Boolean = false,
    val chargingState: BatteryChargingState = BatteryChargingState.UNKNOWN,
    val powerSourceType: BatteryPowerSource = BatteryPowerSource.AC_MAINS,
    val temperatureC: Double = 0.0,
    val voltageMv: Int = 0,
    val currentMa: Int = 0,
    val condition: BatteryCondition = BatteryCondition.GOOD,
    val technology: String = "Li-ion",
    val cycleCount: Int = 0,
    val isCycleEstimated: Boolean = true,
    val estimatedDesignLifeCycles: Int = 500,
    val cycleProgressToNextPct: Int = 0,
    val overallStatus: HealthStatus = HealthStatus.HEALTHY,
    val lastUpdatedMillis: Long = 0L
) {
    val estimatedCapacityPct: Int
        get() {
            if (!isBatteryPresent) return 100
            val wearPenalty = ((cycleCount.toFloat() / estimatedDesignLifeCycles.coerceAtLeast(100)) * 20f).toInt()
            return (100 - wearPenalty).coerceIn(55, 100)
        }
}

fun formatByteSize(bytes: Long): String {
    val safeBytes = bytes.coerceAtLeast(0L)
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        safeBytes >= gb -> String.format(Locale.US, "%.2f GB", safeBytes / gb)
        safeBytes >= mb -> String.format(Locale.US, "%.1f MB", safeBytes / mb)
        safeBytes >= kb -> String.format(Locale.US, "%.0f KB", safeBytes / kb)
        else -> "$safeBytes B"
    }
}
