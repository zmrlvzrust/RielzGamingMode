package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.rememberPressScale
import com.example.ui.navigation.MainTab
import com.example.ui.navigation.SubRoute
import com.example.ui.screens.AboutAppScreen
import com.example.ui.screens.AppManagerScreen
import com.example.ui.screens.CVarLibraryScreen
import com.example.ui.screens.ConfigManagerScreen
import com.example.ui.screens.FrameGenScreen
import com.example.ui.screens.GamesLibraryScreen
import com.example.ui.screens.HistoryAnalyticsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.HudScreen
import com.example.ui.screens.PerAppGpuFilterScreen
import com.example.ui.screens.QuickShellScreen
import com.example.ui.screens.SettingsHubScreen
import com.example.ui.screens.ShizukuManagerScreen
import com.example.ui.screens.SmartCoolingScreen
import com.example.ui.screens.SystemRestoreScreen
import com.example.ui.screens.engine.EngineHubScreen
import com.example.ui.theme.ArielGamingTheme
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TacticalPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalCritical
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.shizukuBridge.registerListeners()
        setContent {
            ArielGamingTheme {
                ArielGamingRoot(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.setAppForeground(true)
        viewModel.refreshPermissions()
        viewModel.refreshDeviceInfo()
        viewModel.frameRateMonitor.attach(window)
    }

    override fun onPause() {
        viewModel.setAppForeground(false)
        viewModel.frameRateMonitor.detach()
        super.onPause()
    }

    override fun onDestroy() {
        viewModel.shizukuBridge.unregisterListeners()
        super.onDestroy()
    }
}

@Composable
private fun ArielGamingRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val history by viewModel.telemetryHistory.collectAsStateWithLifecycle()
    val gpuInfo by viewModel.gpuInfo.collectAsStateWithLifecycle()
    val deviceInfo by viewModel.deviceInfo.collectAsStateWithLifecycle()
    val shizukuStatus by viewModel.shizukuStatus.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val gameProfiles by viewModel.gameProfiles.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val managerApps by viewModel.managerApps.collectAsStateWithLifecycle()
    val protectedApps by viewModel.protectedApps.collectAsStateWithLifecycle()
    val frozenApps by viewModel.frozenApps.collectAsStateWithLifecycle()
    val gamingSessions by viewModel.gamingSessions.collectAsStateWithLifecycle()
    val restoreSnapshots by viewModel.restoreSnapshots.collectAsStateWithLifecycle()
    val frameGenReport by viewModel.frameGenReport.collectAsStateWithLifecycle()
    val coolingState by viewModel.coolingState.collectAsStateWithLifecycle()
    val liveRecordingUi by viewModel.liveRecordingUi.collectAsStateWithLifecycle()
    val dexOptState by viewModel.dexOptState.collectAsStateWithLifecycle()
    val isGamingModeActive by viewModel.isGamingModeActive.collectAsStateWithLifecycle()
    val isHudRunning by viewModel.isHudRunning.collectAsStateWithLifecycle()
    val optimizationReport by viewModel.lastOptimizationReport.collectAsStateWithLifecycle()
    val hasOverlayPermission by viewModel.hasOverlayPermission.collectAsStateWithLifecycle()
    val hasUsageStatsPermission by viewModel.hasUsageStatsPermission.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val isSuperLowRamActive by viewModel.isSuperLowRamActive.collectAsStateWithLifecycle()
    val postMatchReport by viewModel.postMatchReport.collectAsStateWithLifecycle()

    // Option A flows
    val configTargetId by viewModel.configTargetId.collectAsStateWithLifecycle()
    val customConfigTargets by viewModel.customConfigTargets.collectAsStateWithLifecycle()
    val allConfigTargets = remember(customConfigTargets) {
        com.example.core.config.EngineConfigCatalog.targets + customConfigTargets
    }
    val activeConfigText by viewModel.activeConfigText.collectAsStateWithLifecycle()
    val configStatusLog by viewModel.configStatusLog.collectAsStateWithLifecycle()
    val configBusy by viewModel.configBusy.collectAsStateWithLifecycle()
    val appliedPresetId by viewModel.appliedPresetId.collectAsStateWithLifecycle()
    val downscaleLog by viewModel.downscaleLog.collectAsStateWithLifecycle()
    val shellExecutionLog by viewModel.shellExecutionLog.collectAsStateWithLifecycle()
    val ramCleanLog by viewModel.ramCleanLog.collectAsStateWithLifecycle()
    val crashLogLines by viewModel.crashLogLines.collectAsStateWithLifecycle()
    val crashLogStatus by viewModel.crashLogStatus.collectAsStateWithLifecycle()
    val thermalZonesText by viewModel.thermalZonesText.collectAsStateWithLifecycle()
    val quickShellHistory by viewModel.quickShellHistory.collectAsStateWithLifecycle()
    val quickShellBusy by viewModel.quickShellBusy.collectAsStateWithLifecycle()

    var currentTabName by rememberSaveable { mutableStateOf(MainTab.HOME.name) }
    val currentTab = runCatching { MainTab.valueOf(currentTabName) }.getOrDefault(MainTab.HOME)
    var engineTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var activeSubRoute by remember { mutableStateOf<SubRoute?>(null) }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val requestNotificationsIfNeeded = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val openOverlaySettings = {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
        Unit
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearBanner()
        }
    }

    val selectedGame = gameProfiles.firstOrNull { it.packageName == settings.selectedGamePackage }
    val shizukuDotColor = when {
        shizukuStatus.isReady -> ThermalGood
        shizukuStatus.isRunning -> ThermalWarm
        else -> ThermalCritical
    }

    val jumpToEngine: (Int) -> Unit = { idx ->
        engineTabIndex = idx
        activeSubRoute = null
        currentTabName = MainTab.ENGINE.name
    }

    // Thermal-reactive ambient wash: calmly reflects actual battery temperature
    val thermalAuraTarget by animateColorAsState(
        targetValue = when {
            telemetry.batteryTempC >= 43f -> ThermalCritical
            telemetry.batteryTempC >= 39.5f -> ThermalWarm
            telemetry.batteryTempC >= 35f -> ElectricBlue
            else -> NeonCyan
        },
        animationSpec = tween(durationMillis = 1200),
        label = "thermalAuraColor"
    )
    val infiniteAura = rememberInfiniteTransition(label = "sapphireAura")
    val auraPulse by infiniteAura.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6800, easing = LinearEasing), RepeatMode.Reverse),
        label = "auraPulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        thermalAuraTarget.copy(alpha = 0.20f + auraPulse * 0.07f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.02f),
                    radius = size.maxDimension * 0.68f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        com.example.ui.theme.NeonCyanDim.copy(alpha = 0.16f + (1f - auraPulse) * 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.88f),
                    radius = size.maxDimension * 0.58f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        com.example.ui.theme.AccentEmerald.copy(alpha = 0.08f + auraPulse * 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.10f, size.height * 0.52f),
                    radius = size.maxDimension * 0.46f
                )
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTabletWide = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout),
                bottomBar = {
                    val showDock = !isTabletWide && (activeSubRoute == null || activeSubRoute == SubRoute.QuickShell)
                    if (showDock) {
                        FloatingBottomDockWithTerminal(
                            currentTab = currentTab,
                            isTerminalActive = activeSubRoute == SubRoute.QuickShell,
                            onSelectTab = {
                                activeSubRoute = null
                                currentTabName = it.name
                            },
                            onTapQuickShell = {
                                activeSubRoute = if (activeSubRoute == SubRoute.QuickShell) null else SubRoute.QuickShell
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .then(
                            if (isTabletWide) Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            else Modifier
                        )
                ) {
                    if (isTabletWide && activeSubRoute == null) {
                        FloatingConsoleRail(
                            currentTab = currentTab,
                            shizukuDotColor = shizukuDotColor,
                            onSelectTab = { currentTabName = it.name },
                            onTapQuickShell = { activeSubRoute = SubRoute.QuickShell },
                            onTapShizuku = { activeSubRoute = SubRoute.ShizukuManager },
                            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        AnimatedContent(
                            targetState = activeSubRoute to currentTab,
                            transitionSpec = {
                                (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 16 }) togetherWith
                                    (fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { -it / 22 })
                            },
                            label = "portraitNavTransition"
                        ) { (subRoute, tab) ->
                            when (subRoute) {
                                SubRoute.QuickShell -> QuickShellScreen(
                                    shizukuReady = shizukuStatus.isReady,
                                    history = quickShellHistory,
                                    busy = quickShellBusy,
                                    onExecute = { viewModel.runQuickShell(it) },
                                    onClear = { viewModel.clearQuickShell() },
                                    onCopiedMessage = { viewModel.showBanner(it) },
                                    onBack = { activeSubRoute = null }
                                )
                                SubRoute.FrameGen -> {
                                    BackHandler { activeSubRoute = null }
                                    Column(Modifier.fillMaxSize()) {
                                        SubScreenTopBar(
                                            title = "FrameGen Preview",
                                            subtitle = "Probe hardware asli & simulasi jeda interpolasi",
                                            onBack = { activeSubRoute = null }
                                        )
                                        FrameGenScreen(
                                            report = frameGenReport,
                                            fgSettings = settings.frameGenSettings,
                                            telemetry = telemetry,
                                            onUpdateSettings = { viewModel.updateFrameGenSettings(it) }
                                        )
                                    }
                                }
                                SubRoute.GamesLibrary -> {
                                    BackHandler { activeSubRoute = null }
                                    Column(Modifier.fillMaxSize()) {
                                        SubScreenTopBar(
                                            title = "Game Library & Launcher",
                                            subtitle = "Profil game terdeteksi & peluncur cepat",
                                            onBack = { activeSubRoute = null }
                                        )
                                        GamesLibraryScreen(
                                            gameProfiles = gameProfiles,
                                            installedApps = installedApps,
                                            selectedGamePackage = settings.selectedGamePackage,
                                            onSelectGame = { viewModel.selectGame(it) },
                                            onAddGameProfile = { viewModel.addOrUpdateGameProfile(it) },
                                            onRemoveGameProfile = { viewModel.removeGameProfile(it) },
                                            onLaunchGame = {
                                                requestNotificationsIfNeeded()
                                                viewModel.launchGame(it)
                                            },
                                            onOpenResApi = { pkg ->
                                                viewModel.selectGame(pkg)
                                                jumpToEngine(1)
                                            }
                                        )
                                    }
                                }
                                SubRoute.ShizukuManager -> ShizukuManagerScreen(
                                    status = shizukuStatus,
                                    onConnect = { viewModel.shizukuBridge.connect() },
                                    onRequestPermission = { viewModel.shizukuBridge.requestPermission() },
                                    onReconnect = { viewModel.shizukuBridge.reconnect() },
                                    onDisconnect = { viewModel.shizukuBridge.disconnect() },
                                    onRefresh = { viewModel.shizukuBridge.refreshStatus() },
                                    onBack = { activeSubRoute = null }
                                )
                                SubRoute.SmartCooling -> SmartCoolingScreen(
                                    coolingState = coolingState,
                                    coolingConfig = settings.coolingConfig,
                                    telemetry = telemetry,
                                    onActivateCooling = { mode ->
                                        requestNotificationsIfNeeded()
                                        viewModel.activateCooling(mode)
                                    },
                                    onDeactivateCooling = { viewModel.deactivateCooling() },
                                    onUpdateConfig = { viewModel.updateCoolingConfig(it) },
                                    onBack = { activeSubRoute = null }
                                )
                                SubRoute.FloatingHud -> HudScreen(
                                    hudConfig = settings.hudConfig,
                                    telemetry = telemetry,
                                    history = history,
                                    hasOverlayPermission = hasOverlayPermission,
                                    isHudRunning = isHudRunning,
                                    onRequestOverlayPermission = openOverlaySettings,
                                    onToggleHud = {
                                        requestNotificationsIfNeeded()
                                        viewModel.toggleHudOverlay()
                                    },
                                    onUpdateConfig = { viewModel.updateHudConfig(it) },
                                    onToggleDnd = { viewModel.toggleDndQuick(it) },
                                    onToggleStabilization = { viewModel.toggleImageStabilization(it) },
                                    onToggleNetworkBoost = { viewModel.toggleNetworkBoostQuick() },
                                    onQuickCleanRam = { viewModel.quickCleanRamFromPanel() },
                                    onOpenGpuFilterLab = { activeSubRoute = SubRoute.GpuFilterLab },
                                    onBack = { activeSubRoute = null }
                                )
                                SubRoute.GpuFilterLab -> PerAppGpuFilterScreen(
                                    gameProfiles = gameProfiles,
                                    selectedGamePackage = settings.selectedGamePackage,
                                    shizukuStatus = shizukuStatus,
                                    onSaveProfile = { profile, applyViaShizuku ->
                                        viewModel.applyPerGameGpuProfile(profile, applyViaShizuku)
                                    },
                                    onOpenShizuku = { activeSubRoute = SubRoute.ShizukuManager },
                                    onBack = { activeSubRoute = null }
                                )
                                SubRoute.CVarLibrary -> CVarLibraryScreen(
                                    onCopiedMessage = { viewModel.showBanner(it) },
                                    onBack = { activeSubRoute = null }
                                )
                                SubRoute.HistoryAnalytics -> HistoryAnalyticsScreen(
                                    sessions = gamingSessions,
                                    onDeleteSession = { viewModel.deleteSession(it) },
                                    onClearAll = { viewModel.clearAllSessions() },
                                    onBack = { activeSubRoute = null }
                                )
                                SubRoute.SystemRestore -> SystemRestoreScreen(
                                    snapshots = restoreSnapshots,
                                    shizukuReady = shizukuStatus.isReady,
                                    onRestoreSnapshot = { viewModel.restoreSnapshot(it) },
                                    onRestoreAll = { viewModel.restoreAllSystemDefaults() },
                                    onOpenShizuku = { activeSubRoute = SubRoute.ShizukuManager },
                                    onBack = { activeSubRoute = null }
                                )
                                SubRoute.AboutApp -> AboutAppScreen(
                                    onOpenShizukuGuide = { activeSubRoute = SubRoute.ShizukuManager },
                                    onBack = { activeSubRoute = null }
                                )
                                null -> when (tab) {
                                    MainTab.HOME -> HomeDashboardScreen(
                                        telemetry = telemetry,
                                        history = history,
                                        gpuInfo = gpuInfo,
                                        shizukuStatus = shizukuStatus,
                                        activePresetId = settings.activePreset,
                                        isGamingModeActive = isGamingModeActive,
                                        isHudRunning = isHudRunning,
                                        selectedGame = selectedGame,
                                        coolingActive = coolingState.isActive,
                                        liveRecording = liveRecordingUi,
                                        optimizationReport = optimizationReport,
                                        autoDetectGameEnabled = settings.autoDetectGameEnabled,
                                        superLowRamMode = settings.superLowRamMode,
                                        isSuperLowRamActive = isSuperLowRamActive,
                                        onToggleAutoDetectGame = { viewModel.setAutoDetectGameEnabled(it) },
                                        onToggleSuperLowRam = { viewModel.setSuperLowRamMode(it) },
                                        onActivateGamingMode = {
                                            requestNotificationsIfNeeded()
                                            viewModel.activateGamingMode()
                                        },
                                        onStopGamingMode = { viewModel.stopGamingMode() },
                                        onToggleRecord = {
                                            if (liveRecordingUi.isRecording) viewModel.stopFpsRecording()
                                            else viewModel.startFpsRecording()
                                        },
                                        onSelectPreset = { viewModel.selectPreset(it) },
                                        onOpenSubRoute = { activeSubRoute = it },
                                        onOpenEngineTab = jumpToEngine,
                                        onOpenGamesTab = { activeSubRoute = SubRoute.GamesLibrary },
                                        onDismissReport = { viewModel.dismissReport() }
                                    )
                                    MainTab.CONFIG -> ConfigManagerScreen(
                                        deviceInfo = deviceInfo,
                                        batteryTempC = telemetry.batteryTempC,
                                        shizukuReady = shizukuStatus.isReady,
                                        configTargets = allConfigTargets,
                                        gameProfiles = gameProfiles,
                                        configTargetId = configTargetId,
                                        activeConfigText = activeConfigText,
                                        configStatusLog = configStatusLog,
                                        configBusy = configBusy,
                                        appliedPresetId = appliedPresetId,
                                        onSelectTarget = { viewModel.selectConfigTarget(it) },
                                        onScanGamePaths = { pkg, name -> viewModel.scanGameConfigPaths(pkg, name) },
                                        onSaveCustomTarget = { pkg, lbl, cfg, log ->
                                            viewModel.addOrUpdateCustomConfigTarget(pkg, lbl, cfg, log)
                                        },
                                        onUpdateText = { viewModel.updateActiveConfigText(it) },
                                        onLoadFile = { t, f -> viewModel.loadConfigFile(t, f) },
                                        onSaveFile = { t, f, txt, bak -> viewModel.saveConfigFile(t, f, txt, bak) },
                                        onDeleteFile = { t, f -> viewModel.deleteConfigFile(t, f) },
                                        onApplyPreset = { t, p -> viewModel.applyConfigPreset(t, p) },
                                        onApplyPatches = { t, list -> viewModel.applyGraphicPatches(t, list) },
                                        onImportZipUri = { uri, t -> viewModel.importZipUriToGame(uri, t) },
                                        onCopiedMessage = { viewModel.showBanner(it) },
                                        onOpenShizuku = { activeSubRoute = SubRoute.ShizukuManager }
                                    )
                                    MainTab.ENGINE -> EngineHubScreen(
                                        selectedTab = engineTabIndex,
                                        onSelectTab = { engineTabIndex = it },
                                        telemetry = telemetry,
                                        history = history,
                                        gpuInfo = gpuInfo,
                                        deviceInfo = deviceInfo,
                                        shizukuReady = shizukuStatus.isReady,
                                        gameProfiles = gameProfiles,
                                        selectedGamePackage = settings.selectedGamePackage,
                                        installedApps = installedApps,
                                        protectedApps = protectedApps,
                                        frozenApps = frozenApps,
                                        liveRecording = liveRecordingUi,
                                        sessions = gamingSessions,
                                        dexOptState = dexOptState,
                                        downscaleLog = downscaleLog,
                                        shellExecutionLog = shellExecutionLog,
                                        ramCleanLog = ramCleanLog,
                                        crashLogLines = crashLogLines,
                                        crashLogStatus = crashLogStatus,
                                        thermalZonesText = thermalZonesText,
                                        onStartRecording = { viewModel.startFpsRecording(it) },
                                        onStopRecording = { viewModel.stopFpsRecording() },
                                        onDeleteSession = { viewModel.deleteSession(it) },
                                        onClearAllSessions = { viewModel.clearAllSessions() },
                                        onKillAllSafe = { viewModel.runExtremeRamClean() },
                                        onTrimCacheSafe = { viewModel.runSafeCacheTrim() },
                                        onFreezeMultiple = { apps, mode -> viewModel.freezeMultipleApps(apps, mode) },
                                        onUnfreezeApp = { viewModel.unfreezeApp(it) },
                                        onUnfreezeAll = { viewModel.unfreezeAllApps() },
                                        onRunDex2Oat = { pkg, mode, force -> viewModel.runDex2Oat(pkg, mode, force) },
                                        onRunCompactDexopt = { viewModel.runCompactDexopt() },
                                        onResetDexopt = { viewModel.resetDexopt(it) },
                                        onApplyCpuPriority = { pkg, max -> viewModel.applyCpuPriorityAndGameMode(pkg, max) },
                                        onApplyDownscale = { pkg, ratio -> viewModel.applyGameDownscale(pkg, ratio) },
                                        onResetDownscale = { pkg -> viewModel.resetGameDownscale(pkg) },
                                        onLaunchGamePkg = { pkg -> viewModel.gamesManager.launchApp(pkg) },
                                        onRestartGamePkg = { pkg -> viewModel.restartGame(pkg) },
                                        onApplyGameApiAndFps = { pkg, vk, fps -> viewModel.applyGameApiAndFps(pkg, vk, fps) },
                                        onResetGameApi = { pkg -> viewModel.resetGameApi(pkg) },
                                        onRefreshCrashLog = { t -> viewModel.loadCrashLog(t) },
                                        configTargets = allConfigTargets,
                                        onScanGamePaths = { pkg, name -> viewModel.scanGameConfigPaths(pkg, name) },
                                        onSaveCustomTarget = { pkg, lbl, cfg, log ->
                                            viewModel.addOrUpdateCustomConfigTarget(pkg, lbl, cfg, log)
                                        },
                                        onRefreshThermalZones = { viewModel.refreshThermalZones() },
                                        onCopiedMessage = { viewModel.showBanner(it) },
                                        onOpenShizuku = { activeSubRoute = SubRoute.ShizukuManager }
                                    )
                                    MainTab.APPS -> AppManagerScreen(
                                        apps = managerApps,
                                        frozenApps = frozenApps,
                                        shizukuReady = shizukuStatus.isReady,
                                        onRefresh = { viewModel.refreshManagerApps() },
                                        onLaunchApp = { viewModel.gamesManager.launchApp(it) },
                                        onOpenAppInfo = { viewModel.gamesManager.openAppInfoSettings(it) },
                                        onClearData = { pkg, name -> viewModel.clearAppData(pkg, name) },
                                        onUninstall = { pkg, name -> viewModel.uninstallApp(pkg, name) },
                                        onFreezeOrThawSingle = { item, freeze ->
                                            viewModel.batchFreezeOrThaw(listOf(item), freeze)
                                        },
                                        onDex2OatSingle = { pkg -> viewModel.runDex2Oat(pkg, "speed", false) },
                                        onBatchFreeze = { list, freeze -> viewModel.batchFreezeOrThaw(list, freeze) },
                                        onBatchKill = { list -> viewModel.batchKillApps(list) },
                                        onBatchDex2Oat = { list -> viewModel.batchDex2Oat(list, "speed", false) },
                                        onCopiedMessage = { viewModel.showBanner(it) },
                                        onOpenShizuku = { activeSubRoute = SubRoute.ShizukuManager }
                                    )
                                    MainTab.TOOLS -> SettingsHubScreen(
                                        shizukuStatus = shizukuStatus,
                                        hasOverlayPermission = hasOverlayPermission,
                                        hasUsageStatsPermission = hasUsageStatsPermission,
                                        sessionCount = gamingSessions.size,
                                        snapshotCount = restoreSnapshots.size,
                                        isCheckingUpdate = isCheckingUpdate,
                                        onCheckUpdate = { viewModel.checkForAppUpdate(manual = true) },
                                        onOpenSubRoute = { activeSubRoute = it }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        availableUpdate?.let { updateInfo ->
            UpdateAvailableDialog(
                info = updateInfo,
                onDownload = {
                    val url = updateInfo.downloadUrl
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    val opened = runCatching { context.startActivity(intent) }.isSuccess
                    if (!opened) {
                        viewModel.showBanner("Tidak dapat membuka browser untuk link update")
                    }
                    viewModel.dismissUpdateDialog()
                },
                onDismiss = { viewModel.dismissUpdateDialog() }
            )
        }

        postMatchReport?.let { report ->
            PostMatchReportDialog(
                report = report,
                onOpenHistory = {
                    viewModel.dismissPostMatchReport()
                    activeSubRoute = SubRoute.HistoryAnalytics
                },
                onDismiss = { viewModel.dismissPostMatchReport() }
            )
        }
    }
}

/**
 * Floating glass pill dock (5 main icons) + detached circular glowing QuickShell button on the right,
 * inspired directly by the attached reference screenshot and tuned to Electric Sapphire Blue!
 */
@Composable
private fun FloatingBottomDockWithTerminal(
    currentTab: MainTab,
    isTerminalActive: Boolean,
    onSelectTab: (MainTab) -> Unit,
    onTapQuickShell: () -> Unit
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Luxury frosted obsidian dock pill
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0E253F).copy(alpha = 0.96f),
                            CarbonSurface.copy(alpha = 0.97f),
                            Color(0xFF050F1D).copy(alpha = 0.98f)
                        )
                    )
                )
                .border(
                    width = 0.95.dp,
                    brush = Brush.verticalGradient(
                        listOf(NeonCyan.copy(alpha = 0.34f), ElectricBlue.copy(alpha = 0.08f))
                    ),
                    shape = RoundedCornerShape(30.dp)
                )
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = !isTerminalActive && currentTab == tab
                val tabAccent = when (tab) {
                    MainTab.HOME -> NeonCyan
                    MainTab.CONFIG -> com.example.ui.theme.AccentEmerald
                    MainTab.ENGINE -> com.example.ui.theme.AccentAmber
                    MainTab.APPS -> com.example.ui.theme.AccentIris
                    MainTab.TOOLS -> com.example.ui.theme.AccentTeal
                }
                val interaction = remember { MutableInteractionSource() }
                val pressScale = rememberPressScale(interaction)
                val bg by animateColorAsState(
                    if (selected) tabAccent.copy(alpha = 0.16f) else Color.Transparent,
                    spring(),
                    label = "dockBg"
                )
                val tint by animateColorAsState(
                    if (selected) tabAccent else TextMuted,
                    spring(),
                    label = "dockTint"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .scale(pressScale)
                        .clip(RoundedCornerShape(22.dp))
                        .background(bg)
                        .then(
                            if (selected) Modifier.border(0.7.dp, tabAccent.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                            else Modifier
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = androidx.compose.material3.ripple(color = tabAccent.copy(alpha = 0.22f)),
                            onClick = {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                        )
                        .padding(vertical = 8.dp)
                        .testTag("nav_tab_${tab.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(21.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(width = if (selected) 16.dp else 4.dp, height = 2.5.dp)
                            .clip(CircleShape)
                            .background(if (selected) tabAccent else Color.Transparent)
                    )
                }
            }
        }

        // Detached QuickShell orbital glowing button
        val termInteraction = remember { MutableInteractionSource() }
        val termScale = rememberPressScale(termInteraction)
        Box(
            modifier = Modifier
                .scale(termScale)
                .size(56.dp)
                .clip(CircleShape)
                .background(
                    if (isTerminalActive) {
                        Brush.linearGradient(listOf(NeonCyan, com.example.ui.theme.NeonCyanDim))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xFF0F2B49), CarbonSurface))
                    }
                )
                .border(
                    width = 1.05.dp,
                    brush = Brush.verticalGradient(
                        if (isTerminalActive) listOf(Color.White.copy(alpha = 0.72f), NeonCyan)
                        else listOf(NeonCyan.copy(alpha = 0.76f), ElectricBlue.copy(alpha = 0.24f))
                    ),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = termInteraction,
                    indication = androidx.compose.material3.ripple(color = NeonCyan.copy(alpha = 0.25f)),
                    onClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onTapQuickShell()
                    }
                )
                .testTag("dock_quickshell_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Terminal,
                contentDescription = "QuickShell Terminal",
                tint = if (isTerminalActive) ObsidianBlack else NeonCyan,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun FloatingConsoleRail(
    currentTab: MainTab,
    shizukuDotColor: Color,
    onSelectTab: (MainTab) -> Unit,
    onTapQuickShell: () -> Unit,
    onTapShizuku: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(76.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    listOf(ElevatedCarbon.copy(alpha = 0.92f), CarbonSurface.copy(alpha = 0.94f))
                )
            )
            .border(1.dp, GlassStroke, RoundedCornerShape(26.dp))
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.25f), ElectricBlue.copy(alpha = 0.14f))))
                .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("A", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NeonCyan)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            MainTab.entries.forEach { tab ->
                val selected = currentTab == tab
                val tintColor by animateColorAsState(if (selected) NeonCyan else TextMuted, spring(), label = "railTint")
                Column(
                    modifier = Modifier
                        .size(width = 60.dp, height = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) NeonCyan.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .testTag("nav_tab_${tab.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = tintColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) TextPrimary else TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ElectricBlue.copy(alpha = 0.2f))
                    .border(1.dp, NeonCyan.copy(alpha = 0.5f), CircleShape)
                    .clickable(onClick = onTapQuickShell),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Terminal, contentDescription = "QuickShell", tint = NeonCyan, modifier = Modifier.size(20.dp))
            }
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onTapShizuku),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(shizukuDotColor.copy(alpha = 0.18f))
                    .border(1.dp, shizukuDotColor.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(shizukuDotColor))
            }
        }
    }
}

