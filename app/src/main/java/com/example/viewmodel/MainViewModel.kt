package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ArielGamingApp
import com.example.core.config.ConfigFileType
import com.example.core.config.ConfigPreset
import com.example.core.config.EngineConfigCatalog
import com.example.core.config.GameConfigTarget
import com.example.core.config.GraphicPatchItem
import com.example.core.config.WuWaConfigData
import com.example.core.device.DeviceInfoProvider
import com.example.core.device.DeviceInfoSnapshot
import com.example.core.framegen.FrameGenCompatibilityEvaluator
import com.example.core.framegen.FrameGenCompatibilityReport
import com.example.core.framegen.FrameGenMode
import com.example.core.framegen.FrameGenProfile
import com.example.core.games.InstalledAppItem
import com.example.core.optimization.CoolingMode
import com.example.core.optimization.CoolingState
import com.example.core.optimization.OptimizationReport
import com.example.core.optimization.PerformancePreset
import com.example.core.shizuku.ShizukuStatus
import com.example.core.telemetry.GfxInfoFrameParser
import com.example.core.telemetry.GpuCapabilityProbe
import com.example.core.telemetry.GpuHardwareInfo
import com.example.core.telemetry.SurfaceFlingerFpsParser
import com.example.core.telemetry.TelemetryHistory
import com.example.core.telemetry.TelemetrySnapshot
import com.example.core.update.AppUpdateChecker
import com.example.core.update.AppUpdateInfo
import com.example.core.update.UpdateCheckResult
import com.example.data.db.FrozenAppEntity
import com.example.data.db.GameProfileEntity
import com.example.data.db.GamingSessionEntity
import com.example.data.db.ProtectedAppEntity
import com.example.data.db.RestoreSnapshotEntity
import com.example.data.db.TweakStateEntity
import com.example.data.prefs.AppSettings
import com.example.data.prefs.CoolingConfig
import com.example.data.prefs.FrameGenSettings
import com.example.data.prefs.HudConfig
import com.example.service.FloatingHudService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class GamingSessionActive(
    val gameName: String,
    val packageName: String,
    val startedAtMs: Long,
    val presetId: String,
    val downscaleUsed: Float = 1.0f,
    val fpsSamples: MutableList<Float> = mutableListOf(),
    val onePercentLowSamples: MutableList<Float> = mutableListOf(),
    val tempSamples: MutableList<Float> = mutableListOf(),
    val ramSamples: MutableList<Float> = mutableListOf(),
    val powerSamples: MutableList<Float> = mutableListOf()
)

data class LiveRecordingUi(
    val isRecording: Boolean = false,
    val gameName: String = "",
    val packageName: String = "",
    val elapsedSeconds: Long = 0L,
    val sampleCount: Int = 0,
    val avgFps: Float? = null,
    val minFps: Float? = null,
    val maxFps: Float? = null,
    val onePercentLowFps: Float? = null,
    val peakTempC: Float = 0f
)

data class DexOptState(
    val isRunning: Boolean = false,
    val activeModeLabel: String = "",
    val lastOutput: String = "Belum ada kompilasi dijalankan.",
    val lastSuccess: Boolean? = null,
    val lastDurationMs: Long = 0L
)

data class QuickShellEntry(
    val command: String,
    val output: String,
    val viaShizuku: Boolean,
    val timestamp: String
)

