package com.example.ui.screens.engine

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.config.GameConfigTarget
import com.example.core.device.DeviceInfoSnapshot
import com.example.core.games.InstalledAppItem
import com.example.core.telemetry.GpuHardwareInfo
import com.example.core.telemetry.TelemetryHistory
import com.example.core.telemetry.TelemetrySnapshot
import com.example.data.db.FrozenAppEntity
import com.example.data.db.GameProfileEntity
import com.example.data.db.GamingSessionEntity
import com.example.data.db.ProtectedAppEntity
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.DexOptState
import com.example.viewmodel.LiveRecordingUi

@Composable
fun EngineHubScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    telemetry: TelemetrySnapshot,
    history: TelemetryHistory,
    gpuInfo: GpuHardwareInfo,
    deviceInfo: DeviceInfoSnapshot?,
    shizukuReady: Boolean,
    gameProfiles: List<GameProfileEntity>,
    selectedGamePackage: String?,
    installedApps: List<InstalledAppItem>,
    protectedApps: List<ProtectedAppEntity>,
    frozenApps: List<FrozenAppEntity>,
    liveRecording: LiveRecordingUi,
    sessions: List<GamingSessionEntity>,
    dexOptState: DexOptState,
    downscaleLog: String,
    shellExecutionLog: String,
    ramCleanLog: String,
    crashLogLines: List<String>,
    crashLogStatus: String,
    thermalZonesText: String,
    onStartRecording: (String?) -> Unit,
    onStopRecording: () -> Unit,
    onDeleteSession: (Long) -> Unit,
    onClearAllSessions: () -> Unit,
    onKillAllSafe: () -> Unit,
    onTrimCacheSafe: () -> Unit,
    onFreezeMultiple: (List<InstalledAppItem>, String) -> Unit,
    onUnfreezeApp: (FrozenAppEntity) -> Unit,
    onUnfreezeAll: () -> Unit,
    onRunDex2Oat: (String, String, Boolean) -> Unit,
    onRunCompactDexopt: () -> Unit,
    onResetDexopt: (String) -> Unit,
    onApplyCpuPriority: (String, Boolean) -> Unit,
    onApplyDownscale: (String, Float) -> Unit,
    onResetDownscale: (String) -> Unit,
    onLaunchGamePkg: (String) -> Unit,
    onRestartGamePkg: (String) -> Unit,
    onApplyGameApiAndFps: (String, Boolean, Int) -> Unit,
    onResetGameApi: (String) -> Unit,
    onRefreshCrashLog: (GameConfigTarget) -> Unit,
    configTargets: List<GameConfigTarget>,
    onScanGamePaths: (String, String) -> Unit,
    onSaveCustomTarget: (String, String, String, String) -> Unit,
    onRefreshThermalZones: () -> Unit,
    onCopiedMessage: (String) -> Unit,
    onOpenShizuku: () -> Unit
) {
    val tabs = listOf(
        "Live & Bench",
        "CMD Downscale",
        "Dex2OAT & CPU",
        "Mode Performa",
        "Log Game & Crash",
        "Diagnosa",
        "Device"
    )
    val selectedGame = gameProfiles.firstOrNull { it.packageName == selectedGamePackage }

    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_engine_ocean_core_1798480852312)
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Ocean Blue Processor Core Hero (Ref #3 style)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(NeonCyan.copy(alpha = 0.55f), ElectricBlue.copy(alpha = 0.14f))
                    ),
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            AsyncImage(
                model = R.drawable.img_engine_ocean_core_1798480852312,
                contentDescription = "Ariel Engine Core",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to ObsidianBlack.copy(alpha = 0.90f),
                            0.55f to ObsidianBlack.copy(alpha = 0.45f),
                            1.0f to ObsidianBlack.copy(alpha = 0.18f)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            1.0f to Color(0xCC040B14)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "ARIEL ENGINE",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = com.example.ui.theme.TextPrimary,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = "Kontrol performa, downscale, Dex2OAT & diagnosa real-time",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianBlack.copy(alpha = 0.65f))
                    .border(
                        0.8.dp,
                        if (shizukuReady) com.example.ui.theme.ThermalGood.copy(alpha = 0.6f)
                        else com.example.ui.theme.ThermalWarm.copy(alpha = 0.5f),
                        RoundedCornerShape(50)
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (shizukuReady) "ENGINE READY" else "MODE TERBATAS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (shizukuReady) com.example.ui.theme.ThermalGood else com.example.ui.theme.ThermalWarm
                )
            }
        }

        val tabAccents = listOf(
            NeonCyan,
            com.example.ui.theme.AccentAmber,
            com.example.ui.theme.AccentIris,
            com.example.ui.theme.AccentEmerald,
            com.example.ui.theme.AccentAmber,
            com.example.ui.theme.AccentTeal,
            NeonCyan
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val active = idx == selectedTab
                val accent = tabAccents.getOrElse(idx) { NeonCyan }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            if (active) {
                                Brush.verticalGradient(
                                    listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.10f))
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(Color(0xFF0C2038), CarbonSurface)
                                )
                            }
                        )
                        .border(
                            width = if (active) 1.05.dp else 0.75.dp,
                            brush = Brush.verticalGradient(
                                if (active) {
                                    listOf(accent.copy(alpha = 0.85f), accent.copy(alpha = 0.30f))
                                } else {
                                    listOf(ElectricBlue.copy(alpha = 0.20f), ElectricBlue.copy(alpha = 0.05f))
                                }
                            ),
                            shape = RoundedCornerShape(13.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onSelectTab(idx)
                        }
                        .padding(horizontal = 14.dp)
                        .testTag("engine_tab_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (active) accent else TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                (fadeIn(tween(200)) + slideInHorizontally(tween(220)) { if (targetState > initialState) it / 16 else -it / 16 }) togetherWith
                    (fadeOut(tween(140)) + slideOutHorizontally(tween(160)) { if (targetState > initialState) -it / 20 else it / 20 })
            },
            label = "engineSubTab"
        ) { tabIdx ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    when (tabIdx) {
                        0 -> EngineLiveBenchTab(
                            telemetry = telemetry,
                            history = history,
                            selectedGame = selectedGame,
                            liveRecording = liveRecording,
                            sessions = sessions,
                            onStartRecording = onStartRecording,
                            onStopRecording = onStopRecording,
                            onDeleteSession = onDeleteSession,
                            onClearAllSessions = onClearAllSessions
                        )
                        1 -> EngineResApiTab(
                            gameProfiles = gameProfiles,
                            selectedGamePackage = selectedGamePackage,
                            gpuInfo = gpuInfo,
                            shizukuReady = shizukuReady,
                            downscaleLog = downscaleLog,
                            onApplyDownscale = onApplyDownscale,
                            onResetDownscale = onResetDownscale,
                            onLaunchGame = onLaunchGamePkg,
                            onRestartGame = onRestartGamePkg,
                            onApplyGameApiAndFps = onApplyGameApiAndFps,
                            onResetGameApi = onResetGameApi,
                            onJumpToDex2Oat = { onSelectTab(2) },
                            onOpenShizuku = onOpenShizuku
                        )
                        2 -> EngineDex2OatTab(
                            gameProfiles = gameProfiles,
                            selectedGamePackage = selectedGamePackage,
                            shizukuReady = shizukuReady,
                            dexOptState = dexOptState,
                            shellExecutionLog = shellExecutionLog,
                            onRunDex2Oat = onRunDex2Oat,
                            onRunCompact = onRunCompactDexopt,
                            onResetDexopt = onResetDexopt,
                            onApplyCpuPriority = onApplyCpuPriority,
                            onOpenShizuku = onOpenShizuku
                        )
                        3 -> EngineRamFreezeTab(
                            telemetry = telemetry,
                            shizukuReady = shizukuReady,
                            selectedGameName = selectedGame?.appName,
                            selectedGamePkg = selectedGame?.packageName,
                            installedApps = installedApps,
                            protectedApps = protectedApps,
                            frozenApps = frozenApps,
                            ramCleanLog = ramCleanLog,
                            onKillAllSafe = onKillAllSafe,
                            onTrimCacheSafe = onTrimCacheSafe,
                            onFreezeMultiple = onFreezeMultiple,
                            onUnfreezeApp = onUnfreezeApp,
                            onUnfreezeAll = onUnfreezeAll,
                            onOpenShizuku = onOpenShizuku
                        )
                        4 -> EngineCrashLogTab(
                            configTargets = configTargets,
                            gameProfiles = gameProfiles,
                            shizukuReady = shizukuReady,
                            logLines = crashLogLines,
                            statusText = crashLogStatus,
                            onRefreshLog = onRefreshCrashLog,
                            onScanGamePaths = onScanGamePaths,
                            onSaveCustomTarget = onSaveCustomTarget,
                            onCopiedMessage = onCopiedMessage
                        )
                        5 -> EngineDiagnosticsTab(
                            deviceInfo = deviceInfo,
                            gpuInfo = gpuInfo,
                            telemetry = telemetry,
                            shizukuReady = shizukuReady,
                            thermalZonesText = thermalZonesText,
                            onRefreshThermalZones = onRefreshThermalZones
                        )
                        else -> EngineDeviceInfoTab(
                            deviceInfo = deviceInfo,
                            telemetry = telemetry,
                            history = history
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}