@Composable
private fun UpdateAvailableDialog(
    info: com.example.core.update.AppUpdateInfo,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val cardShape = RoundedCornerShape(24.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0E2945),
                            CarbonSurface,
                            Color(0xFF061322)
                        )
                    )
                )
                .border(
                    1.1.dp,
                    Brush.verticalGradient(
                        listOf(NeonCyan.copy(alpha = 0.65f), ElectricBlue.copy(alpha = 0.22f))
                    ),
                    cardShape
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(NeonCyan.copy(alpha = 0.16f))
                        .border(0.9.dp, NeonCyan.copy(alpha = 0.48f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = "Update Tersedia",
                        tint = NeonCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Update Tersedia",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} → v${info.latestVersion}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = NeonCyan
                    )
                }
            }

            if (info.title.isNotBlank()) {
                Text(
                    text = info.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
            }

            val notes = info.changelog.ifBlank {
                if (info.hasDirectApk) "File APK terbaru siap diunduh dari GitHub Releases."
                else "Rilis terbaru tersedia di halaman GitHub Releases."
            }.take(800)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 180.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianBlack.copy(alpha = 0.55f))
                    .border(0.75.dp, GlassStroke, RoundedCornerShape(14.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("update_dialog_later_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GlassStroke)
                ) {
                    Text("Nanti", color = TextSecondary)
                }
                Button(
                    onClick = onDownload,
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 48.dp)
                        .testTag("update_dialog_download_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = ObsidianBlack
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Download",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PostMatchReportDialog(
    report: com.example.viewmodel.PostMatchReport,
    onOpenHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = report.session
    val prev = report.previousSession
    val durationMin = s.durationSeconds / 60L
    val durationSec = s.durationSeconds % 60L
    val durationText = if (durationMin > 0L) "${durationMin}m ${durationSec}d" else "${durationSec}d"
    val fpsDelta = if (s.avgFps != null && prev?.avgFps != null) s.avgFps - prev.avgFps else null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val cardShape = RoundedCornerShape(24.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0E2945),
                            CarbonSurface,
                            Color(0xFF061322)
                        )
                    )
                )
                .border(
                    1.1.dp,
                    Brush.verticalGradient(
                        listOf(NeonCyan.copy(alpha = 0.65f), ElectricBlue.copy(alpha = 0.22f))
                    ),
                    cardShape
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "RINGKASAN PERFORMA",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan
                    )
                    Text(
                        text = s.gameName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Durasi $durationText • Preset ${s.presetUsed}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                if (fpsDelta != null) {
                    val isUp = fpsDelta >= 0f
                    val deltaColor = if (isUp) ThermalGood else ThermalCritical
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(deltaColor.copy(alpha = 0.16f))
                            .border(0.9.dp, deltaColor.copy(alpha = 0.5f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "${if (isUp) "+" else ""}${"%.1f".format(fpsDelta)} FPS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = deltaColor
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportStatTile(
                    label = "AVG FPS",
                    value = s.avgFps?.let { "${"%.1f".format(it)}" } ?: "N/A",
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                ReportStatTile(
                    label = "1% LOW",
                    value = s.onePercentLowFps?.let { "${"%.1f".format(it)}" } ?: "N/A",
                    accent = ElectricBlue,
                    modifier = Modifier.weight(1f)
                )
                ReportStatTile(
                    label = "MIN / MAX",
                    value = if (s.minFps != null && s.maxFps != null) "${s.minFps.toInt()}/${s.maxFps.toInt()}" else "N/A",
                    accent = ThermalGood,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportStatTile(
                    label = "SUHU PUNCAK",
                    value = "${"%.1f".format(s.peakTempC)}°C",
                    accent = if (s.peakTempC >= 42f) ThermalCritical else ThermalWarm,
                    modifier = Modifier.weight(1f)
                )
                ReportStatTile(
                    label = "AVG RAM",
                    value = "${s.avgRamPercent.toInt()}%",
                    accent = if (s.avgRamPercent >= 85f) ThermalCritical else NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                ReportStatTile(
                    label = "DAYA",
                    value = s.estimatedAvgPowerW?.let { "${"%.1f".format(it)}W" } ?: "N/A",
                    accent = TacticalPurple,
                    modifier = Modifier.weight(1f)
                )
            }

            if (prev != null) {
                Text(
                    text = "Dibanding sesi ${s.gameName} sebelumnya (${prev.avgFps?.let { "${"%.1f".format(it)} FPS" } ?: "FPS N/A"}, puncak ${"%.1f".format(prev.peakTempC)}°C).",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenHistory,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("post_match_history_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GlassStroke)
                ) {
                    Text("Riwayat", color = TextPrimary)
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 48.dp)
                        .testTag("post_match_close_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = ObsidianBlack
                    )
                ) {
                    Text("Selesai", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ReportStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianBlack.copy(alpha = 0.55f))
            .border(0.8.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1
        )
    }
}

