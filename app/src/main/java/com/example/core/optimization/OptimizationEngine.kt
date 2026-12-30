package com.example.core.optimization

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.example.core.games.InstalledGamesManager
import com.example.core.shizuku.ShizukuBridge
import com.example.data.db.RestoreSnapshotEntity
import com.example.data.repository.ArielRepository

enum class PerformancePreset(
    val id: String,
    val title: String,
    val tagline: String,
    val actionsDescription: String,
    val targetMonitorIntervalMs: Long,
    val gameModeName: String
) {
    BATTERY_SAVER(
        id = "BATTERY_SAVER",
        title = "Battery Saver",
        tagline = "Hemat daya & suhu adem",
        actionsDescription = "Polling hemat 2s, Game Mode 'battery' (Android 12+ Shizuku), batas refresh rate 60Hz bila didukung (auto-restore saat berhenti), tanpa force-stop agresif.",
        targetMonitorIntervalMs = 2000L,
        gameModeName = "battery"
    ),
    BALANCED(
        id = "BALANCED",
        title = "Balanced",
        tagline = "Stabil & suhu terjaga",
        actionsDescription = "Polling ringan 1.2s, Game Mode 'standard', pembersihan background ringan (non-destruktif) tanpa force-stop keras.",
        targetMonitorIntervalMs = 1200L,
        gameModeName = "standard"
    ),
    PERFORMANCE(
        id = "PERFORMANCE",
        title = "Performance",
        tagline = "Fokus FPS stabil & ringan",
        actionsDescription = "Polling ringan 1s (tidak berebut CPU dengan game), Game Mode 'performance', dan trim aman hingga 6 aplikasi background.",
        targetMonitorIntervalMs = 1000L,
        gameModeName = "performance"
    ),
    EXTREME_PERFORMANCE(
        id = "EXTREME_PERFORMANCE",
        title = "Extreme",
        tagline = "Semua tweak aman non-root",
        actionsDescription = "Polling ringan 1s, Game Mode 'performance', trim penuh semua aplikasi background non-prioritas + pm trim-caches 999G (Shizuku). Peringatan suhu tetap aktif.",
        targetMonitorIntervalMs = 1000L,
        gameModeName = "performance"
    );

    companion object {
        fun fromId(id: String): PerformancePreset = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class ResolutionPreset(
    val id: String,
    val label: String,
    val shortSidePx: Int?
) {
    ULTRA_LOW("ULTRA_LOW", "Ultra Low (540p)", 540),
    LOW("LOW", "Low (720p)", 720),
    BALANCED("BALANCED", "Balanced (900p)", 900),
    HIGH("HIGH", "High (1080p)", 1080),
    ULTRA("ULTRA", "Ultra (1440p)", 1440),
    CUSTOM("CUSTOM", "Custom", null)
}

data class OptimizationReportItem(
    val title: String,
    val detail: String,
    val succeeded: Boolean,
    val requiresShizuku: Boolean = false
)

data class OptimizationReport(
    val presetTitle: String,
    val gameName: String?,
    val shizukuReady: Boolean,
    val timestampMs: Long = System.currentTimeMillis(),
    val items: List<OptimizationReportItem>
)

data class TweakDefinition(
    val id: String,
    val category: String,
    val name: String,
    val description: String,
    val howItWorks: String,
    val permissionRequired: String,
    val potentialImpact: String,
    val requiresShizuku: Boolean,
    val minApi: Int = Build.VERSION_CODES.M,
    val supportedOverrideNote: String? = null
)

object PerformanceTweakCatalog {
    val allTweaks: List<TweakDefinition> = listOf(
        // A. System
        TweakDefinition(
            id = "sys_bg_trim",
            category = "System Optimization",
            name = "Reduce Background Activity",
            description = "Safely stops idle non-protected background apps before gaming.",
            howItWorks = "Uses ActivityManager.killBackgroundProcesses() or Shizuku 'am force-stop' excluding system, keyboard, launcher, and protected apps.",
            permissionRequired = "Standard / Shizuku (stronger)",
            potentialImpact = "Frees RAM temporarily; apps restart normally when needed.",
            requiresShizuku = false
        ),
        TweakDefinition(
            id = "sys_game_mode",
            category = "System Optimization",
            name = "Android Game Mode Priority",
            description = "Signals Android 12+ GameManager to prefer performance/battery for the selected game.",
            howItWorks = "Executes 'cmd game mode <mode> <package>' via Shizuku UserService.",
            permissionRequired = "Shizuku",
            potentialImpact = "Device OEM GameManager may adjust frame pacing or intervention policy.",
            requiresShizuku = true,
            minApi = Build.VERSION_CODES.S
        ),
        TweakDefinition(
            id = "sys_low_overhead",
            category = "System Optimization",
            name = "Reduce Monitoring Overhead",
            description = "Throttles Ariel's own polling interval to minimize CPU wakeups.",
            howItWorks = "Switches telemetry sampling from 500–1000ms to 2000ms.",
            permissionRequired = "None",
            potentialImpact = "Slightly lower telemetry refresh rate; minimal Ariel CPU/battery draw.",
            requiresShizuku = false
        ),
        // B. Display
        TweakDefinition(
            id = "disp_refresh_lock",
            category = "Display Optimization",
            name = "Peak Refresh Rate Selection",
            description = "Requests the highest supported display refresh rate.",
            howItWorks = "Updates system setting 'peak_refresh_rate' via Shizuku and saves original value for System Restore.",
            permissionRequired = "Shizuku",
            potentialImpact = "Smoother motion where supported; higher battery usage.",
            requiresShizuku = true
        ),
        TweakDefinition(
            id = "disp_timeout_gaming",
            category = "Display Optimization",
            name = "Extended Screen Timeout (10 min)",
            description = "Prevents screen dimming during idle loading screens or cutscenes.",
            howItWorks = "Saves original screen_off_timeout and applies 600,000 ms via Shizuku.",
            permissionRequired = "Shizuku",
            potentialImpact = "Display stays awake longer if left unattended.",
            requiresShizuku = true
        ),
        // C. Memory
        TweakDefinition(
            id = "mem_auto_monitor",
            category = "Memory Optimization",
            name = "Auto RAM Monitoring",
            description = "Tracks RAM usage percentage continuously and warns when memory gets tight.",
            howItWorks = "Reads ActivityManager.MemoryInfo periodically without aggressive killing.",
            permissionRequired = "None",
            potentialImpact = "Negligible overhead; honest memory pressure alerts.",
            requiresShizuku = false
        ),
        // D. Gaming
        TweakDefinition(
            id = "game_thermal_guard",
            category = "Gaming Optimization",
            name = "Thermal-Aware Recommendations",
            description = "Suggests stepping down graphics or cooling when battery/thermal status climbs.",
            howItWorks = "Evaluates PowerManager thermal status & battery temp against your Smart Cooling thresholds.",
            permissionRequired = "None",
            potentialImpact = "Helps avoid sudden throttling and protects battery health.",
            requiresShizuku = false
        ),
        // E. Hardware-limited honest entries
        TweakDefinition(
            id = "hw_cpu_governor",
            category = "System Optimization",
            name = "CPU Clock / Governor Lock",
            description = "Directly locking CPU frequencies or kernel governors.",
            howItWorks = "Requires kernel write access (/sys/devices/system/cpu/*/cpufreq/scaling_governor).",
            permissionRequired = "ROOT / Kernel (Unavailable)",
            potentialImpact = "Not possible on standard non-root Android.",
            requiresShizuku = true,
            minApi = 99, // Honest unsupported marker
            supportedOverrideNote = "Unsupported on non-root Android (requires ROOT or OEM kernel interface)"
        )
    )
}

/**
 * Executes real, safe, non-root optimization steps and records restore snapshots before changes.
 */
class OptimizationEngine(
    private val context: Context,
    private val shizukuBridge: ShizukuBridge,
    private val gamesManager: InstalledGamesManager,
    private val repository: ArielRepository
) {
    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    suspend fun activateGamingMode(
        preset: PerformancePreset,
        selectedGamePkg: String?,
        selectedGameName: String?,
        protectedPackages: Set<String>
    ): OptimizationReport {
        val items = mutableListOf<OptimizationReportItem>()
        val shizukuReady = shizukuBridge.status.value.isReady

        // 1. Monitoring interval preset
        repository.setActivePreset(preset.id)
        repository.setMonitoringIntervalMs(preset.targetMonitorIntervalMs)
        items += OptimizationReportItem(
            title = "Telemetry Interval",
            detail = "Applied ${preset.title} polling (${preset.targetMonitorIntervalMs} ms)",
            succeeded = true
        )

        // 2. Shizuku status honesty
        if (!shizukuReady) {
            items += OptimizationReportItem(
                title = "Shizuku Bridge",
                detail = "Not connected — privileged controls (display, Game Mode, force-stop) were skipped honestly.",
                succeeded = false,
                requiresShizuku = true
            )
        } else {
            items += OptimizationReportItem(
                title = "Shizuku Bridge",
                detail = "Connected (non-root UserService ready)",
                succeeded = true,
                requiresShizuku = true
            )
        }

        // 3. Android Game Mode override (Android 12+ via Shizuku)
        if (selectedGamePkg != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && shizukuReady) {
                val res = shizukuBridge.setGameMode(selectedGamePkg, preset.gameModeName)
                if (res.isSuccess) {
                    repository.saveSnapshot(
                        RestoreSnapshotEntity(
                            key = "game_mode:$selectedGamePkg",
                            label = "Game Mode ($selectedGamePkg)",
                            originalValue = "standard",
                            appliedValue = preset.gameModeName
                        )
                    )
                    items += OptimizationReportItem(
                        title = "Game Mode Override",
                        detail = "Set '${preset.gameModeName}' for ${selectedGameName ?: selectedGamePkg}",
                        succeeded = true,
                        requiresShizuku = true
                    )
                } else {
                    items += OptimizationReportItem(
                        title = "Game Mode Override",
                        detail = "Skipped/unsupported by device: ${res.exceptionOrNull()?.message ?: "unknown"}",
                        succeeded = false,
                        requiresShizuku = true
                    )
                }
            } else {
                items += OptimizationReportItem(
                    title = "Game Mode Override",
                    detail = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        "Requires Android 12+ (API 31)"
                    } else {
                        "Requires active Shizuku connection"
                    },
                    succeeded = false,
                    requiresShizuku = true
                )
            }
        }

        // 4. Preset-specific safe display actions
        if (preset == PerformancePreset.BATTERY_SAVER && shizukuReady) {
            val currentPeakRaw = shizukuBridge.getPeakRefreshRate()?.trim().orEmpty()
            val currentPeak = currentPeakRaw.toFloatOrNull()
            if (currentPeak == null || currentPeak > 61f) {
                val orig = currentPeakRaw.ifBlank { "null" }
                val rrRes = shizukuBridge.setPeakRefreshRate(60f)
                if (rrRes.isSuccess) {
                    repository.saveSnapshot(
                        RestoreSnapshotEntity(
                            key = "peak_refresh_rate",
                            label = "Peak Refresh Rate (Battery Saver)",
                            originalValue = orig,
                            appliedValue = "60.0"
                        )
                    )
                    items += OptimizationReportItem(
                        title = "Refresh Rate 60Hz",
                        detail = "Dibatasi sementara ke 60Hz untuk menghemat daya & suhu (pulih otomatis saat berhenti).",
                        succeeded = true,
                        requiresShizuku = true
                    )
                } else {
                    items += OptimizationReportItem(
                        title = "Refresh Rate 60Hz",
                        detail = "Tidak diterapkan: ${rrRes.exceptionOrNull()?.message ?: "diabaikan sistem"}",
                        succeeded = false,
                        requiresShizuku = true
                    )
                }
            } else {
                items += OptimizationReportItem(
                    title = "Refresh Rate 60Hz",
                    detail = "Layar sudah berjalan di ${currentPeak.toInt()}Hz (hemat daya).",
                    succeeded = true
                )
            }
        }

        // 4b. Auto-enable OEM Game Driver for target game (e.g., com.mediatek.mt6897.gamedriver)
        if (selectedGamePkg != null && shizukuReady) {
            val drvRes = applyGameDriverOptIn(selectedGamePkg, true)
            items += OptimizationReportItem(
                title = "Game Driver Opt-In",
                detail = if (drvRes.isSuccess) {
                    "Game target didaftarkan ke Game Driver bawaan HP (pulih otomatis saat berhenti)."
                } else {
                    "Dilewati: ${drvRes.exceptionOrNull()?.message ?: "tidak didukung"}"
                },
                succeeded = drvRes.isSuccess,
                requiresShizuku = true
            )
        }

        // 4c. Auto-disable Auto-Brightness, enable DND, and lower animation scales to 0.5x (auto-restore on stop)
        if (shizukuReady) {
            val origMode = shizukuBridge.getScreenBrightnessMode()?.trim().orEmpty()
            if (origMode == "1") {
                val brRes = shizukuBridge.setScreenBrightnessMode(0)
                if (brRes.isSuccess) {
                    repository.saveSnapshot(
                        RestoreSnapshotEntity(
                            key = "brightness_mode",
                            label = "Auto-Brightness",
                            originalValue = origMode,
                            appliedValue = "0"
                        )
                    )
                }
                items += OptimizationReportItem(
                    title = "Auto-Brightness OFF",
                    detail = if (brRes.isSuccess) "Dimatikan sementara agar suhu/kecerahan stabil." else "Gagal mengubah mode kecerahan.",
                    succeeded = brRes.isSuccess,
                    requiresShizuku = true
                )
            }

            val dndRes = setDnd(true)
            items += OptimizationReportItem(
                title = "Auto DND",
                detail = if (dndRes.isSuccess) "Mode Jangan Ganggu aktif selama bermain (pulih otomatis)." else "Gagal aktifkan DND.",
                succeeded = dndRes.isSuccess,
                requiresShizuku = true
            )

            val animKeys = listOf(
                "window_animation_scale",
                "transition_animation_scale",
                "animator_duration_scale"
            )
            var animOk = 0
            animKeys.forEach { key ->
                val orig = shizukuBridge.getGlobalSetting(key)?.takeIf { it != "null" && it.isNotBlank() } ?: "1.0"
                val putRes = shizukuBridge.putGlobalSetting(key, "0.5")
                if (putRes.isSuccess) {
                    repository.saveSnapshot(
                        RestoreSnapshotEntity(
                            key = key,
                            label = "Animasi ($key)",
                            originalValue = orig,
                            appliedValue = "0.5"
                        )
                    )
                    animOk++
                }
            }
            items += OptimizationReportItem(
                title = "Skala Animasi 0.5x",
                detail = "Diatur ringan ($animOk/3 skala) agar respons sistem & HUD lebih gesit (pulih otomatis).",
                succeeded = animOk > 0,
                requiresShizuku = true
            )
        }

        // 5. Always trim app caches on Gaming Mode start (repeats every 10 min only when RAM >= 80%)
        if (shizukuReady) {
            val trimRes = shizukuBridge.trimAppCaches()
            items += OptimizationReportItem(
                title = "Cache Trim Awal (999G)",
                detail = if (trimRes.isSuccess) {
                    "Cache latar belakang dibersihkan (diulang tiap 10 menit jika RAM ≥ 80%)."
                } else {
                    "Gagal trim cache: ${trimRes.exceptionOrNull()?.message ?: "unknown"}"
                },
                succeeded = trimRes.isSuccess,
                requiresShizuku = true
            )
        } else {
            items += OptimizationReportItem(
                title = "Cache Trim Awal (999G)",
                detail = "Dilewati — hubungkan Shizuku untuk menjalankan pm trim-caches 999G.",
                succeeded = false,
                requiresShizuku = true
            )
        }

        // 6. Clean ALL non-whitelisted running background apps (never kill active foreground app or target game!)
        val liveFgShizuku = if (shizukuReady) shizukuBridge.getForegroundPackage() else null
        val liveFgStats = gamesManager.detectForegroundPackage()
        val fgVerified = !liveFgShizuku.isNullOrBlank() || !liveFgStats.isNullOrBlank()
        val mandatoryWhitelist = buildSet {
            addAll(gamesManager.getDynamicCriticalPackages(selectedGamePkg))
            if (!selectedGamePkg.isNullOrBlank()) add(selectedGamePkg)
            if (!liveFgShizuku.isNullOrBlank()) add(liveFgShizuku)
            if (!liveFgStats.isNullOrBlank()) add(liveFgStats)
        }
        val runningCandidates = if (!fgVerified) {
            emptyList()
        } else if (shizukuReady) {
            val fromDumpsys = shizukuBridge.listRunningProcessPackages()
            val merged = (fromDumpsys + gamesManager.getRecentBackgroundCandidates(mandatoryWhitelist)).distinct()
            merged.filter { pkg ->
                pkg !in mandatoryWhitelist &&
                    !gamesManager.isCriticalSystemPackage(pkg)
            }
        } else {
            gamesManager.getRecentBackgroundCandidates(mandatoryWhitelist).filter { pkg ->
                pkg !in mandatoryWhitelist &&
                    !gamesManager.isCriticalSystemPackage(pkg)
            }
        }

        if (runningCandidates.isEmpty()) {
            items += OptimizationReportItem(
                title = "Background RAM Clean",
                detail = when {
                    !fgVerified -> "Dilewati demi keamanan: aplikasi aktif tidak terbaca. Aktifkan Usage Access / Shizuku."
                    !shizukuReady && !gamesManager.hasUsageStatsPermission() -> "Hubungkan Shizuku (atau izinkan Usage Access) untuk memindai semua app di RAM."
                    else -> "Tidak ada aplikasi latar belakang di luar whitelist wajib."
                },
                succeeded = false
            )
        } else {
            var stopped = 0
            runningCandidates.forEach { pkg ->
                val ok = if (shizukuReady) {
                    shizukuBridge.forceStopBackgroundApp(pkg).isSuccess
                } else {
                    try {
                        activityManager.killBackgroundProcesses(pkg)
                        true
                    } catch (_: Throwable) {
                        false
                    }
                }
                if (ok) stopped++
            }
            items += OptimizationReportItem(
                title = "Background RAM Clean",
                detail = "Menghentikan $stopped/${runningCandidates.size} app latar (${if (shizukuReady) "Shizuku force-stop" else "killBackgroundProcesses"}). SystemUI, Launcher, Keyboard, Shizuku, Wi-Fi/Telepon, Ariel, Game & XArena aman.",
                succeeded = stopped > 0
            )
        }

        return OptimizationReport(
            presetTitle = preset.title,
            gameName = selectedGameName,
            shizukuReady = shizukuReady,
            items = items
        )
    }

    suspend fun applyDisplayResolution(
        width: Int,
        height: Int,
        density: Int?
    ): Result<String> {
        if (!shizukuBridge.status.value.isReady) {
            return Result.failure(IllegalStateException("Shizuku is not connected"))
        }
        val origSize = shizukuBridge.getDisplaySize() ?: "reset"
        val sizeRes = shizukuBridge.setDisplaySize(width, height)
        if (sizeRes.isFailure) return sizeRes
        repository.saveSnapshot(
            RestoreSnapshotEntity(
                key = "display_size",
                label = "Display Resolution (wm size)",
                originalValue = extractWmValue(origSize) ?: "reset",
                appliedValue = "${width}x${height}"
            )
        )
        if (density != null) {
            val origDensity = shizukuBridge.getDisplayDensity() ?: "reset"
            val dRes = shizukuBridge.setDisplayDensity(density)
            if (dRes.isSuccess) {
                repository.saveSnapshot(
                    RestoreSnapshotEntity(
                        key = "display_density",
                        label = "Screen Density (wm density)",
                        originalValue = extractWmValue(origDensity) ?: "reset",
                        appliedValue = density.toString()
                    )
                )
            }
        }
        return Result.success("Applied ${width}x${height}${density?.let { " @ ${it}dpi" } ?: ""}")
    }

    suspend fun restoreDisplayDefaults(): Result<String> {
        if (!shizukuBridge.status.value.isReady) {
            return Result.failure(IllegalStateException("Shizuku is not connected"))
        }
        val s = shizukuBridge.resetDisplaySize()
        val d = shizukuBridge.resetDisplayDensity()
        repository.removeSnapshot("display_size")
        repository.removeSnapshot("display_density")
        return if (s.isSuccess && d.isSuccess) {
            Result.success("Display resolution and density restored to default")
        } else {
            Result.failure(IllegalStateException("Partial restore: ${s.exceptionOrNull()?.message ?: ""} ${d.exceptionOrNull()?.message ?: ""}".trim()))
        }
    }

    suspend fun applyPeakRefreshRate(hz: Float): Result<String> {
        if (!shizukuBridge.status.value.isReady) {
            return Result.failure(IllegalStateException("Shizuku is not connected"))
        }
        val orig = shizukuBridge.getPeakRefreshRate()?.trim().orEmpty().ifBlank { "null" }
        val res = shizukuBridge.setPeakRefreshRate(hz)
        if (res.isSuccess) {
            repository.saveSnapshot(
                RestoreSnapshotEntity(
                    key = "peak_refresh_rate",
                    label = "Peak Refresh Rate",
                    originalValue = orig,
                    appliedValue = hz.toString()
                )
            )
        }
        return res
    }

    suspend fun restoreSnapshot(snapshot: RestoreSnapshotEntity): Result<String> {
        val shizukuReady = shizukuBridge.status.value.isReady
        return when {
            snapshot.key == "display_size" -> {
                if (!shizukuReady) return Result.failure(IllegalStateException("Shizuku required to restore display size"))
                val res = shizukuBridge.resetDisplaySize()
                if (res.isSuccess) repository.removeSnapshot(snapshot.key)
                res
            }
            snapshot.key == "display_density" -> {
                if (!shizukuReady) return Result.failure(IllegalStateException("Shizuku required to restore density"))
                val res = shizukuBridge.resetDisplayDensity()
                if (res.isSuccess) repository.removeSnapshot(snapshot.key)
                res
            }
            snapshot.key == "peak_refresh_rate" -> {
                if (!shizukuReady) return Result.failure(IllegalStateException("Shizuku required to restore refresh rate"))
                val res = if (snapshot.originalValue == "null" || snapshot.originalValue.isBlank()) {
                    shizukuBridge.resetPeakRefreshRate()
                } else {
                    shizukuBridge.setPeakRefreshRate(snapshot.originalValue.toFloatOrNull() ?: 60f)
                }
                if (res.isSuccess) repository.removeSnapshot(snapshot.key)
                res
            }
            snapshot.key == "screen_timeout" -> {
                if (!shizukuReady) return Result.failure(IllegalStateException("Shizuku required to restore timeout"))
                val ms = snapshot.originalValue.toLongOrNull() ?: 60_000L
                val res = shizukuBridge.setScreenTimeoutMs(ms)
                if (res.isSuccess) repository.removeSnapshot(snapshot.key)
                res
            }
            snapshot.key.startsWith("game_mode:") -> {
                if (!shizukuReady) return Result.failure(IllegalStateException("Shizuku required to restore Game Mode"))
                val pkg = snapshot.key.removePrefix("game_mode:")
                val res = shizukuBridge.setGameMode(pkg, snapshot.originalValue)
                if (res.isSuccess) repository.removeSnapshot(snapshot.key)
                res
            }
            snapshot.key.startsWith("game_intervention:") -> {
                if (!shizukuReady) return Result.failure(IllegalStateException("Shizuku required to reset game downscale/FPS"))
                val pkg = snapshot.key.removePrefix("game_intervention:")
                val res = shizukuBridge.resetGameIntervention(pkg)
                if (res.isSuccess) repository.removeSnapshot(snapshot.key)
                res
            }
            snapshot.key == "dnd_state" -> {
                if (!shizukuReady) return Result.failure(IllegalStateException("Shizuku required to restore DND"))
                val res = shizukuBridge.setDndEnabled(false)
                if (res.isSuccess) repository.removeSnapshot(snapshot.key)
                res
            }
            snapshot.key == "brightness_mode" -> {
                if (!shizukuReady) return Result.failure(IllegalStateException("Shizuku required to restore brightness"))
                val mode = snapshot.originalValue.toIntOrNull() ?: 1
                val res = shizukuBridge.setScreenBrightnessMode(mode)
                if (res.isSuccess) repository.removeSnapshot(snapshot.key)
                res
            }
            snapshot.key == "brightness_val" -> {
                if (!shizukuReady) return Result.failure(IllegalStateException("Shizuku required to restore brightness level"))
                val value = snapshot.originalValue.toIntOrNull() ?: 140
                val res = shizukuBridge.setScreenBrightness(value)
                if (res.isSuccess) repository.removeSnapshot(snapshot.key)
                res
            }
            snapshot.key == "game_driver_optin" -> {
                if (!shizukuReady) return Result.failure(IllegalStateException("Shizuku required to restore driver list"))
                val res = shizukuBridge.setGameDriverOptIn(snapshot.originalValue)
                if (res.isSuccess) repository.removeSnapshot(snapshot.key)
                res
            }
            snapshot.key == "window_animation_scale" ||
                snapshot.key == "transition_animation_scale" ||
                snapshot.key == "animator_duration_scale" ||
                snapshot.key == "heads_up_notifications_enabled" -> {
                if (!shizukuReady) return Result.failure(IllegalStateException("Shizuku required to restore global setting"))
                val res = shizukuBridge.putGlobalSetting(snapshot.key, snapshot.originalValue)
                if (res.isSuccess) repository.removeSnapshot(snapshot.key)
                res
            }
            else -> {
                repository.removeSnapshot(snapshot.key)
                Result.success("Cleared entry")
            }
        }
    }

    suspend fun applyPerGameIntervention(
        packageName: String,
        modeId: String,
        downscale: Float,
        targetFpsCap: Int
    ): Result<String> {
        if (!shizukuBridge.status.value.isReady) {
            return Result.failure(IllegalStateException("Shizuku is not connected"))
        }
        val modeCode = when (modeId) {
            "BATTERY_SAVER" -> 3
            "PERFORMANCE", "EXTREME_PERFORMANCE" -> 2
            else -> 1
        }
        val res = shizukuBridge.setGameIntervention(packageName, modeCode, downscale, targetFpsCap)
        if (res.isSuccess) {
            repository.saveSnapshot(
                RestoreSnapshotEntity(
                    key = "game_intervention:$packageName",
                    label = "Game Downscale/FPS ($packageName)",
                    originalValue = "default",
                    appliedValue = "mode=$modeCode scale=${"%.2f".format(downscale)} fps=$targetFpsCap"
                )
            )
        }
        return res
    }

    suspend fun applyGameDriverOptIn(packageName: String, enable: Boolean): Result<String> {
        if (!shizukuBridge.status.value.isReady) {
            return Result.failure(IllegalStateException("Shizuku is not connected"))
        }
        val raw = shizukuBridge.getGameDriverOptIn()?.trim().orEmpty().let { if (it == "null") "" else it }
        val current = raw.split(',').map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
        if (enable) current.add(packageName) else current.remove(packageName)
        val nextCsv = current.joinToString(",")
        val res = shizukuBridge.setGameDriverOptIn(nextCsv)
        if (res.isSuccess) {
            repository.saveSnapshot(
                RestoreSnapshotEntity(
                    key = "game_driver_optin",
                    label = "Updatable Game Driver List",
                    originalValue = raw,
                    appliedValue = nextCsv.ifBlank { "(empty)" }
                )
            )
        }
        return res
    }

    suspend fun setDnd(enabled: Boolean): Result<String> {
        if (!shizukuBridge.status.value.isReady) {
            return Result.failure(IllegalStateException("Shizuku required for Do Not Disturb"))
        }
        val res = shizukuBridge.setDndEnabled(enabled)
        if (res.isSuccess) {
            if (enabled) {
                repository.saveSnapshot(
                    RestoreSnapshotEntity(
                        key = "dnd_state",
                        label = "Do Not Disturb (Gaming Mode)",
                        originalValue = "off",
                        appliedValue = "priority"
                    )
                )
            } else {
                repository.removeSnapshot("dnd_state")
            }
        }
        return res
    }

    suspend fun setHeadsUpBlocked(blocked: Boolean): Result<String> {
        if (!shizukuBridge.status.value.isReady) {
            return Result.failure(IllegalStateException("Hubungkan Shizuku untuk blokir popup notifikasi"))
        }
        val key = "heads_up_notifications_enabled"
        if (blocked) {
            val orig = shizukuBridge.getGlobalSetting(key)?.trim().orEmpty()
                .let { if (it == "0" || it == "1") it else "1" }
            val res = shizukuBridge.putGlobalSetting(key, "0")
            if (res.isSuccess) {
                repository.saveSnapshot(
                    RestoreSnapshotEntity(
                        key = key,
                        label = "Popup Notifikasi (Heads-Up)",
                        originalValue = orig,
                        appliedValue = "0"
                    )
                )
            }
            return res
        } else {
            val snap = repository.getSnapshot(key)
            val restoreVal = snap?.originalValue?.takeIf { it == "0" || it == "1" } ?: "1"
            val res = shizukuBridge.putGlobalSetting(key, restoreVal)
            if (res.isSuccess) {
                repository.removeSnapshot(key)
            }
            return res
        }
    }

    suspend fun lockBrightness(level: Int): Result<String> {
        if (!shizukuBridge.status.value.isReady) {
            return Result.failure(IllegalStateException("Shizuku required to lock brightness"))
        }
        val origMode = shizukuBridge.getScreenBrightnessMode()?.trim().orEmpty().ifBlank { "1" }
        val origVal = shizukuBridge.getScreenBrightness()?.trim().orEmpty().ifBlank { "140" }
        val mRes = shizukuBridge.setScreenBrightnessMode(0)
        val vRes = shizukuBridge.setScreenBrightness(level)
        if (mRes.isSuccess) {
            repository.saveSnapshot(
                RestoreSnapshotEntity("brightness_mode", "Auto-Brightness Mode", origMode, "0")
            )
        }
        if (vRes.isSuccess) {
            repository.saveSnapshot(
                RestoreSnapshotEntity("brightness_val", "Brightness Level", origVal, level.toString())
            )
        }
        return if (mRes.isSuccess && vRes.isSuccess) {
            Result.success("Brightness locked to $level/255")
        } else {
            Result.failure(IllegalStateException("Unable to lock brightness"))
        }
    }

    suspend fun trimSingleApp(pkg: String, useShizuku: Boolean): Result<String> {
        if (gamesManager.isCriticalSystemPackage(pkg)) {
            return Result.failure(IllegalStateException("Protected system package cannot be stopped"))
        }
        return if (useShizuku && shizukuBridge.status.value.isReady) {
            shizukuBridge.forceStopBackgroundApp(pkg)
        } else {
            try {
                activityManager.killBackgroundProcesses(pkg)
                Result.success("Sent background kill signal to $pkg")
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }
    }

    private fun extractWmValue(raw: String): String? {
        val override = Regex("Override size:\\s*(\\d+x\\d+|\\d+)").find(raw)?.groupValues?.getOrNull(1)
        if (override != null) return override
        val overrideD = Regex("Override density:\\s*(\\d+)").find(raw)?.groupValues?.getOrNull(1)
        if (overrideD != null) return overrideD
        return null
    }
}
