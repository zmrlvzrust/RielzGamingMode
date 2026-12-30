package com.example.core.telemetry

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import com.example.core.shizuku.ShizukuBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs

enum class ThermalLevel(val label: String) {
    COOL("Cool"),
    NORMAL("Normal"),
    WARM("Warm"),
    HOT("Hot"),
    VERY_HOT("Very Hot"),
    CRITICAL("Critical")
}

data class CpuCoreInfo(
    val index: Int,
    val currentMhz: Int?,
    val minMhz: Int?,
    val maxMhz: Int?
)

data class TelemetrySnapshot(
    val timestampMs: Long = System.currentTimeMillis(),
    // CPU
    val cpuCoreCount: Int = Runtime.getRuntime().availableProcessors(),
    val cpuUsagePercent: Float? = null,
    val cpuUsageSource: String = "Pending",
    val cpuCores: List<CpuCoreInfo> = emptyList(),
    val cpuTempC: Float? = null,
    // GPU (non-root restricted unless sysfs or dumpsys gpu readable)
    val gpuUsagePercent: Float? = null,
    val gpuClockMhz: Int? = null,
    val gpuMemoryMb: Int? = null,
    val gpuTempC: Float? = null,
    // RAM
    val ramTotalMb: Long = 0L,
    val ramUsedMb: Long = 0L,
    val ramAvailMb: Long = 0L,
    val ramCachedMb: Long? = null,
    val ramUsagePercent: Float = 0f,
    val isLowMemory: Boolean = false,
    // Battery & Power
    val batteryPercent: Int = 0,
    val batteryTempC: Float = 0f,
    val batteryVoltageV: Float = 0f,
    val batteryCurrentMa: Float? = null,
    val batteryCurrentAvailable: Boolean = false,
    val powerWatts: Float? = null,
    val powerIsEstimated: Boolean = true,
    val isCharging: Boolean = false,
    val batteryHealthLabel: String = "Unknown",
    // Thermal
    val androidThermalStatus: Int = -1,
    val androidThermalLabel: String = "Unavailable",
    val thermalLevel: ThermalLevel = ThermalLevel.NORMAL,
    // Network
    val downloadKbps: Float = 0f,
    val uploadKbps: Float = 0f,
    val pingMs: Int? = null,
    // FPS (from Window FrameMetrics or Shizuku gfxinfo framestats when active)
    val measuredAppFps: Float? = null,
    val onePercentLowFps: Float? = null,
    val frameJankPercent: Float? = null,
    val measuredFrameLatencyMs: Float? = null,
    val fpsSourceLabel: String = "N/A"
)

data class TelemetryHistory(
    val fpsSamples: List<Float> = emptyList(),
    val cpuSamples: List<Float> = emptyList(),
    val gpuSamples: List<Float> = emptyList(),
    val ramSamples: List<Float> = emptyList(),
    val tempSamples: List<Float> = emptyList(),
    val powerSamples: List<Float> = emptyList()
)

/**
 * Collects ONLY real Android hardware metrics using BatteryManager, PowerManager Thermal API,
 * ActivityManager, TrafficStats, safe /sys nodes, and optional Shizuku /proc reads.
 * Never fabricates or mocks missing sensor values.
 */