data class PostMatchReport(
    val session: GamingSessionEntity,
    val previousSession: GamingSessionEntity?
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as ArielGamingApp).container
    private val repo = container.repository
    val shizukuBridge = container.shizukuBridge
    val gamesManager = container.gamesManager
    private val telemetryMonitor = container.telemetryMonitor
    private val optimizationEngine = container.optimizationEngine
    private val coolingManager = container.coolingManager
    val frameRateMonitor = container.frameRateMonitor

    val shizukuStatus: StateFlow<ShizukuStatus> = shizukuBridge.status
    val telemetry: StateFlow<TelemetrySnapshot> = telemetryMonitor.snapshot
    val telemetryHistory: StateFlow<TelemetryHistory> = telemetryMonitor.history
    val coolingState: StateFlow<CoolingState> = coolingManager.state
    val isHudRunning: StateFlow<Boolean> = FloatingHudService.isRunning

    val settings: StateFlow<AppSettings> = repo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val gameProfiles: StateFlow<List<GameProfileEntity>> = repo.gameProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val protectedApps: StateFlow<List<ProtectedAppEntity>> = repo.protectedApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val frozenApps: StateFlow<List<FrozenAppEntity>> = repo.frozenApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gamingSessions: StateFlow<List<GamingSessionEntity>> = repo.gamingSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val restoreSnapshots: StateFlow<List<RestoreSnapshotEntity>> = repo.restoreSnapshots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tweakStates: StateFlow<List<TweakStateEntity>> = repo.tweakStates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    private val _gpuInfo = MutableStateFlow(GpuHardwareInfo())
    val gpuInfo: StateFlow<GpuHardwareInfo> = _gpuInfo.asStateFlow()

    private val _deviceInfo = MutableStateFlow<DeviceInfoSnapshot?>(null)
    val deviceInfo: StateFlow<DeviceInfoSnapshot?> = _deviceInfo.asStateFlow()

    private val _frameGenReport = MutableStateFlow<FrameGenCompatibilityReport?>(null)
    val frameGenReport: StateFlow<FrameGenCompatibilityReport?> = _frameGenReport.asStateFlow()

    private val _backgroundCandidates = MutableStateFlow<List<String>>(emptyList())
    val backgroundCandidates: StateFlow<List<String>> = _backgroundCandidates.asStateFlow()

    private val _isGamingModeActive = MutableStateFlow(false)
    val isGamingModeActive: StateFlow<Boolean> = _isGamingModeActive.asStateFlow()

    private var periodicCacheTrimJob: Job? = null
    private val fpsSmoothingWindow = ArrayDeque<Float>()
    private var lastFpsTargetPkg: String? = null

    private val _isSuperLowRamActive = MutableStateFlow(false)
    val isSuperLowRamActive: StateFlow<Boolean> = _isSuperLowRamActive.asStateFlow()

    private val _postMatchReport = MutableStateFlow<PostMatchReport?>(null)
    val postMatchReport: StateFlow<PostMatchReport?> = _postMatchReport.asStateFlow()

    private val _activeSession = MutableStateFlow<GamingSessionActive?>(null)
    val activeSession: StateFlow<GamingSessionActive?> = _activeSession.asStateFlow()

    private val _liveRecordingUi = MutableStateFlow(LiveRecordingUi())
    val liveRecordingUi: StateFlow<LiveRecordingUi> = _liveRecordingUi.asStateFlow()

    private val _dexOptState = MutableStateFlow(DexOptState())
    val dexOptState: StateFlow<DexOptState> = _dexOptState.asStateFlow()

    private val _foregroundPackage = MutableStateFlow<String?>(null)
    val foregroundPackage: StateFlow<String?> = _foregroundPackage.asStateFlow()

    private val _lastOptimizationReport = MutableStateFlow<OptimizationReport?>(null)
    val lastOptimizationReport: StateFlow<OptimizationReport?> = _lastOptimizationReport.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _hasOverlayPermission = MutableStateFlow(Settings.canDrawOverlays(application))
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

    private val _hasUsageStatsPermission = MutableStateFlow(gamesManager.hasUsageStatsPermission())
    val hasUsageStatsPermission: StateFlow<Boolean> = _hasUsageStatsPermission.asStateFlow()

    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    // --- Option A StateFlows ---
    private val _configTargetId = MutableStateFlow(EngineConfigCatalog.targets.first().id)
    val configTargetId: StateFlow<String> = _configTargetId.asStateFlow()

    private val _customConfigTargets = MutableStateFlow<List<GameConfigTarget>>(emptyList())
    val customConfigTargets: StateFlow<List<GameConfigTarget>> = _customConfigTargets.asStateFlow()

    private val _activeConfigText = MutableStateFlow(EngineConfigCatalog.presets.first().engineIniContent)
    val activeConfigText: StateFlow<String> = _activeConfigText.asStateFlow()

    private val _configStatusLog = MutableStateFlow("Siap memindai folder config & membaca/menulis INI game apa pun via Shizuku.")
    val configStatusLog: StateFlow<String> = _configStatusLog.asStateFlow()

    private val _configBusy = MutableStateFlow(false)
    val configBusy: StateFlow<Boolean> = _configBusy.asStateFlow()

    private val _appliedPresetId = MutableStateFlow<String?>(null)
    val appliedPresetId: StateFlow<String?> = _appliedPresetId.asStateFlow()

    private val _downscaleLog = MutableStateFlow("Belum ada perintah downscale dijalankan.")
    val downscaleLog: StateFlow<String> = _downscaleLog.asStateFlow()

    private val _shellExecutionLog = MutableStateFlow("Belum ada perintah shell dijalankan.")
    val shellExecutionLog: StateFlow<String> = _shellExecutionLog.asStateFlow()

    private val _ramCleanLog = MutableStateFlow("Siap menjalankan Kill All Safe & pm trim-caches 999G + sync.")
    val ramCleanLog: StateFlow<String> = _ramCleanLog.asStateFlow()

    private val _crashLogLines = MutableStateFlow<List<String>>(emptyList())
    val crashLogLines: StateFlow<List<String>> = _crashLogLines.asStateFlow()

    private val _crashLogStatus = MutableStateFlow("Pilih game target lalu tekan refresh untuk membaca log game / crash via Shizuku.")
    val crashLogStatus: StateFlow<String> = _crashLogStatus.asStateFlow()

    private val _thermalZonesText = MutableStateFlow("")
    val thermalZonesText: StateFlow<String> = _thermalZonesText.asStateFlow()

    private val _managerApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val managerApps: StateFlow<List<InstalledAppItem>> = _managerApps.asStateFlow()

    private val _quickShellHistory = MutableStateFlow<List<QuickShellEntry>>(emptyList())
    val quickShellHistory: StateFlow<List<QuickShellEntry>> = _quickShellHistory.asStateFlow()

    private val _quickShellBusy = MutableStateFlow(false)
    val quickShellBusy: StateFlow<Boolean> = _quickShellBusy.asStateFlow()

    @Volatile
    private var isAppForeground: Boolean = true

    @Volatile
    private var isRefreshingApps: Boolean = false

    @Volatile
    private var superLowRamCleared: Boolean = false

    @Volatile
    private var managerAppsEvicted: Boolean = false

    private var autoStartedByDetector: Boolean = false
    private var lastAutoDetectedPkg: String? = null
    private var homeConsecutiveChecks: Int = 0
    private val defaultHomePackage: String? by lazy {
        runCatching {
            val intent = android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_HOME)
            getApplication<Application>().packageManager
                .resolveActivity(intent, 0)?.activityInfo?.packageName
        }.getOrNull()
    }

    fun setAppForeground(foreground: Boolean) {
        isAppForeground = foreground
        if (foreground) {
            lastAutoDetectedPkg = null
            superLowRamCleared = false
            if (managerAppsEvicted) {
                managerAppsEvicted = false
                viewModelScope.launch {
                    if (!isRefreshingApps) {
                        isRefreshingApps = true
                        try {
                            _managerApps.value = gamesManager.loadAllAppsForManager()
                        } finally {
                            isRefreshingApps = false
                        }
                    }
                }
            }
        } else if (settings.value.superLowRamMode) {
            gamesManager.clearTransientCaches()
        }
    }

    fun setAutoDetectGameEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setAutoDetectGameEnabled(enabled)
            showBanner(
                if (enabled) "Auto-Detect Game aktif (profil otomatis jalan saat game dibuka)"
                else "Auto-Detect Game nonaktif"
            )
        }
    }

    fun setSuperLowRamMode(enabled: Boolean) {
        viewModelScope.launch {
            repo.setSuperLowRamMode(enabled)
            if (!enabled) {
                _isSuperLowRamActive.value = false
                superLowRamCleared = false
            }
            showBanner(
                if (enabled) "Mode Super Hemat RAM aktif (aktif otomatis saat background / RAM ≥ 82%)"
                else "Mode Super Hemat RAM nonaktif"
            )
        }
    }

    fun dismissPostMatchReport() {
        _postMatchReport.value = null
    }

    init {
        viewModelScope.launch {
            repo.customConfigTargets.collect { saved ->
                _customConfigTargets.value = saved
            }
        }
        viewModelScope.launch {
            val gpu = GpuCapabilityProbe.probe(application)
            _gpuInfo.value = gpu
            val apps = gamesManager.loadLaunchableApps()
            _installedApps.value = apps
            _managerApps.value = apps
            apps.filter { it.isDetectedGame }.forEach { app ->
                if (repo.getGameProfile(app.packageName) == null) {
                    repo.saveGameProfile(
                        GameProfileEntity(
                            packageName = app.packageName,
                            appName = app.appName,
                            isManuallyAdded = false
                        )
                    )
                }
            }
            val snap = telemetryMonitor.sample()
            _frameGenReport.value = FrameGenCompatibilityEvaluator.evaluate(gpu, snap.ramTotalMb)
            _deviceInfo.value = DeviceInfoProvider.collect(application, gpu, snap.ramTotalMb, snap.ramAvailMb)
            refreshBackgroundCandidates()
            launch { _managerApps.value = gamesManager.loadAllAppsForManager() }
        }
        startTelemetryLoop()
        startShizukuAutoRecheckLoop()
        checkForAppUpdate(manual = false)
    }

    fun checkForAppUpdate(manual: Boolean = true) {
        if (_isCheckingUpdate.value) return
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            try {
                when (val result = AppUpdateChecker.checkLatest()) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        _availableUpdate.value = result.info
                    }
                    is UpdateCheckResult.UpToDate -> {
                        if (manual) {
                            showBanner("Sudah versi terbaru (v${result.currentVersion})")
                        }
                    }
                    UpdateCheckResult.NoReleasePublished -> {
                        if (manual) {
                            showBanner("Belum ada rilis di GitHub Releases")
                        }
                    }
                    is UpdateCheckResult.Error -> {
                        if (manual) {
                            showBanner("Gagal cek update: ${result.message}")
                        }
                    }
                }
            } finally {
                _isCheckingUpdate.value = false
            }
        }
    }

    fun dismissUpdateDialog() {
        _availableUpdate.value = null
    }

    private fun startTelemetryLoop() {
        viewModelScope.launch {
            var lastFgDetectMs = 0L
            var cachedDetectedGamePkg: String? = null
            while (isActive) {
                val cfg = settings.value
                val frameStats = frameRateMonitor.stats.value
                val needsActiveSampling = isAppForeground || _isGamingModeActive.value || _activeSession.value != null || isHudRunning.value || cfg.autoDetectGameEnabled
                val shizukuReady = shizukuStatus.value.isReady
                val selfPkg = getApplication<Application>().packageName
                val currentRamPct = telemetry.value.ramUsagePercent

                // #5 Mode Super Hemat RAM: shed transient caches & throttle heavy probes when background or RAM >= 82%
                val lowRamActive = cfg.superLowRamMode && (!isAppForeground || currentRamPct >= 82f)
                _isSuperLowRamActive.value = lowRamActive
                if (lowRamActive && !superLowRamCleared) {
                    superLowRamCleared = true
                    gamesManager.clearTransientCaches()
                    if (_quickShellHistory.value.size > 8) {
                        _quickShellHistory.update { it.take(8) }
                    }
                    if (!isAppForeground && currentRamPct >= 85f && _managerApps.value.isNotEmpty()) {
                        _managerApps.value = emptyList()
                        managerAppsEvicted = true
                    }
                } else if (!lowRamActive) {
                    superLowRamCleared = false
                }

                // Auto-detect live foreground game every ~3s so FPS & Auto-Apply Profile work on ANY opened game!
                val nowMs = System.currentTimeMillis()
                val fgCheckGap = if (lowRamActive && !isHudRunning.value && !_isGamingModeActive.value) 5000L else 3000L
                if (needsActiveSampling && (!isAppForeground || isHudRunning.value) && (nowMs - lastFgDetectMs >= fgCheckGap)) {
                    lastFgDetectMs = nowMs
                    val liveFg = (if (shizukuReady) shizukuBridge.getForegroundPackage() else null)
                        ?: gamesManager.detectForegroundPackage()
                    cachedDetectedGamePkg = liveFg?.takeIf {
                        it != selfPkg && it != "android" && !gamesManager.isCriticalSystemPackage(it)
                    }
                    if (!liveFg.isNullOrBlank()) _foregroundPackage.value = liveFg

                    // #1 Auto-Detect Game + Auto-Apply Profil
                    if (cfg.autoDetectGameEnabled && !isAppForeground) {
                        val matchedProfile = cachedDetectedGamePkg?.let { fgPkg ->
                            gameProfiles.value.firstOrNull { it.packageName == fgPkg }
                        }
                        if (matchedProfile != null && !_isGamingModeActive.value && matchedProfile.packageName != lastAutoDetectedPkg) {
                            lastAutoDetectedPkg = matchedProfile.packageName
                            autoStartedByDetector = true
                            homeConsecutiveChecks = 0
                            launch { autoApplyProfileForDetectedGame(matchedProfile) }
                        } else if (autoStartedByDetector && _isGamingModeActive.value) {
                            val activePkg = _activeSession.value?.packageName
                            val isBackHome = liveFg != null && (liveFg == defaultHomePackage || liveFg == selfPkg)
                            if (liveFg != null && liveFg == activePkg) {
                                homeConsecutiveChecks = 0
                            } else if (isBackHome) {
                                homeConsecutiveChecks++
                                if (homeConsecutiveChecks >= 2) {
                                    homeConsecutiveChecks = 0
                                    autoStartedByDetector = false
                                    lastAutoDetectedPkg = null
                                    stopGamingMode()
                                }
                            }
                        }
                    }
                }

                val activeGamePkg = (cachedDetectedGamePkg ?: _activeSession.value?.packageName ?: cfg.selectedGamePackage)
                    ?.takeIf { it != "general.session" && it != selfPkg }
                val isExternalTarget = activeGamePkg != null && (!isAppForeground || _isGamingModeActive.value || isHudRunning.value)

                if (activeGamePkg != lastFpsTargetPkg) {
                    fpsSmoothingWindow.clear()
                    lastFpsTargetPkg = activeGamePkg
                }

                // Prefer SurfaceFlinger --timestats / --latency over gfxinfo for games like WuWa
                val shouldSampleFps = (isAppForeground || _isGamingModeActive.value || _activeSession.value != null || isHudRunning.value)
                val extStats = if (shouldSampleFps && activeGamePkg != null && shizukuReady) {
                    val sfRaw = shizukuBridge.readSurfaceFlingerLatency(activeGamePkg)
                    SurfaceFlingerFpsParser.parse(sfRaw, activeGamePkg) ?: run {
                        val gfxRaw = shizukuBridge.readGfxFrameStats(activeGamePkg)
                        GfxInfoFrameParser.parse(gfxRaw)
                    }
                } else null

                // Smooth external game FPS over last 3 samples to eliminate jitter
                val smoothedExtFps = if (extStats != null) {
                    fpsSmoothingWindow.addLast(extStats.fps)
                    if (fpsSmoothingWindow.size > 3) fpsSmoothingWindow.removeFirst()
                    fpsSmoothingWindow.average().toFloat()
                } else {
                    fpsSmoothingWindow.clear()
                    null
                }

                // NEVER silently fall back to Ariel's own FrameMetrics when targeting an external game!
                val allowLocalWindowFps = !isExternalTarget && isAppForeground
                val effectiveFps = smoothedExtFps ?: if (allowLocalWindowFps) frameStats.fps else null
                val effectiveOnePctLow = extStats?.onePercentLowFps
                val effectiveJank = extStats?.jankPercent ?: if (allowLocalWindowFps) frameStats.jankPercent else null
                val effectiveLatency = extStats?.avgFrameTimeMs ?: if (allowLocalWindowFps) frameStats.avgFrameTimeMs else null
                val effectiveSource = when {
                    extStats != null -> "${extStats.source} ($activeGamePkg)"
                    allowLocalWindowFps && frameStats.fps != null -> "APP (Ariel)"
                    !shizukuReady && isHudRunning.value -> "NO_SHIZUKU"
                    activeGamePkg == null && isHudRunning.value -> "NO_GAME"
                    else -> "N/A"
                }

                val snap = telemetryMonitor.sample(
                    warmThreshold = cfg.coolingConfig.warmThresholdC,
                    hotThreshold = cfg.coolingConfig.hotThresholdC,
                    veryHotThreshold = cfg.coolingConfig.veryHotThresholdC,
                    criticalThreshold = cfg.coolingConfig.criticalThresholdC,
                    fpsOverride = effectiveFps,
                    onePercentLowFps = effectiveOnePctLow,
                    frameJankPercent = effectiveJank,
                    frameLatencyMs = effectiveLatency,
                    fpsSource = effectiveSource,
                    skipHeavyGpuProbe = lowRamActive && currentRamPct >= 82f
                )
                if (_frameGenReport.value == null && snap.ramTotalMb > 0) {
                    _frameGenReport.value = FrameGenCompatibilityEvaluator.evaluate(_gpuInfo.value, snap.ramTotalMb)
                }
                coolingManager.onTelemetryUpdate(snap, cfg.coolingConfig)

                // Update live recorded session samples & UI snapshot
                _activeSession.value?.let { session ->
                    effectiveFps?.let { session.fpsSamples.add(it) }
                    effectiveOnePctLow?.let { session.onePercentLowSamples.add(it) }
                    if (snap.batteryTempC > 0f) session.tempSamples.add(snap.batteryTempC)
                    session.ramSamples.add(snap.ramUsagePercent)
                    snap.powerWatts?.let { session.powerSamples.add(it) }

                    val elapsed = ((System.currentTimeMillis() - session.startedAtMs) / 1000L).coerceAtLeast(0L)
                    _liveRecordingUi.value = LiveRecordingUi(
                        isRecording = true,
                        gameName = session.gameName,
                        packageName = session.packageName,
                        elapsedSeconds = elapsed,
                        sampleCount = session.fpsSamples.size,
                        avgFps = session.fpsSamples.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                        minFps = session.fpsSamples.minOrNull(),
                        maxFps = session.fpsSamples.maxOrNull(),
                        onePercentLowFps = session.onePercentLowSamples.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                        peakTempC = session.tempSamples.maxOrNull() ?: snap.batteryTempC
                    )
                }

                if (gamesManager.hasUsageStatsPermission()) {
                    val fg = gamesManager.detectForegroundPackage()
                    _foregroundPackage.value = fg
                    val active = _activeSession.value
                    if (active != null && fg != null && fg == selfPkg) {
                        if (cfg.coolingConfig.autoCoolingEnabled &&
                            snap.batteryTempC >= cfg.coolingConfig.hotThresholdC &&
                            !coolingManager.state.value.isActive
                        ) {
                            coolingManager.activate(CoolingMode.SMART, snap.batteryTempC, cfg.coolingConfig)
                        }
                    }
                }

                val interval = when {
                    !isAppForeground && !_isGamingModeActive.value && _activeSession.value == null && !isHudRunning.value -> 5000L
                    lowRamActive && snap.ramUsagePercent >= 82f -> 2400L
                    coolingManager.state.value.isActive -> 2000L
                    else -> cfg.monitoringIntervalMs.coerceIn(500L, 4000L)
                }
                delay(interval)
            }
        }
    }

    private suspend fun autoApplyProfileForDetectedGame(profile: GameProfileEntity) {
        val preset = PerformancePreset.fromId(profile.performancePreset)
        repo.setSelectedGame(profile.packageName)
        repo.setActivePreset(preset.id)
        repo.setMonitoringIntervalMs(preset.targetMonitorIntervalMs)
        val mandatoryWhitelist = gamesManager.getDynamicCriticalPackages(profile.packageName)
        optimizationEngine.activateGamingMode(
            preset = preset,
            selectedGamePkg = profile.packageName,
            selectedGameName = profile.appName,
            protectedPackages = mandatoryWhitelist
        )
        if (shizukuStatus.value.isReady) {
            if (profile.downscaleFactor < 0.99f || profile.targetFpsCap > 0) {
                optimizationEngine.applyPerGameIntervention(
                    profile.packageName,
                    preset.id,
                    profile.downscaleFactor,
                    profile.targetFpsCap
                )
            }
            if (profile.useUpdatableGameDriver) {
                optimizationEngine.applyGameDriverOptIn(profile.packageName, true)
            }
            if (profile.autoDndEnabled) {
                optimizationEngine.setDnd(true)
                repo.updateHudConfig(settings.value.hudConfig.copy(dndActive = true))
            }
            if (profile.autoLockBrightness) {
                optimizationEngine.lockBrightness(profile.autoBrightnessValue)
            }
        }
        _isGamingModeActive.value = true
        startPeriodicCacheTrimLoop()
        startFpsRecording(profile.packageName)
        if (profile.hudEnabled && Settings.canDrawOverlays(getApplication())) {
            FloatingHudService.start(getApplication())
        }
    }

    private fun startShizukuAutoRecheckLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(15_000L)
                if (!shizukuStatus.value.isReady && !shizukuStatus.value.isBinding) {
                    shizukuBridge.refreshStatus()
                }
            }
        }
    }

    fun refreshDeviceInfo() {
        val snap = telemetry.value
        _deviceInfo.value = DeviceInfoProvider.collect(getApplication(), _gpuInfo.value, snap.ramTotalMb, snap.ramAvailMb)
    }

    fun refreshPermissions() {
        _hasOverlayPermission.value = Settings.canDrawOverlays(getApplication())
        _hasUsageStatsPermission.value = gamesManager.hasUsageStatsPermission()
        shizukuBridge.refreshStatus()
        refreshBackgroundCandidates()
    }

    fun refreshBackgroundCandidates() {
        val mandatoryWhitelist = gamesManager.getDynamicCriticalPackages(settings.value.selectedGamePackage)
        _backgroundCandidates.value = gamesManager.getRecentBackgroundCandidates(mandatoryWhitelist)
    }

    // --- Dedicated Real-Time FPS Session Recorder ---
    fun startFpsRecording(customPkg: String? = null) {
        val selPkg = customPkg ?: settings.value.selectedGamePackage
        val profile = selPkg?.let { p -> gameProfiles.value.firstOrNull { it.packageName == p } }
        val appLabel = profile?.appName
            ?: installedApps.value.firstOrNull { it.packageName == selPkg }?.appName
            ?: "Sesi Live Benchmark"
        val finalPkg = selPkg ?: "general.session"

        _activeSession.value = GamingSessionActive(
            gameName = appLabel,
            packageName = finalPkg,
            startedAtMs = System.currentTimeMillis(),
            presetId = settings.value.activePreset,
            downscaleUsed = profile?.downscaleFactor ?: 1.0f
        )
        _liveRecordingUi.value = LiveRecordingUi(
            isRecording = true,
            gameName = appLabel,
            packageName = finalPkg,
            peakTempC = telemetry.value.batteryTempC
        )
        showBanner("Merekam sesi FPS real-time untuk $appLabel")
    }

    fun stopFpsRecording() {
        viewModelScope.launch {
            if (_activeSession.value == null) return@launch
            finalizeAndSaveSession()
            showBanner("Rekaman sesi benchmark tersimpan ke Riwayat!")
        }
    }

    fun activateGamingMode() {
        viewModelScope.launch {
            val preset = PerformancePreset.fromId(settings.value.activePreset)
            val selPkg = settings.value.selectedGamePackage
            val profile = selPkg?.let { pkg -> gameProfiles.value.firstOrNull { it.packageName == pkg } }
            // Mandatory whitelist only (no user protectedApps exclusion)
            val mandatoryWhitelist = gamesManager.getDynamicCriticalPackages(selPkg)

            val report = optimizationEngine.activateGamingMode(
                preset = preset,
                selectedGamePkg = selPkg,
                selectedGameName = profile?.appName,
                protectedPackages = mandatoryWhitelist
            )
            _lastOptimizationReport.value = report
            _isGamingModeActive.value = true
            startPeriodicCacheTrimLoop()
            startFpsRecording(selPkg)
            if (Settings.canDrawOverlays(getApplication())) {
                FloatingHudService.start(getApplication())
            }
            refreshBackgroundCandidates()
        }
    }

    private fun startPeriodicCacheTrimLoop() {
        periodicCacheTrimJob?.cancel()
        periodicCacheTrimJob = viewModelScope.launch {
            while (isActive && _isGamingModeActive.value) {
                delay(10 * 60 * 1000L) // Repeat pm trim-caches 999G every 10 minutes ONLY when RAM >= 80%
                if (!_isGamingModeActive.value) break
                val ramPct = telemetry.value.ramUsagePercent
                if (shizukuStatus.value.isReady && ramPct >= 80f) {
                    val res = shizukuBridge.trimAppCaches()
                    if (res.isSuccess) {
                        val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                        _ramCleanLog.value = "[$ts] Auto Cache Trim (RAM ${ramPct.toInt()}%): pm trim-caches 999G selesai\n" + _ramCleanLog.value.take(1500)
                    }
                }
            }
        }
    }

    fun stopGamingMode() {
        viewModelScope.launch {
            val selPkg = settings.value.selectedGamePackage
            periodicCacheTrimJob?.cancel()
            periodicCacheTrimJob = null
            autoStartedByDetector = false
            homeConsecutiveChecks = 0
            finalizeAndSaveSession()
            _isGamingModeActive.value = false
            fpsSmoothingWindow.clear()
            FloatingHudService.stop(getApplication())
            if (shizukuStatus.value.isReady) {
                repo.getSnapshot("dnd_state")?.let { optimizationEngine.restoreSnapshot(it) }
                repo.getSnapshot("heads_up_notifications_enabled")?.let { optimizationEngine.restoreSnapshot(it) }
                repo.getSnapshot("brightness_mode")?.let { optimizationEngine.restoreSnapshot(it) }
                repo.getSnapshot("brightness_val")?.let { optimizationEngine.restoreSnapshot(it) }
                repo.getSnapshot("peak_refresh_rate")?.let { optimizationEngine.restoreSnapshot(it) }
                repo.getSnapshot("game_driver_optin")?.let { optimizationEngine.restoreSnapshot(it) }
                repo.getSnapshot("window_animation_scale")?.let { optimizationEngine.restoreSnapshot(it) }
                repo.getSnapshot("transition_animation_scale")?.let { optimizationEngine.restoreSnapshot(it) }
                repo.getSnapshot("animator_duration_scale")?.let { optimizationEngine.restoreSnapshot(it) }
                if (selPkg != null) {
                    repo.getSnapshot("game_mode:$selPkg")?.let { optimizationEngine.restoreSnapshot(it) }
                }
            }
            val curHud = settings.value.hudConfig
            if (curHud.dndActive || curHud.headsUpBlocked) {
                repo.updateHudConfig(curHud.copy(dndActive = false, headsUpBlocked = false))
            }
            val snap = telemetry.value
            val cfg = settings.value.coolingConfig
            if (cfg.autoCoolingEnabled && snap.batteryTempC >= cfg.warmThresholdC) {
                coolingManager.activate(CoolingMode.SMART, snap.batteryTempC, cfg)
            }
            showBanner("Gaming Mode berhenti, sesi tersimpan & pengaturan pulih")
        }
    }

    override fun onCleared() {
        periodicCacheTrimJob?.cancel()
        super.onCleared()
    }

    private suspend fun finalizeAndSaveSession() {
        val active = _activeSession.value ?: return
        _activeSession.value = null
        _liveRecordingUi.value = LiveRecordingUi()
        val end = System.currentTimeMillis()
        val durationSec = ((end - active.startedAtMs) / 1000L).coerceAtLeast(1L)
        val previousSameGame = gamingSessions.value.firstOrNull { it.packageName == active.packageName }
        val session = GamingSessionEntity(
            gameName = active.gameName,
            packageName = active.packageName,
            startedAt = active.startedAtMs,
            endedAt = end,
            durationSeconds = durationSec,
            avgFps = active.fpsSamples.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
            maxFps = active.fpsSamples.maxOrNull(),
            minFps = active.fpsSamples.minOrNull(),
            onePercentLowFps = active.onePercentLowSamples.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
            avgTempC = active.tempSamples.takeIf { it.isNotEmpty() }?.average()?.toFloat()
                ?: telemetry.value.batteryTempC,
            peakTempC = active.tempSamples.maxOrNull() ?: telemetry.value.batteryTempC,
            avgRamPercent = active.ramSamples.takeIf { it.isNotEmpty() }?.average()?.toFloat()
                ?: telemetry.value.ramUsagePercent,
            estimatedAvgPowerW = active.powerSamples.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
            presetUsed = active.presetId,
            downscaleUsed = active.downscaleUsed,
            notes = when {
                active.onePercentLowSamples.isNotEmpty() -> "Shizuku SurfaceFlinger / framestats"
                active.fpsSamples.isNotEmpty() -> "Active window FrameMetrics"
                else -> "FPS N/A (sensor tidak tersedia)"
            }
        )
        repo.recordSession(session)
        if (durationSec >= 3L) {
            _postMatchReport.value = PostMatchReport(
                session = session,
                previousSession = previousSameGame
            )
        }
    }

    // --- Dex2OAT Compilation (Shizuku) ---
    fun runDex2Oat(pkg: String, mode: String, force: Boolean) {
        if (_dexOptState.value.isRunning) {
            showBanner("Tunggu proses Dex2OAT sebelumnya selesai dulu")
            return
        }
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku terlebih dahulu untuk Dex2OAT")
                return@launch
            }
            val label = if (force) "$mode (-f)" else mode
            _dexOptState.value = DexOptState(isRunning = true, activeModeLabel = label, lastOutput = "Menjalankan cmd package compile -m $label pada $pkg...")
            val t0 = System.currentTimeMillis()
            val res = shizukuBridge.compilePackage(pkg, mode, force)
            val dt = System.currentTimeMillis() - t0
            val outText = res.getOrElse { it.message ?: "Gagal kompilasi" }.ifBlank { "Success ($label)" }
            _dexOptState.value = DexOptState(
                isRunning = false,
                activeModeLabel = label,
                lastOutput = outText,
                lastSuccess = res.isSuccess,
                lastDurationMs = dt
            )
            appendShellLog("cmd package compile -m $mode ${if (force) "-f " else ""}$pkg\n→ $outText (${dt / 1000}s)")
            showBanner(if (res.isSuccess) "Dex2OAT $label selesai (${dt / 1000}s)" else "Dex2OAT gagal: ${res.exceptionOrNull()?.message}")
        }
    }

    fun runCompactDexopt() {
        if (_dexOptState.value.isRunning) {
            showBanner("Tunggu proses Dex2OAT sebelumnya selesai dulu")
            return
        }
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku terlebih dahulu untuk Compact Dexopt")
                return@launch
            }
            _dexOptState.value = DexOptState(isRunning = true, activeModeLabel = "compact (bg-dexopt-job)", lastOutput = "Menjalankan bg-dexopt-job sistem...")
            val t0 = System.currentTimeMillis()
            val res = shizukuBridge.runBgDexoptJob()
            val dt = System.currentTimeMillis() - t0
            val outText = res.getOrElse { it.message ?: "Gagal bg-dexopt-job" }.ifBlank { "bg-dexopt-job selesai" }
            _dexOptState.value = DexOptState(
                isRunning = false,
                activeModeLabel = "compact",
                lastOutput = outText,
                lastSuccess = res.isSuccess,
                lastDurationMs = dt
            )
            appendShellLog("cmd package bg-dexopt-job\n→ $outText (${dt / 1000}s)")
            showBanner(if (res.isSuccess) "Compact Dexopt selesai" else "Compact Dexopt gagal")
        }
    }

    fun resetDexopt(pkg: String) {
        if (_dexOptState.value.isRunning) {
            showBanner("Tunggu proses Dex2OAT sebelumnya selesai dulu")
            return
        }
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku terlebih dahulu untuk Reset DEXOPT")
                return@launch
            }
            _dexOptState.value = DexOptState(isRunning = true, activeModeLabel = "reset", lastOutput = "Mereset DEXOPT untuk $pkg...")
            val t0 = System.currentTimeMillis()
            val res = shizukuBridge.resetDexopt(pkg)
            val dt = System.currentTimeMillis() - t0
            val outText = res.getOrElse { it.message ?: "Gagal reset" }.ifBlank { "Reset DEXOPT selesai" }
            _dexOptState.value = DexOptState(
                isRunning = false,
                activeModeLabel = "reset",
                lastOutput = outText,
                lastSuccess = res.isSuccess,
                lastDurationMs = dt
            )
            appendShellLog("cmd package compile --reset $pkg\n→ $outText (${dt / 1000}s)")
            showBanner(if (res.isSuccess) "Reset DEXOPT selesai" else "Reset DEXOPT gagal")
        }
    }

    fun applyCpuPriorityAndGameMode(pkg: String, enableMax: Boolean) {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku terlebih dahulu untuk Prioritas CPU & Game Mode")
                return@launch
            }
            val modeStr = if (enableMax) "performance" else "standard"
            val gmRes = shizukuBridge.setGameMode(pkg, modeStr)
            val reniceRes = if (enableMax) shizukuBridge.tryRenicePackage(pkg, -10) else shizukuBridge.tryRenicePackage(pkg, 0)
            val summary = buildString {
                appendLine("$ cmd game mode $modeStr $pkg")
                appendLine("  → ${gmRes.getOrElse { it.message ?: "Gagal" }}")
                appendLine("$ renice -n ${if (enableMax) "-10" else "0"} <pid:$pkg>")
                append("  → ${reniceRes.getOrElse { it.message ?: "Dibatasi kernel non-root" }}")
            }
            appendShellLog(summary)
            showBanner(
                if (enableMax) "Game Mode PERFORMANCE & renice dicoba untuk $pkg"
                else "Game Mode dikembalikan ke STANDARD untuk $pkg"
            )
        }
    }

    private fun appendShellLog(text: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val prev = _shellExecutionLog.value.takeIf { !it.startsWith("Belum ada") }.orEmpty()
        _shellExecutionLog.value = ("[$ts] $text\n" + prev).take(4000)
    }

    // --- Extreme Safe RAM Kill All & Safe Cache Trim ---
    fun runExtremeRamClean() {
        viewModelScope.launch {
            val selPkg = settings.value.selectedGamePackage
            val useShizuku = shizukuStatus.value.isReady
            val liveFgShizuku = if (useShizuku) shizukuBridge.getForegroundPackage() else null
            val liveFgStats = gamesManager.detectForegroundPackage()
            val fgKnown = !liveFgShizuku.isNullOrBlank() || !liveFgStats.isNullOrBlank()
            val mandatoryWhitelist = buildSet {
                addAll(gamesManager.getDynamicCriticalPackages(selPkg))
                if (!selPkg.isNullOrBlank()) add(selPkg)
                if (!liveFgShizuku.isNullOrBlank()) add(liveFgShizuku)
                if (!liveFgStats.isNullOrBlank()) add(liveFgStats)
            }
            val beforeMb = telemetry.value.ramAvailMb

            var stoppedCount = 0
            val cacheOut = if (useShizuku) {
                shizukuBridge.trimAppCaches().getOrElse { it.message ?: "Gagal trim cache" }
            } else {
                "Shizuku belum aktif (trim cache dilewati)"
            }
            if (!fgKnown) {
                val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                _ramCleanLog.value = "[$ts] Bersih Cache saja (fail-safe aktif)\n" +
                    "• Lewati force-stop karena aplikasi foreground tidak terbaca.\n" +
                    "• Cache: $cacheOut\n" +
                    "• Pastikan Shizuku / Usage Access aktif agar game yang dibuka tetap aman."
                showBanner("Cache dibersihkan • Lewati kill app (foreground tidak terbaca)")
                return@launch
            }
            val candidates = if (useShizuku) {
                val activeProcs = shizukuBridge.listRunningProcessPackages()
                (activeProcs + gamesManager.getRecentBackgroundCandidates(mandatoryWhitelist)).distinct()
                    .filter { it !in mandatoryWhitelist && !gamesManager.isCriticalSystemPackage(it) }
            } else {
                gamesManager.getRecentBackgroundCandidates(mandatoryWhitelist)
                    .filter { it !in mandatoryWhitelist && !gamesManager.isCriticalSystemPackage(it) }
            }
            candidates.forEach { pkg ->
                if (optimizationEngine.trimSingleApp(pkg, useShizuku).isSuccess) stoppedCount++
            }
            delay(400)
            val after = telemetryMonitor.sample()
            val gained = (after.ramAvailMb - beforeMb).coerceAtLeast(0L)
            refreshBackgroundCandidates()
            val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            _ramCleanLog.value = "[$ts] Bersih RAM & Cache selesai\n" +
                "• Aplikasi dihentikan: $stoppedCount/${candidates.size} app\n" +
                "• RAM sebelum: ${beforeMb} MB → sesudah: ${after.ramAvailMb} MB (+${gained} MB)\n" +
                "• Cache: $cacheOut\n" +
                "• Aman: SystemUI, Launcher, Keyboard, Shizuku, Wi-Fi/Telepon, GMS, Ariel, Game & XArena."
            showBanner("Bersih RAM & Cache selesai ($stoppedCount app • RAM +${gained} MB)")
        }
    }

    fun runSafeCacheTrim() {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku untuk pm trim-caches 999G + sync")
                return@launch
            }
            val beforeMb = telemetry.value.ramAvailMb
            val res = shizukuBridge.trimAppCaches()
            val after = telemetryMonitor.sample()
            val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            val detail = res.getOrElse { it.message ?: "Gagal trim cache" }
            _ramCleanLog.value = "[$ts] pm trim-caches 999G && sync\n" +
                "• Hasil: $detail\n" +
                "• RAM: ${beforeMb} MB → ${after.ramAvailMb} MB\n" +
                "• Catatan jujur: /proc/sys/vm/drop_caches kernel tetap membutuhkan ROOT."
            showBanner(
                if (res.isSuccess) "Trim cache 999G & sync selesai!"
                else "Gagal trim cache: $detail"
            )
        }
    }

    // --- App Freezer (Suspend / Disable-User) ---
    fun freezeApp(pkg: String, appName: String, mode: String) {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku terlebih dahulu untuk App Freezer")
                return@launch
            }
            val critical = gamesManager.getDynamicCriticalPackages(settings.value.selectedGamePackage)
            if (pkg in critical || gamesManager.isCriticalSystemPackage(pkg)) {
                showBanner("$appName dilindungi sistem & tidak boleh dibekukan")
                return@launch
            }
            val res = if (mode == "DISABLE") {
                shizukuBridge.setPackageDisabled(pkg, true)
            } else {
                shizukuBridge.setPackageSuspended(pkg, true)
            }
            if (res.isSuccess) {
                repo.markAppFrozen(FrozenAppEntity(pkg, appName, mode))
                showBanner("$appName berhasil dibekukan ($mode)")
            } else {
                showBanner("Gagal membekukan $appName: ${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun unfreezeApp(frozen: FrozenAppEntity) {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku terlebih dahulu untuk Unfreeze")
                return@launch
            }
            val res = if (frozen.freezeMode == "DISABLE") {
                shizukuBridge.setPackageDisabled(frozen.packageName, false)
            } else {
                shizukuBridge.setPackageSuspended(frozen.packageName, false)
            }
            if (res.isSuccess) {
                repo.unmarkAppFrozen(frozen.packageName)
                showBanner("${frozen.appName} aktif kembali!")
            } else {
                showBanner("Gagal unfreeze: ${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun unfreezeAllApps() {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku terlebih dahulu untuk Unfreeze All")
                return@launch
            }
            var count = 0
            frozenApps.value.forEach { app ->
                val res = if (app.freezeMode == "DISABLE") {
                    shizukuBridge.setPackageDisabled(app.packageName, false)
                } else {
                    shizukuBridge.setPackageSuspended(app.packageName, false)
                }
                if (res.isSuccess) {
                    repo.unmarkAppFrozen(app.packageName)
                    count++
                }
            }
            showBanner("$count aplikasi berhasil diaktifkan kembali")
        }
    }

    // --- Resolution, API & Game Mode per-game ---
    fun saveGameResApi(
        packageName: String,
        graphicsApi: String,
        cpuPriorityMode: String,
        downscale: Float,
        targetFpsCap: Int,
        applyViaShizuku: Boolean
    ) {
        viewModelScope.launch {
            val existing = gameProfiles.value.firstOrNull { it.packageName == packageName } ?: return@launch
            val updated = existing.copy(
                graphicsApi = graphicsApi,
                cpuPriorityMode = cpuPriorityMode,
                downscaleFactor = downscale,
                targetFpsCap = targetFpsCap,
                updatedAt = System.currentTimeMillis()
            )
            repo.saveGameProfile(updated)
            if (applyViaShizuku && shizukuStatus.value.isReady) {
                val mappedPreset = when (cpuPriorityMode) {
                    "BATTERY" -> "BATTERY_SAVER"
                    "PERFORMANCE" -> "PERFORMANCE"
                    else -> "BALANCED"
                }
                val r = optimizationEngine.applyPerGameIntervention(
                    packageName = packageName,
                    modeId = mappedPreset,
                    downscale = downscale,
                    targetFpsCap = targetFpsCap
                )
                showBanner(
                    if (r.isSuccess) "Profil Res/API diterapkan untuk ${existing.appName} ($targetFpsCap FPS / ${(downscale * 100).toInt()}%)"
                    else "Tersimpan lokal (Shizuku: ${r.exceptionOrNull()?.message})"
                )
            } else {
                showBanner("Profil Res/API tersimpan untuk ${existing.appName}")
            }
        }
    }

    fun dismissReport() {
        _lastOptimizationReport.value = null
    }

    fun showBanner(msg: String) {
        _statusBanner.value = msg
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun selectPreset(preset: PerformancePreset) {
        viewModelScope.launch {
            repo.setActivePreset(preset.id)
            repo.setMonitoringIntervalMs(preset.targetMonitorIntervalMs)
            val selPkg = settings.value.selectedGamePackage
            if (_isGamingModeActive.value && selPkg != null && shizukuStatus.value.isReady) {
                val gmRes = shizukuBridge.setGameMode(selPkg, preset.gameModeName)
                if (gmRes.isSuccess) {
                    repo.saveSnapshot(
                        com.example.data.db.RestoreSnapshotEntity(
                            key = "game_mode:$selPkg",
                            label = "Game Mode ($selPkg)",
                            originalValue = "standard",
                            appliedValue = preset.gameModeName
                        )
                    )
                    showBanner("Preset ${preset.title} diterapkan langsung ke game")
                } else {
                    showBanner("Preset ${preset.title} aktif (Game Mode diabaikan sistem/game)")
                }
            } else {
                showBanner("Preset diatur ke ${preset.title}")
            }
        }
    }

    fun selectGame(pkg: String?) {
        viewModelScope.launch {
            repo.setSelectedGame(pkg)
            refreshBackgroundCandidates()
        }
    }

    fun addOrUpdateGameProfile(profile: GameProfileEntity) {
        viewModelScope.launch {
            repo.saveGameProfile(profile)
            showBanner("Saved profile for ${profile.appName}")
        }
    }

    fun removeGameProfile(pkg: String) {
        viewModelScope.launch {
            repo.removeGameProfile(pkg)
            if (settings.value.selectedGamePackage == pkg) {
                repo.setSelectedGame(null)
            }
            showBanner("Removed from Game Library")
        }
    }

    fun launchGame(profile: GameProfileEntity) {
        viewModelScope.launch {
            val preset = PerformancePreset.fromId(profile.performancePreset)
            repo.setSelectedGame(profile.packageName)
            repo.setActivePreset(preset.id)
            repo.setMonitoringIntervalMs(preset.targetMonitorIntervalMs)
            if (shizukuStatus.value.isReady) {
                // Always apply Android Game Mode for the selected preset when launching
                val gmRes = shizukuBridge.setGameMode(profile.packageName, preset.gameModeName)
                if (gmRes.isSuccess) {
                    repo.saveSnapshot(
                        com.example.data.db.RestoreSnapshotEntity(
                            key = "game_mode:${profile.packageName}",
                            label = "Game Mode (${profile.packageName})",
                            originalValue = "standard",
                            appliedValue = preset.gameModeName
                        )
                    )
                }
                if (profile.downscaleFactor < 0.99f || profile.targetFpsCap > 0) {
                    optimizationEngine.applyPerGameIntervention(
                        profile.packageName,
                        preset.id,
                        profile.downscaleFactor,
                        profile.targetFpsCap
                    )
                }
                if (profile.useUpdatableGameDriver) {
                    optimizationEngine.applyGameDriverOptIn(profile.packageName, true)
                }
                if (profile.autoDndEnabled) {
                    optimizationEngine.setDnd(true)
                    repo.updateHudConfig(settings.value.hudConfig.copy(dndActive = true))
                }
                if (profile.autoLockBrightness) {
                    optimizationEngine.lockBrightness(profile.autoBrightnessValue)
                }
            }

            val ok = gamesManager.launchApp(profile.packageName)
            if (ok) {
                if (profile.hudEnabled && Settings.canDrawOverlays(getApplication())) {
                    FloatingHudService.start(getApplication())
                }
                _isGamingModeActive.value = true
                startFpsRecording(profile.packageName)
            } else {
                showBanner("Unable to launch ${profile.appName}")
            }
        }
    }

    fun applyPerGameGpuProfile(profile: GameProfileEntity, applyNowViaShizuku: Boolean) {
        viewModelScope.launch {
            repo.saveGameProfile(profile.copy(updatedAt = System.currentTimeMillis()))
            if (applyNowViaShizuku && shizukuStatus.value.isReady) {
                val gRes = optimizationEngine.applyPerGameIntervention(
                    profile.packageName,
                    profile.performancePreset,
                    profile.downscaleFactor,
                    profile.targetFpsCap
                )
                val dRes = optimizationEngine.applyGameDriverOptIn(
                    profile.packageName,
                    profile.useUpdatableGameDriver
                )
                val msg = buildString {
                    append("Profil GPU disimpan untuk ${profile.appName}")
                    if (gRes.isSuccess) {
                        append(" • Downscale/FPS diterapkan")
                    } else {
                        val reason = gRes.exceptionOrNull()?.message?.take(60) ?: "tidak didukung"
                        append(" • Downscale/FPS gagal ($reason)")
                    }
                    if (profile.useUpdatableGameDriver) {
                        if (dRes.isSuccess) append(" • Game Driver ON")
                        else append(" • Game Driver gagal")
                    }
                }
                showBanner(msg)
            } else {
                showBanner("Profil GPU disimpan lokal untuk ${profile.appName}")
            }
        }
    }

    fun toggleDndQuick(enable: Boolean) {
        viewModelScope.launch {
            val res = optimizationEngine.setDnd(enable)
            if (res.isSuccess) {
                repo.updateHudConfig(settings.value.hudConfig.copy(dndActive = enable))
                showBanner(if (enable) "Do Not Disturb aktif" else "Do Not Disturb nonaktif")
            } else {
                showBanner(res.exceptionOrNull()?.message ?: "Hubungkan Shizuku untuk DND")
            }
        }
    }

    fun toggleImageStabilization(enable: Boolean) {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku untuk mengunci atau mengembalikan 60Hz")
                return@launch
            }
            if (enable) {
                val res = optimizationEngine.applyPeakRefreshRate(60f)
                if (res.isSuccess) {
                    repo.updateHudConfig(settings.value.hudConfig.copy(imageStabilization = true))
                    showBanner("Kunci 60Hz aktif (peak_refresh_rate = 60)")
                } else {
                    showBanner("Gagal kunci 60Hz: ${res.exceptionOrNull()?.message ?: "tidak didukung"}")
                }
            } else {
                val snap = repo.getSnapshot("peak_refresh_rate")
                val restoreRes = if (snap != null) {
                    optimizationEngine.restoreSnapshot(snap)
                } else {
                    Result.failure(IllegalStateException("Tidak ada snapshot refresh rate awal"))
                }
                repo.updateHudConfig(settings.value.hudConfig.copy(imageStabilization = false))
                if (restoreRes.isSuccess) {
                    showBanner("Refresh rate dikembalikan ke semula (${snap?.originalValue ?: "default"})")
                } else {
                    showBanner("Kunci 60Hz dimatikan (cek refresh rate di pengaturan layar jika belum kembali)")
                }
            }
        }
    }

    fun toggleNetworkBoostQuick() {
        viewModelScope.launch {
            val ms = telemetryMonitor.measureNetworkLatencyMs()
            repo.updateHudConfig(settings.value.hudConfig.copy(networkBoostActive = false))
            if (ms != null) {
                showBanner("Ping TCP (8.8.8.8:53): ${ms} ms • hanya cek koneksi, tidak mengubah rute jaringan")
            } else {
                showBanner("Cek ping gagal — periksa koneksi internet")
            }
        }
    }

    fun quickCleanRamFromPanel() {
        runExtremeRamClean()
    }

    fun toggleHudOverlay() {
        val ctx = getApplication<Application>()
        if (!Settings.canDrawOverlays(ctx)) {
            showBanner("Grant Display Over Other Apps permission first")
            return
        }
        if (FloatingHudService.isRunning.value) {
            FloatingHudService.stop(ctx)
        } else {
            FloatingHudService.start(ctx)
        }
    }

    fun updateHudConfig(config: HudConfig) {
        viewModelScope.launch { repo.updateHudConfig(config) }
    }

    fun updateCoolingConfig(config: CoolingConfig) {
        viewModelScope.launch { repo.updateCoolingConfig(config) }
    }

    fun activateCooling(mode: CoolingMode) {
        val cfg = settings.value.coolingConfig
        val temp = telemetry.value.batteryTempC
        if (_isGamingModeActive.value) {
            viewModelScope.launch { finalizeAndSaveSession() }
            _isGamingModeActive.value = false
        }
        FloatingHudService.stop(getApplication())
        coolingManager.activate(mode, temp, cfg)
    }

    fun deactivateCooling() {
        coolingManager.deactivate()
    }

    fun runSmartRamOptimization(packagesToStop: List<String>) {
        viewModelScope.launch {
            if (packagesToStop.isEmpty()) {
                showBanner("Tidak ada aplikasi latar belakang yang dipilih")
                return@launch
            }
            val beforeMb = telemetry.value.ramAvailMb
            var count = 0
            val useShizuku = shizukuStatus.value.isReady
            packagesToStop.forEach { pkg ->
                if (optimizationEngine.trimSingleApp(pkg, useShizuku).isSuccess) count++
            }
            delay(350)
            val after = telemetryMonitor.sample()
            val gained = (after.ramAvailMb - beforeMb).coerceAtLeast(0L)
            refreshBackgroundCandidates()
            showBanner("Trimmed $count app(s) • RAM tersedia ${if (gained > 0) "+${gained} MB" else "diperbarui"}")
        }
    }

    fun addProtectedApp(pkg: String, appName: String) {
        viewModelScope.launch {
            repo.protectApp(ProtectedAppEntity(pkg, appName))
            refreshBackgroundCandidates()
        }
    }

    fun removeProtectedApp(pkg: String) {
        viewModelScope.launch {
            repo.unprotectApp(pkg)
            refreshBackgroundCandidates()
        }
    }

    fun applyDisplayResolution(width: Int, height: Int, density: Int?) {
        viewModelScope.launch {
            val res = optimizationEngine.applyDisplayResolution(width, height, density)
            showBanner(res.getOrElse { it.message ?: "Gagal mengubah resolusi" })
        }
    }

    fun restoreDisplayDefaults() {
        viewModelScope.launch {
            val res = optimizationEngine.restoreDisplayDefaults()
            showBanner(res.getOrElse { it.message ?: "Gagal mereset tampilan" })
        }
    }

    fun applyPeakRefreshRate(hz: Float) {
        viewModelScope.launch {
            val res = optimizationEngine.applyPeakRefreshRate(hz)
            showBanner(res.getOrElse { "Refresh rate error: ${it.message}" })
        }
    }

    fun setFrameGenConfig(mode: FrameGenMode, profile: FrameGenProfile) {
        viewModelScope.launch {
            val cur = settings.value.frameGenSettings
            repo.updateFrameGenSettings(
                cur.copy(
                    modeId = mode.id,
                    profileId = profile.id,
                    flowSensitivity = profile.flowSensitivity,
                    blendStrength = profile.blendStrength,
                    shaderSharpness = profile.shaderSharpness,
                    edgeProtection = profile.edgeProtection
                )
            )
        }
    }

    fun updateFrameGenSettings(fg: FrameGenSettings) {
        viewModelScope.launch {
            repo.updateFrameGenSettings(fg)
        }
    }

    fun pingNetworkNow() {
        viewModelScope.launch {
            val ms = telemetryMonitor.measureNetworkLatencyMs()
            showBanner(if (ms != null) "Latensi jaringan: ${ms} ms (TCP 8.8.8.8:53)" else "Ping gagal / offline")
        }
    }

    fun restoreSnapshot(snapshot: RestoreSnapshotEntity) {
        viewModelScope.launch {
            val res = optimizationEngine.restoreSnapshot(snapshot)
            showBanner(res.getOrElse { it.message ?: "Restore gagal" })
        }
    }

    fun restoreAllSystemDefaults() {
        viewModelScope.launch {
            val list = restoreSnapshots.value
            var restored = 0
            list.forEach { snap ->
                if (optimizationEngine.restoreSnapshot(snap).isSuccess) restored++
            }
            repo.clearTweaks()
            repo.setActivePreset(PerformancePreset.BALANCED.id)
            repo.setMonitoringIntervalMs(1000L)
            FloatingHudService.stop(getApplication())
            finalizeAndSaveSession()
            _isGamingModeActive.value = false
            coolingManager.deactivate("System restored to default settings")
            showBanner("System restored ($restored perubahan dikembalikan, HUD & sesi berhenti)")
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch { repo.deleteSession(id) }
    }

    fun clearAllSessions() {
        viewModelScope.launch { repo.clearSessions() }
    }

    // --- Batch App Freezer (Mode Performa) ---
    fun freezeMultipleApps(apps: List<InstalledAppItem>, mode: String = "SUSPEND") {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku terlebih dahulu untuk Mode Performa (App Freezer)")
                return@launch
            }
            val critical = gamesManager.getDynamicCriticalPackages(settings.value.selectedGamePackage)
            var count = 0
            apps.forEach { item ->
                if (item.packageName !in critical && !gamesManager.isCriticalSystemPackage(item.packageName)) {
                    val res = if (mode == "DISABLE") shizukuBridge.setPackageDisabled(item.packageName, true)
                    else shizukuBridge.setPackageSuspended(item.packageName, true)
                    if (res.isSuccess) {
                        repo.markAppFrozen(FrozenAppEntity(item.packageName, item.appName, mode))
                        count++
                    }
                }
            }
            _ramCleanLog.value = "Mode Performa AKTIF: $count/${apps.size} aplikasi dibekukan ($mode)."
            showBanner("Mode Performa aktif: $count app dibekukan ($mode)")
        }
    }

    // --- Option A: Config Manager (INI / Presets / Patches / ZIP / Auto-Scan / Custom Path) ---
    fun selectConfigTarget(targetId: String) {
        _configTargetId.value = targetId
    }

    fun getAllConfigTargets(): List<GameConfigTarget> =
        EngineConfigCatalog.targets + _customConfigTargets.value

    fun addOrUpdateCustomConfigTarget(
        packageName: String,
        label: String,
        configDir: String,
        logPath: String
    ) {
        val cleanPkg = packageName.trim()
        val cleanCfg = configDir.trim().replace('\\', '/')
        val cleanLog = logPath.trim().replace('\\', '/')
        val isSafeCfg = cleanCfg.startsWith("/storage/emulated/0/Android/data/") || cleanCfg.startsWith("/sdcard/Android/data/")
        val isSafeLog = cleanLog.isBlank() || cleanLog.startsWith("/storage/emulated/0/Android/data/") || cleanLog.startsWith("/sdcard/Android/data/")
        if (cleanPkg.isBlank() || !isSafeCfg || !isSafeLog || cleanCfg.contains("..") || cleanLog.contains("..")) {
            showBanner("Path harus berada di dalam /storage/emulated/0/Android/data/ tanpa '..'")
            return
        }
        val target = EngineConfigCatalog.buildCustomTarget(
            packageName = cleanPkg,
            label = label.ifBlank { cleanPkg },
            baseConfigDir = cleanCfg,
            logFilePath = cleanLog.ifBlank { "/storage/emulated/0/Android/data/$cleanPkg/files" }
        )
        val updated = _customConfigTargets.value
            .filterNot { it.id == target.id || it.packageName == target.packageName } + target
        _customConfigTargets.value = updated
        _configTargetId.value = target.id
        viewModelScope.launch { repo.saveCustomConfigTargets(updated) }
        _configStatusLog.value = "Target custom tersimpan permanen: ${target.label}\nConfig: ${target.baseConfigDir}\nLog: ${target.logFilePath}"
        showBanner("Target custom '${target.label}' tersimpan!")
    }

    fun scanGameConfigPaths(packageName: String, appName: String) {
        if (_configBusy.value) return
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                _configStatusLog.value = "Hubungkan Shizuku terlebih dahulu untuk auto-scan folder Android/data/$packageName."
                showBanner("Hubungkan Shizuku untuk auto-scan folder game")
                return@launch
            }
            _configBusy.value = true
            _configStatusLog.value = "Memindai /storage/emulated/0/Android/data/$packageName ..."
            val res = shizukuBridge.scanGameConfigDirs(packageName)
            _configBusy.value = false
            res.onSuccess { raw ->
                if (raw.trim() == "MISSING") {
                    _configStatusLog.value = "Folder Android/data/$packageName belum ada atau kosong. Buka game minimal sekali dulu."
                    showBanner("Folder data game belum ditemukan")
                    return@onSuccess
                }
                val lines = raw.lines().map { it.trim() }.filter { it.isNotBlank() }
                val iniFiles = lines.filter { it.startsWith("INI:") }.map { it.removePrefix("INI:") }
                val cfgDirs = lines.filter { it.startsWith("CONFIG:") }.map { it.removePrefix("CONFIG:") }
                val logFiles = lines.filter { it.startsWith("LOG:") }.map { it.removePrefix("LOG:") }

                val bestCfgDir = iniFiles.firstOrNull { it.endsWith("Engine.ini", ignoreCase = true) }
                    ?.substringBeforeLast('/')
                    ?: cfgDirs.firstOrNull { it.endsWith("/Config/Android", ignoreCase = true) }
                    ?: cfgDirs.firstOrNull()
                val bestLog = logFiles.firstOrNull { !it.contains("crash", ignoreCase = true) }
                    ?: logFiles.firstOrNull()

                if (bestCfgDir == null && bestLog == null) {
                    _configStatusLog.value = "Scan selesai untuk $appName:\nTidak ditemukan Engine.ini / folder Config / file .log.\n(Catatan: Game Unity / engine custom biasanya tidak memakai Engine.ini — gunakan CMD Downscale, Dex2OAT, Game Mode & App Freezer.)"
                    showBanner("Config Unreal/log tidak ditemukan untuk $appName")
                    return@onSuccess
                }

                val target = EngineConfigCatalog.buildCustomTarget(
                    packageName = packageName,
                    label = "$appName (Scan)",
                    baseConfigDir = bestCfgDir ?: "/storage/emulated/0/Android/data/$packageName/files",
                    logFilePath = bestLog ?: "/storage/emulated/0/Android/data/$packageName/files"
                )
                val updated = _customConfigTargets.value
                    .filterNot { it.id == target.id || it.packageName == target.packageName } + target
                _customConfigTargets.value = updated
                _configTargetId.value = target.id
                repo.saveCustomConfigTargets(updated)
                _configStatusLog.value = buildString {
                    appendLine("Scan berhasil & tersimpan permanen untuk $appName ($packageName):")
                    appendLine("• Config Dir: ${bestCfgDir ?: "(tidak ditemukan)"}")
                    appendLine("• File Log: ${bestLog ?: "(tidak ditemukan)"}")
                    if (iniFiles.size > 1 || logFiles.size > 1) {
                        appendLine("• Total terdeteksi: ${cfgDirs.size} dir, ${iniFiles.size} INI, ${logFiles.size} log")
                    }
                }
                showBanner("Auto-scan selesai: target $appName tersimpan!")
            }.onFailure { err ->
                _configStatusLog.value = "Gagal auto-scan: ${err.message}"
                showBanner("Auto-scan gagal")
            }
        }
    }

    fun updateActiveConfigText(text: String) {
        _activeConfigText.value = text
    }

    fun loadConfigFile(target: GameConfigTarget, fileType: ConfigFileType) {
        viewModelScope.launch {
            val fullPath = "${target.baseConfigDir}/${fileType.fileName}"
            if (!shizukuStatus.value.isReady) {
                _configStatusLog.value = "Shizuku belum aktif. Tidak bisa membaca $fullPath langsung."
                showBanner("Hubungkan Shizuku untuk membaca file INI game")
                return@launch
            }
            _configBusy.value = true
            val res = shizukuBridge.readGameConfigFile(fullPath)
            _configBusy.value = false
            res.onSuccess { content ->
                _activeConfigText.value = content
                _configStatusLog.value = "Berhasil membaca ${fileType.fileName} (${content.length} karakter)\nPath: $fullPath"
                showBanner("${fileType.fileName} berhasil dimuat")
            }.onFailure { err ->
                _configStatusLog.value = "Gagal membaca ${fileType.fileName}: ${err.message}\nCatatan: Android 14–16 dengan patch ketat terkadang membatasi /Android/data/."
                showBanner("Gagal baca ${fileType.fileName}")
            }
        }
    }

    fun saveConfigFile(target: GameConfigTarget, fileType: ConfigFileType, content: String, backupFirst: Boolean = false) {
        viewModelScope.launch {
            val fullPath = "${target.baseConfigDir}/${fileType.fileName}"
            if (!shizukuStatus.value.isReady) {
                _configStatusLog.value = "Shizuku belum aktif. Salin teks INI lalu tempel manual bila perlu."
                showBanner("Hubungkan Shizuku untuk menulis ${fileType.fileName}")
                return@launch
            }
            _configBusy.value = true
            if (backupFirst) {
                val old = shizukuBridge.readGameConfigFile(fullPath).getOrNull()
                if (!old.isNullOrBlank()) {
                    shizukuBridge.writeGameConfigFile("$fullPath.bak", old)
                }
            }
            val res = shizukuBridge.writeGameConfigFile(fullPath, content)
            _configBusy.value = false
            res.onSuccess { msg ->
                _activeConfigText.value = content
                _configStatusLog.value = "Tersimpan ke ${fileType.fileName}!\n$msg\nPath: $fullPath"
                showBanner("${fileType.fileName} tersimpan ke game!")
            }.onFailure { err ->
                _configStatusLog.value = "Gagal menulis ${fileType.fileName}: ${err.message}\nTips: Gunakan tombol Salin jika /Android/data/ diblokir OS."
                showBanner("Gagal menyimpan ${fileType.fileName}")
            }
        }
    }

    fun deleteConfigFile(target: GameConfigTarget, fileType: ConfigFileType) {
        viewModelScope.launch {
            val fullPath = "${target.baseConfigDir}/${fileType.fileName}"
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku untuk menghapus ${fileType.fileName}")
                return@launch
            }
            _configBusy.value = true
            val res = shizukuBridge.deleteGameConfigFile(fullPath)
            _configBusy.value = false
            res.onSuccess { msg ->
                _configStatusLog.value = "File ${fileType.fileName} dihapus ($msg)"
                showBanner("${fileType.fileName} dihapus (game akan reset ke default)")
            }.onFailure { err ->
                _configStatusLog.value = "Gagal menghapus: ${err.message}"
                showBanner("Gagal menghapus ${fileType.fileName}")
            }
        }
    }

    fun applyConfigPreset(target: GameConfigTarget, preset: ConfigPreset) {
        if (_configBusy.value) return
        viewModelScope.launch {
            _activeConfigText.value = preset.engineIniContent
            if (!shizukuStatus.value.isReady) {
                _configStatusLog.value = "Preset '${preset.title}' dimuat ke Editor.\nHubungkan Shizuku agar 3 file (Engine.ini, GameUserSettings.ini, DeviceProfiles.ini) otomatis terganti langsung."
                showBanner("Preset dimuat ke Editor (Shizuku belum aktif)")
                return@launch
            }
            _configBusy.value = true
            val dir = target.baseConfigDir
            val enginePath = "$dir/Engine.ini"
            val gusPath = "$dir/GameUserSettings.ini"
            val dpPath = "$dir/DeviceProfiles.ini"

            // Read current files once for automatic .bak backup & safe merging
            val oldEngine = shizukuBridge.readGameConfigFile(enginePath).getOrNull()
            val oldGus = shizukuBridge.readGameConfigFile(gusPath).getOrNull()
            val oldDp = shizukuBridge.readGameConfigFile(dpPath).getOrNull()

            if (!oldEngine.isNullOrBlank()) shizukuBridge.writeGameConfigFile("$enginePath.bak", oldEngine)
            if (!oldGus.isNullOrBlank()) shizukuBridge.writeGameConfigFile("$gusPath.bak", oldGus)
            if (!oldDp.isNullOrBlank()) shizukuBridge.writeGameConfigFile("$dpPath.bak", oldDp)

            // Preserve user's real [Core.System] paths and display resolution when available
            val finalEngine = WuWaConfigData.mergeCoreSystem(preset.engineIniContent, oldEngine)
            val finalGus = WuWaConfigData.preserveUserResolution(preset.gameUserSettingsIniContent, oldGus)
            val finalDp = preset.deviceProfilesIniContent

            val eRes = shizukuBridge.writeGameConfigFile(enginePath, finalEngine)
            val gRes = shizukuBridge.writeGameConfigFile(gusPath, finalGus)
            val dRes = shizukuBridge.writeGameConfigFile(dpPath, finalDp)

            _activeConfigText.value = finalEngine
            _configBusy.value = false

            val allOk = eRes.isSuccess && gRes.isSuccess && dRes.isSuccess
            if (allOk) _appliedPresetId.value = preset.id

            _configStatusLog.value = buildString {
                appendLine("Preset: ${preset.orderNumber}. ${preset.title} (backup .bak aktif)")
                appendLine("• Engine.ini: ${if (eRes.isSuccess) "OK" else "GAGAL (${eRes.exceptionOrNull()?.message})"}")
                appendLine("• GameUserSettings.ini: ${if (gRes.isSuccess) "OK" else "GAGAL (${gRes.exceptionOrNull()?.message})"}")
                append("• DeviceProfiles.ini: ${if (dRes.isSuccess) (if (finalDp.isBlank()) "OK (dikosongkan ori)" else "OK") else "GAGAL (${dRes.exceptionOrNull()?.message})"}")
            }
            showBanner(
                if (allOk) "3 file config '${preset.title}' berhasil diterapkan!"
                else "Sebagian file gagal ditulis (cek status Shizuku & folder /Android/data/)"
            )
        }
    }

    fun applyGraphicPatches(target: GameConfigTarget, selectedPatches: List<GraphicPatchItem>) {
        viewModelScope.launch {
            if (selectedPatches.isEmpty()) {
                showBanner("Centang minimal 1 patch grafis dulu")
                return@launch
            }
            val currentText = if (shizukuStatus.value.isReady) {
                shizukuBridge.readGameConfigFile("${target.baseConfigDir}/Engine.ini").getOrNull()
                    ?: _activeConfigText.value
            } else {
                _activeConfigText.value
            }
            val patched = EngineConfigCatalog.applyPatchesToIni(currentText, selectedPatches)
            _activeConfigText.value = patched
            if (!shizukuStatus.value.isReady) {
                _configStatusLog.value = "${selectedPatches.size} patch disuntikkan ke teks Editor. Hubungkan Shizuku untuk menulis ke game."
                showBanner("Patch disiapkan di Editor (hubungkan Shizuku untuk simpan)")
                return@launch
            }
            saveConfigFile(target, ConfigFileType.ENGINE, patched, backupFirst = true)
        }
    }

    fun importZipUriToGame(uri: Uri, target: GameConfigTarget) {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku terlebih dahulu untuk ekstrak ZIP ke game")
                return@launch
            }
            _configBusy.value = true
            _configStatusLog.value = "Menyalin file ZIP ke cache sementara..."
            val tempFile = withContext(Dispatchers.IO) {
                runCatching {
                    val out = File(getApplication<Application>().cacheDir, "import_config.zip")
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { output -> input.copyTo(output) }
                    } ?: return@runCatching null
                    out
                }.getOrNull()
            }
            if (tempFile == null || !tempFile.exists()) {
                _configBusy.value = false
                _configStatusLog.value = "Gagal membaca file ZIP yang dipilih."
                showBanner("Gagal membaca file ZIP")
                return@launch
            }
            val res = shizukuBridge.extractZipToGameData(tempFile.absolutePath, target.baseConfigDir)
            _configBusy.value = false
            res.onSuccess { msg ->
                _configStatusLog.value = "Ekstrak ZIP berhasil ke ${target.label}:\n$msg"
                showBanner("ZIP config berhasil diekstrak!")
            }.onFailure { err ->
                _configStatusLog.value = "Gagal ekstrak ZIP: ${err.message}"
                showBanner("Gagal ekstrak ZIP ke /Android/data/")
            }
            runCatching { tempFile.delete() }
        }
    }

    // --- Option A: CMD Downscale Resolusi Game & Restart ---
    fun applyGameDownscale(pkg: String, ratio: Float) {
        viewModelScope.launch {
            val clamped = ratio.coerceIn(0.30f, 1.00f)
            if (!shizukuStatus.value.isReady) {
                _downscaleLog.value = "Shizuku belum aktif. Perintah: cmd game set --downscale ${"%.2f".format(Locale.US, clamped)} $pkg"
                showBanner("Hubungkan Shizuku untuk menerapkan CMD Downscale")
                return@launch
            }
            val res = shizukuBridge.setGameDownscale(pkg, clamped)
            val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            val out = res.getOrElse { it.message ?: "Gagal downscale" }
            _downscaleLog.value = "[$ts] $ cmd game set --downscale ${"%.2f".format(Locale.US, clamped)} $pkg\n→ $out"
            appendShellLog("CMD Downscale ${(clamped * 100).toInt()}% untuk $pkg → $out")
            // Also persist in local profile if exists
            gameProfiles.value.firstOrNull { it.packageName == pkg }?.let { profile ->
                repo.saveGameProfile(profile.copy(downscaleFactor = clamped, updatedAt = System.currentTimeMillis()))
            }
            showBanner(if (res.isSuccess) "Downscale ${(clamped * 100).toInt()}% diterapkan!" else "Gagal downscale: $out")
        }
    }

    fun resetGameDownscale(pkg: String) {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku untuk mereset Downscale")
                return@launch
            }
            val res = shizukuBridge.resetGameDownscale(pkg)
            val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            val out = res.getOrElse { it.message ?: "Gagal reset" }
            _downscaleLog.value = "[$ts] $ cmd game set --downscale disable $pkg\n→ $out"
            gameProfiles.value.firstOrNull { it.packageName == pkg }?.let { profile ->
                repo.saveGameProfile(profile.copy(downscaleFactor = 1.0f, updatedAt = System.currentTimeMillis()))
            }
            showBanner(if (res.isSuccess) "Downscale direset ke 100%!" else "Gagal reset downscale")
        }
    }

    fun restartGame(pkg: String) {
        viewModelScope.launch {
            if (shizukuStatus.value.isReady) {
                shizukuBridge.forceStopBackgroundApp(pkg)
                delay(450)
            }
            val ok = gamesManager.launchApp(pkg)
            showBanner(if (ok) "Game dimulai ulang ($pkg)" else "Tidak dapat membuka $pkg")
        }
    }

    fun applyGameApiAndFps(pkg: String, useVulkan: Boolean, targetFps: Int) {
        viewModelScope.launch {
            val apiStr = if (useVulkan) "VULKAN" else "GLES32"
            gameProfiles.value.firstOrNull { it.packageName == pkg }?.let { existing ->
                repo.saveGameProfile(
                    existing.copy(
                        graphicsApi = apiStr,
                        targetFpsCap = targetFps,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            if (!shizukuStatus.value.isReady) {
                _downscaleLog.value = "Tersimpan lokal: $apiStr • $targetFps FPS. Hubungkan Shizuku untuk menerapkan cmd game & Engine.ini."
                showBanner("Profil API disimpan lokal (Shizuku belum aktif)")
                return@launch
            }
            val matchedProfile = gameProfiles.value.firstOrNull { it.packageName == pkg }
            val ds = matchedProfile?.downscaleFactor ?: 1.0f
            val modeCode = when (matchedProfile?.performancePreset ?: settings.value.activePreset) {
                "BATTERY_SAVER" -> 3
                "PERFORMANCE", "EXTREME_PERFORMANCE" -> 2
                else -> 1
            }
            val gRes = shizukuBridge.setGameIntervention(pkg, modeCode, ds, targetFps)
            val cfgTarget = getAllConfigTargets().firstOrNull { it.packageName == pkg }
            var iniWritten = false
            var iniMsg = "Tidak ada path Engine.ini otomatis (gunakan Auto-Scan di tab Config jika game berbasis Unreal Engine)"
            if (cfgTarget != null) {
                val oldIni = shizukuBridge.readGameConfigFile("${cfgTarget.baseConfigDir}/Engine.ini").getOrNull().orEmpty()
                val patched = EngineConfigCatalog.applyApiToIni(oldIni, useVulkan, targetFps)
                val wRes = shizukuBridge.writeGameConfigFile("${cfgTarget.baseConfigDir}/Engine.ini", patched)
                iniWritten = wRes.isSuccess
                iniMsg = wRes.getOrElse { "Gagal patch Engine.ini: ${it.message}" }
            }
            val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            _downscaleLog.value = "[$ts] API & FPS: $apiStr • $targetFps FPS\n• cmd game: ${gRes.getOrElse { it.message }}\n• INI: $iniMsg"
            val banner = when {
                gRes.isSuccess && iniWritten -> "cmd game & Engine.ini diterapkan ($apiStr • $targetFps FPS)"
                gRes.isSuccess -> "cmd game diterapkan ($targetFps FPS) • Engine.ini tidak diubah"
                iniWritten -> "Engine.ini dipatch ($apiStr • $targetFps FPS) • cmd game tidak didukung perangkat"
                else -> "Disimpan lokal saja — cmd game gagal & Engine.ini tidak ditemukan"
            }
            showBanner(banner)
        }
    }

    fun resetGameApi(pkg: String) {
        viewModelScope.launch {
            if (shizukuStatus.value.isReady) {
                val res = shizukuBridge.resetGameIntervention(pkg)
                _downscaleLog.value = "Reset Game Intervention ($pkg): ${res.getOrElse { it.message }}"
            }
            gameProfiles.value.firstOrNull { it.packageName == pkg }?.let { existing ->
                repo.saveGameProfile(existing.copy(graphicsApi = "AUTO", targetFpsCap = 0, downscaleFactor = 1.0f))
            }
            showBanner("Pengaturan Game API & FPS dikembalikan ke standar")
        }
    }

    // --- Option A: Crash Log & Thermal Diagnostics ---
    fun loadCrashLog(target: GameConfigTarget) {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                _crashLogStatus.value = "Shizuku belum aktif. Hubungkan Shizuku untuk membaca ${target.logFilePath}."
                _crashLogLines.value = emptyList()
                showBanner("Hubungkan Shizuku untuk membaca log game")
                return@launch
            }
            _crashLogStatus.value = "Membaca 150 baris terakhir dari ${target.logFilePath}..."
            val res = shizukuBridge.readGameLogTail(target.logFilePath, 150)
            res.onSuccess { raw ->
                val lines = raw.lines().filter { it.isNotBlank() }
                _crashLogLines.value = lines
                _crashLogStatus.value = if (lines.isEmpty()) "File log kosong atau belum dibuat oleh game."
                else "Menampilkan ${lines.size} baris terakhir dari ${target.label}"
            }.onFailure { err ->
                _crashLogLines.value = emptyList()
                _crashLogStatus.value = "Gagal membaca log: ${err.message}"
            }
        }
    }

    fun refreshThermalZones() {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                _thermalZonesText.value = "Shizuku belum aktif — menampilkan suhu baterai sistem saja."
                return@launch
            }
            _thermalZonesText.value = shizukuBridge.readThermalZones().orEmpty()
                .ifBlank { "Sensor thermal zone tidak terekspos pada ROM ini." }
        }
    }

    // --- Option A: App Manager ---
    fun refreshManagerApps() {
        if (isRefreshingApps) return
        isRefreshingApps = true
        viewModelScope.launch {
            try {
                _managerApps.value = gamesManager.loadAllAppsForManager()
                showBanner("Daftar aplikasi diperbarui (${_managerApps.value.size} APK)")
            } finally {
                isRefreshingApps = false
            }
        }
    }

    fun clearAppData(pkg: String, appName: String) {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku untuk Clear Data $appName")
                return@launch
            }
            val res = shizukuBridge.clearAppData(pkg)
            showBanner(if (res.isSuccess) "Data $appName dibersihkan" else "Gagal clear data: ${res.exceptionOrNull()?.message}")
        }
    }

    fun uninstallApp(pkg: String, appName: String) {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku untuk Copot $appName")
                return@launch
            }
            val res = shizukuBridge.uninstallApp(pkg, false)
            if (res.isSuccess) {
                showBanner("$appName berhasil dicopot")
                refreshManagerApps()
            } else {
                showBanner("Gagal copot $appName: ${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun batchFreezeOrThaw(apps: List<InstalledAppItem>, freeze: Boolean) {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku terlebih dahulu")
                return@launch
            }
            var ok = 0
            apps.forEach { app ->
                val res = shizukuBridge.setPackageSuspended(app.packageName, freeze)
                if (res.isSuccess) {
                    if (freeze) repo.markAppFrozen(FrozenAppEntity(app.packageName, app.appName, "SUSPEND"))
                    else repo.unmarkAppFrozen(app.packageName)
                    ok++
                }
            }
            showBanner(if (freeze) "$ok app dibekukan (Suspend)" else "$ok app dicairkan")
            refreshManagerApps()
        }
    }

    fun batchKillApps(apps: List<InstalledAppItem>) {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku terlebih dahulu")
                return@launch
            }
            var ok = 0
            apps.forEach { app ->
                if (!gamesManager.isCriticalSystemPackage(app.packageName)) {
                    if (shizukuBridge.forceStopBackgroundApp(app.packageName).isSuccess) ok++
                }
            }
            showBanner("$ok aplikasi berhasil dihentikan paksa")
        }
    }

    fun batchDex2Oat(apps: List<InstalledAppItem>, mode: String = "speed", force: Boolean = false) {
        viewModelScope.launch {
            if (!shizukuStatus.value.isReady) {
                showBanner("Hubungkan Shizuku terlebih dahulu")
                return@launch
            }
            showBanner("Menjalankan Dex2OAT ($mode) untuk ${apps.size} app...")
            var ok = 0
            apps.forEach { app ->
                if (shizukuBridge.compilePackage(app.packageName, mode, force).isSuccess) ok++
            }
            showBanner("Dex2OAT selesai: $ok/${apps.size} app berhasil ($mode)")
        }
    }

    // --- Option A: QuickShell Terminal ---
    fun runQuickShell(command: String) {
        val trimmed = command.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            _quickShellBusy.value = true
            val (viaShizuku, output) = shizukuBridge.runQuickShell(trimmed)
            val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            _quickShellHistory.update { list ->
                listOf(QuickShellEntry(trimmed, output, viaShizuku, ts)) + list.take(39)
            }
            _quickShellBusy.value = false
        }
    }

    fun clearQuickShell() {
        _quickShellHistory.value = emptyList()
    }
}