class HardwareTelemetryMonitor(
    private val context: Context,
    private val shizukuBridge: ShizukuBridge
) {
    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager

    private val _snapshot = MutableStateFlow(TelemetrySnapshot())
    val snapshot: StateFlow<TelemetrySnapshot> = _snapshot.asStateFlow()

    private val _history = MutableStateFlow(TelemetryHistory())
    val history: StateFlow<TelemetryHistory> = _history.asStateFlow()

    private var prevCpuTotal: Long = 0L
    private var prevCpuIdle: Long = 0L
    private var prevRxBytes: Long = -1L
    private var prevTxBytes: Long = -1L
    private var prevSampleTimeMs: Long = 0L
    private var lastPingMs: Int? = null
    private var gpuDirectProbed = false
    private var cachedGpuUtilPath: String? = null
    private var cachedGpuClkPath: String? = null
    private var gpuShizukuAttempted = false
    private var gpuShizukuSupported = false
    private var lastShizukuReadyForGpu = false
    private var lastGpuProbeTimeMs: Long = 0L
    private var cachedGpuMemMb: Int? = null

    suspend fun sample(
        warmThreshold: Float = 38f,
        hotThreshold: Float = 40f,
        veryHotThreshold: Float = 43f,
        criticalThreshold: Float = 45f,
        fpsOverride: Float? = null,
        onePercentLowFps: Float? = null,
        frameJankPercent: Float? = null,
        frameLatencyMs: Float? = null,
        fpsSource: String = "In-app FrameMetrics",
        skipHeavyGpuProbe: Boolean = false
    ): TelemetrySnapshot = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()

        // 1. RAM from ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        val totalMb = memInfo.totalMem / (1024L * 1024L)
        val availMb = memInfo.availMem / (1024L * 1024L)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)
        val ramPercent = if (totalMb > 0L) (usedMb.toFloat() / totalMb.toFloat()) * 100f else 0f

        // Try reading Cached RAM from /proc/meminfo (or via Shizuku if SELinux blocks direct read)
        val cachedMb = if (skipHeavyGpuProbe) null else readCachedRamMb()

        // 2. CPU usage & per-core frequencies
        val (cpuPct, cpuSource) = readCpuUsagePercent()
        val coreCount = Runtime.getRuntime().availableProcessors()
        val cores = (0 until coreCount).map { idx ->
            CpuCoreInfo(
                index = idx,
                currentMhz = readSysInt("/sys/devices/system/cpu/cpu$idx/cpufreq/scaling_cur_freq")?.div(1000),
                minMhz = readSysInt("/sys/devices/system/cpu/cpu$idx/cpufreq/cpuinfo_min_freq")?.div(1000),
                maxMhz = readSysInt("/sys/devices/system/cpu/cpu$idx/cpufreq/cpuinfo_max_freq")?.div(1000)
            )
        }
        val cpuTemp = readCpuThermalTempC()

        // 3. GPU telemetry: MediaTek/Mali & Adreno sysfs with one-time caching + Shizuku dumpsys gpu memory fallback
        val (gpuBusy, gpuClock, gpuMemMb) = readGpuMetrics(skipHeavyShizukuProbe = skipHeavyGpuProbe)

        // 4. Battery & Power (Voltage * Current)
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 0
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val batteryTempC = tempTenths / 10f
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val voltageV = voltageMv / 1000f
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val health = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1) ?: -1
        val healthLabel = when (health) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            else -> "Unknown"
        }

        val rawCurrent = try {
            batteryManager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        } catch (_: Throwable) {
            Long.MIN_VALUE
        }
        val currentAvailable = rawCurrent != Long.MIN_VALUE && rawCurrent != 0L && abs(rawCurrent) < 50_000_000L
        val currentMa: Float? = if (currentAvailable) {
            // Android spec is µA, though some OEMs report mA. Convert heuristically.
            val absVal = abs(rawCurrent).toFloat()
            if (absVal > 20_000f) absVal / 1000f else absVal
        } else null
        val powerWatts: Float? = if (currentMa != null && voltageV > 0f) {
            voltageV * (currentMa / 1000f)
        } else null

        // 5. Thermal status API (API 29+)
        val thermalInt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                powerManager.currentThermalStatus
            } catch (_: Throwable) {
                -1
            }
        } else -1
        val thermalLabel = when (thermalInt) {
            PowerManager.THERMAL_STATUS_NONE -> "None (Normal)"
            PowerManager.THERMAL_STATUS_LIGHT -> "Light"
            PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
            PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
            PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
            PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
            PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
            else -> "API <29 / N/A"
        }
        val thermalLevel = when {
            batteryTempC >= criticalThreshold || thermalInt >= PowerManager.THERMAL_STATUS_CRITICAL -> ThermalLevel.CRITICAL
            batteryTempC >= veryHotThreshold || thermalInt == PowerManager.THERMAL_STATUS_SEVERE -> ThermalLevel.VERY_HOT
            batteryTempC >= hotThreshold || thermalInt == PowerManager.THERMAL_STATUS_MODERATE -> ThermalLevel.HOT
            batteryTempC >= warmThreshold || thermalInt == PowerManager.THERMAL_STATUS_LIGHT -> ThermalLevel.WARM
            batteryTempC < 31f && batteryTempC > 0f -> ThermalLevel.COOL
            else -> ThermalLevel.NORMAL
        }

        // 6. Network throughput from TrafficStats
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        var dlKbps = 0f
        var ulKbps = 0f
        if (prevSampleTimeMs > 0 && prevRxBytes >= 0 && prevTxBytes >= 0 &&
            rx != TrafficStats.UNSUPPORTED.toLong() && tx != TrafficStats.UNSUPPORTED.toLong()
        ) {
            val dtSec = ((now - prevSampleTimeMs).coerceAtLeast(200L)) / 1000f
            dlKbps = (((rx - prevRxBytes).coerceAtLeast(0L)) / 1024f) / dtSec
            ulKbps = (((tx - prevTxBytes).coerceAtLeast(0L)) / 1024f) / dtSec
        }
        prevRxBytes = rx
        prevTxBytes = tx
        prevSampleTimeMs = now

        val snap = TelemetrySnapshot(
            timestampMs = now,
            cpuCoreCount = coreCount,
            cpuUsagePercent = cpuPct,
            cpuUsageSource = cpuSource,
            cpuCores = cores,
            cpuTempC = cpuTemp,
            gpuUsagePercent = gpuBusy,
            gpuClockMhz = gpuClock,
            gpuMemoryMb = gpuMemMb,
            gpuTempC = null,
            ramTotalMb = totalMb,
            ramUsedMb = usedMb,
            ramAvailMb = availMb,
            ramCachedMb = cachedMb,
            ramUsagePercent = ramPercent,
            isLowMemory = memInfo.lowMemory,
            batteryPercent = batteryPct,
            batteryTempC = batteryTempC,
            batteryVoltageV = voltageV,
            batteryCurrentMa = currentMa,
            batteryCurrentAvailable = currentAvailable,
            powerWatts = powerWatts,
            powerIsEstimated = true,
            isCharging = isCharging,
            batteryHealthLabel = healthLabel,
            androidThermalStatus = thermalInt,
            androidThermalLabel = thermalLabel,
            thermalLevel = thermalLevel,
            downloadKbps = dlKbps,
            uploadKbps = ulKbps,
            pingMs = lastPingMs,
            measuredAppFps = fpsOverride,
            onePercentLowFps = onePercentLowFps,
            frameJankPercent = frameJankPercent,
            measuredFrameLatencyMs = frameLatencyMs,
            fpsSourceLabel = if (fpsOverride != null) fpsSource else "N/A (No game hook)"
        )

        _snapshot.value = snap
        val old = _history.value
        _history.value = TelemetryHistory(
            fpsSamples = fpsOverride?.let { appendBounded(old.fpsSamples, it) } ?: old.fpsSamples,
            cpuSamples = cpuPct?.let { appendBounded(old.cpuSamples, it) } ?: old.cpuSamples,
            gpuSamples = gpuBusy?.let { appendBounded(old.gpuSamples, it) } ?: old.gpuSamples,
            ramSamples = appendBounded(old.ramSamples, ramPercent),
            tempSamples = appendBounded(old.tempSamples, batteryTempC),
            powerSamples = powerWatts?.let { appendBounded(old.powerSamples, it) } ?: old.powerSamples
        )
        snap
    }

    suspend fun measureNetworkLatencyMs(): Int? = withContext(Dispatchers.IO) {
        val result = try {
            val start = System.nanoTime()
            Socket().use { socket ->
                socket.connect(InetSocketAddress("8.8.8.8", 53), 1800)
            }
            ((System.nanoTime() - start) / 1_000_000L).toInt().coerceAtLeast(1)
        } catch (_: Throwable) {
            null
        }
        lastPingMs = result
        _snapshot.value = _snapshot.value.copy(pingMs = result)
        result
    }

    private suspend fun readCachedRamMb(): Long? {
        val text = tryReadFile("/proc/meminfo")
            ?: if (shizukuBridge.status.value.isReady) shizukuBridge.readMemInfoSummary() else null
        if (text.isNullOrBlank()) return null
        val cachedKb = Regex("Cached:\\s+(\\d+)").find(text)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
        val buffersKb = Regex("Buffers:\\s+(\\d+)").find(text)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
        val total = (cachedKb + buffersKb) / 1024L
        return if (total > 0L) total else null
    }

    private suspend fun readCpuUsagePercent(): Pair<Float?, String> {
        var source = "/proc/stat"
        val statText = tryReadFile("/proc/stat") ?: run {
            if (shizukuBridge.status.value.isReady) {
                source = "Shizuku /proc/stat"
                shizukuBridge.readTopCpuStat()
            } else {
                null
            }
        }
        if (statText.isNullOrBlank()) {
            return null to "Restricted (Non-root)"
        }
        val firstLine = statText.lineSequence().firstOrNull { it.startsWith("cpu ") } ?: return null to "Unavailable"
        val parts = firstLine.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
        if (parts.size < 4) return null to "Unavailable"
        val idle = parts[3] + parts.getOrElse(4) { 0L }
        val total = parts.sum()
        if (prevCpuTotal == 0L) {
            prevCpuTotal = total
            prevCpuIdle = idle
            return null to "Sampling..."
        }
        val deltaTotal = total - prevCpuTotal
        val deltaIdle = idle - prevCpuIdle
        prevCpuTotal = total
        prevCpuIdle = idle
        if (deltaTotal <= 0L) return null to source
        val pct = (((deltaTotal - deltaIdle).toFloat() / deltaTotal.toFloat()) * 100f).coerceIn(0f, 100f)
        return pct to source
    }

    private fun readCpuThermalTempC(): Float? {
        val candidates = listOf(
            "/sys/class/thermal/thermal_zone0/temp",
            "/sys/class/thermal/thermal_zone1/temp"
        )
        for (path in candidates) {
            val v = readSysInt(path) ?: continue
            val tempC = if (v > 1000) v / 1000f else v.toFloat()
            if (tempC in 10f..115f) return tempC
        }
        return null
    }

    private suspend fun readGpuMetrics(skipHeavyShizukuProbe: Boolean = false): Triple<Float?, Int?, Int?> {
        val shizukuReady = shizukuBridge.status.value.isReady
        if (shizukuReady && !lastShizukuReadyForGpu) {
            gpuShizukuAttempted = false
        }
        lastShizukuReadyForGpu = shizukuReady

        if (!gpuDirectProbed) {
            val utilCandidates = listOf(
                "/sys/module/ged/parameters/gpu_loading",
                "/sys/class/misc/mali0/device/utilization",
                "/proc/mali/utilization",
                "/sys/kernel/gpu/gpu_busy",
                "/sys/devices/platform/13000000.mali/utilization",
                "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage"
            )
            val clkCandidates = listOf(
                "/sys/class/misc/mali0/device/clock",
                "/proc/gpufreqv2/gpufreq_status",
                "/proc/gpufreq/gpufreq_var_dump",
                "/sys/kernel/gpu/gpu_clock",
                "/sys/class/kgsl/kgsl-3d0/clock_mhz",
                "/sys/class/kgsl/kgsl-3d0/gpuclk"
            )
            cachedGpuUtilPath = utilCandidates.firstOrNull { path ->
                tryReadFile(path)?.let { parseGpuUtilValue(it) } != null
            }
            cachedGpuClkPath = clkCandidates.firstOrNull { path ->
                tryReadFile(path)?.let { parseGpuClockMhzValue(path, it) } != null
            }
            gpuDirectProbed = true
        }

        var busy = cachedGpuUtilPath?.let { path ->
            tryReadFile(path)?.let { parseGpuUtilValue(it) }
        }
        var clk = cachedGpuClkPath?.let { path ->
            tryReadFile(path)?.let { parseGpuClockMhzValue(path, it) }
        }
        var memMb: Int? = cachedGpuMemMb
        val nowMs = System.currentTimeMillis()
        val shouldQueryShizuku = !skipHeavyShizukuProbe &&
            (busy == null || clk == null) &&
            shizukuReady &&
            (!gpuShizukuAttempted || (gpuShizukuSupported && nowMs - lastGpuProbeTimeMs >= 4_000L))

        if (shouldQueryShizuku) {
            gpuShizukuAttempted = true
            lastGpuProbeTimeMs = nowMs
            val probe = shizukuBridge.readGpuProbe().orEmpty()
            var anyFound = false
            probe.lineSequence().forEach { line ->
                val idx = line.indexOf('=')
                if (idx <= 0) return@forEach
                val key = line.substring(0, idx).trim()
                val value = line.substring(idx + 1).trim()
                when (key) {
                    "UTIL" -> if (busy == null) {
                        busy = value.toFloatOrNull()?.coerceIn(0f, 100f)
                        if (busy != null) anyFound = true
                    }
                    "CLK" -> if (clk == null) {
                        clk = value.toIntOrNull()?.takeIf { it in 50..3500 }
                        if (clk != null) anyFound = true
                    }
                    "MEM_MB" -> {
                        val parsed = value.toIntOrNull()?.takeIf { it > 0 }
                        if (parsed != null) {
                            memMb = parsed
                            cachedGpuMemMb = parsed
                            anyFound = true
                        }
                    }
                }
            }
            if (anyFound) gpuShizukuSupported = true
        }

        return Triple(busy, clk, memMb)
    }

    private fun parseGpuUtilValue(raw: String): Float? {
        val direct = raw.replace("%", "").trim().toFloatOrNull()
        if (direct != null && direct in 0f..100f) return direct
        val m = Regex("(?:loading|util|busy|load)[^0-9]{0,12}(\\d{1,3})", RegexOption.IGNORE_CASE).find(raw)
        return m?.groupValues?.getOrNull(1)?.toFloatOrNull()?.takeIf { it in 0f..100f }
    }

    private fun parseGpuClockMhzValue(path: String, raw: String): Int? {
        val freqMatch = Regex("(?:cur_freq|freq)\\s*[:=]\\s*(\\d+)", RegexOption.IGNORE_CASE).find(raw)
        val rawNum = freqMatch?.groupValues?.getOrNull(1)?.toLongOrNull()
            ?: Regex("(\\d{2,10})").find(raw)?.groupValues?.getOrNull(1)?.toLongOrNull()
            ?: return null
        return when {
            path.endsWith("clock_mhz") -> rawNum.toInt()
            rawNum > 10_000_000L -> (rawNum / 1_000_000L).toInt()
            rawNum > 10_000L -> (rawNum / 1_000L).toInt()
            else -> rawNum.toInt()
        }.takeIf { it in 50..3500 }
    }

    private fun readSysInt(path: String): Int? = tryReadFile(path)?.trim()?.toIntOrNull()

    private fun tryReadFile(path: String): String? = try {
        val f = File(path)
        if (f.exists() && f.canRead()) f.readText() else null
    } catch (_: Throwable) {
        null
    }

    private fun appendBounded(list: List<Float>, value: Float, maxSize: Int = 36): List<Float> {
        val next = list + value
        return if (next.size > maxSize) next.takeLast(maxSize) else next
    }
}
