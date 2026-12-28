package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.optimization.OptimizationReport
import com.example.core.optimization.PerformancePreset
import com.example.core.shizuku.ShizukuStatus
import com.example.core.telemetry.GpuHardwareInfo
import com.example.core.telemetry.TelemetryHistory
import com.example.core.telemetry.TelemetrySnapshot
import com.example.data.db.GameProfileEntity
import com.example.ui.components.CyberCard
import com.example.ui.components.GroupedListCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LiveSparklineChart
import com.example.ui.components.NeonActionButton
import com.example.ui.components.RollingNumberText
import com.example.ui.components.SectionOverline
import com.example.ui.components.StatusPill
import com.example.ui.components.rememberPressScale
import com.example.ui.components.thermalColorFor
import com.example.ui.navigation.SubRoute
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentIris
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SurfaceSelected
import com.example.ui.theme.TacticalPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalCritical
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm
import com.example.viewmodel.LiveRecordingUi

@Composable
fun HomeDashboardScreen(
    telemetry: TelemetrySnapshot,
    history: TelemetryHistory,
    gpuInfo: GpuHardwareInfo,
    shizukuStatus: ShizukuStatus,
    activePresetId: String,
    isGamingModeActive: Boolean,
    isHudRunning: Boolean,
    selectedGame: GameProfileEntity?,
    coolingActive: Boolean,
    liveRecording: LiveRecordingUi,
    optimizationReport: OptimizationReport?,
    onActivateGamingMode: () -> Unit,
    onStopGamingMode: () -> Unit,
    onToggleRecord: () -> Unit,
    onSelectPreset: (PerformancePreset) -> Unit,
    onOpenSubRoute: (SubRoute) -> Unit,
    onOpenEngineTab: (Int) -> Unit,
    onOpenGamesTab: () -> Unit,
    onDismissReport: () -> Unit
) {
    val activePreset = PerformancePreset.fromId(activePresetId)
    val thermalColor = thermalColorFor(telemetry.thermalLevel.label)
    var showTrendChart by remember { mutableStateOf(false) }

    val shizukuColor = when {
        shizukuStatus.isReady -> ThermalGood
        shizukuStatus.isRunning -> ThermalWarm
        else -> TextMuted
    }
    val shizukuLabel = when {
        shizukuStatus.isReady -> "SHIZUKU AKTIF"
        shizukuStatus.isRunning -> "IZIN SHIZUKU"
        shizukuStatus.isInstalled -> "OFFLINE"
        else -> "TANPA SHIZUKU"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Minimal Editorial Top Header
            item {
                EditorialTopBar(
                    isGamingModeActive = isGamingModeActive,
                    isHudRunning = isHudRunning,
                    shizukuLabel = shizukuLabel,
                    shizukuColor = shizukuColor,
                    onOpenShizuku = { onOpenSubRoute(SubRoute.ShizukuManager) }
                )
            }

            // 2. Unified Hero Cockpit (Target + Giant FPS + Hairline Telemetry + CTA + REC)
            item {
                UnifiedCockpitPanel(
                    telemetry = telemetry,
                    history = history,
                    gpuInfo = gpuInfo,
                    thermalColor = thermalColor,
                    selectedGame = selectedGame,
                    isGamingModeActive = isGamingModeActive,
                    liveRecording = liveRecording,
                    onActivateGamingMode = onActivateGamingMode,
                    onStopGamingMode = onStopGamingMode,
                    onToggleRecord = onToggleRecord,
                    onOpenGamesTab = onOpenGamesTab
                )
            }

            // Conditional Thermal Warning (only when warm/hot/cooling)
            item {
                AnimatedVisibility(visible = coolingActive || telemetry.batteryTempC >= 40f) {
                    ThermalAlertStrip(
                        coolingActive = coolingActive,
                        tempC = telemetry.batteryTempC,
                        onOpenCooling = { onOpenSubRoute(SubRoute.SmartCooling) }
                    )
                }
            }

            // 3. Clean Preset Selector Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionOverline(
                        title = "Profil Performa",
                        trailing = activePreset.tagline
                    )
                    ModeSelectorStrip(
                        activePresetId = activePresetId,
                        onSelectPreset = onSelectPreset
                    )
                }
            }

            // 4. Primary Action Bento Grid (2x2 clean tonal tiles, zero border noise)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionOverline(title = "Aksi Utama", trailing = "Akses cepat")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BentoActionTile(
                            title = "Downscale & API",
                            subtitle = "CMD & Vulkan",
                            icon = Icons.Filled.AspectRatio,
                            accent = AccentAmber,
                            onClick = { onOpenEngineTab(1) },
                            testTag = "quick_res_api_card",
                            modifier = Modifier.weight(1f)
                        )
                        BentoActionTile(
                            title = "Dex2OAT & CPU",
                            subtitle = "Compile ART",
                            icon = Icons.Filled.Build,
                            accent = NeonCyan,
                            onClick = { onOpenEngineTab(2) },
                            testTag = "quick_dex2oat_card",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BentoActionTile(
                            title = "Kill & Freeze",
                            subtitle = "Trim Cache 999G",
                            icon = Icons.Filled.CleaningServices,
                            accent = AccentEmerald,
                            onClick = { onOpenEngineTab(3) },
                            testTag = "quick_ram_freeze_card",
                            modifier = Modifier.weight(1f)
                        )
                        BentoActionTile(
                            title = "FrameGen",
                            subtitle = "RecordSafe",
                            icon = Icons.Filled.Layers,
                            accent = AccentIris,
                            onClick = { onOpenSubRoute(SubRoute.FrameGen) },
                            testTag = "quick_framegen_card",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 5. Grouped Utility List (Hairline-divided single panel — NO card soup!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionOverline(title = "Alat & Referensi")
                    GroupedListCard {
                        UtilityListRow(
                            title = "Rekam & Riwayat FPS",
                            subtitle = "Benchmark real-time, min/avg/max & suhu",
                            icon = Icons.Filled.Speed,
                            accent = NeonCyan,
                            onClick = { onOpenEngineTab(0) },
                            testTag = "quick_live_bench_card"
                        )
                        HairlineDivider(startPadding = 52.dp)
                        UtilityListRow(
                            title = "Log Game & Crash",
                            subtitle = "Baca 150 baris terakhir log game / crash",
                            icon = Icons.Filled.BugReport,
                            accent = AccentAmber,
                            onClick = { onOpenEngineTab(4) },
                            testTag = "quick_crash_log_card"
                        )
                        HairlineDivider(startPadding = 52.dp)
                        UtilityListRow(
                            title = "Diagnosa Perangkat",
                            subtitle = "Termal, driver Vulkan/GLES & kapasitas RAM",
                            icon = Icons.Filled.Memory,
                            accent = AccentTeal,
                            onClick = { onOpenEngineTab(5) },
                            testTag = "quick_diagnostics_card"
                        )
                        HairlineDivider(startPadding = 52.dp)
                        UtilityListRow(
                            title = "Daftar CVar Complete",
                            subtitle = "65+ tweak UE3/UE4/UE5 untuk game Unreal",
                            icon = Icons.Filled.Code,
                            accent = AccentIris,
                            onClick = { onOpenSubRoute(SubRoute.CVarLibrary) },
                            testTag = "quick_cvar_card"
                        )
                        HairlineDivider(startPadding = 52.dp)
                        UtilityListRow(
                            title = "QuickShell Terminal",
                            subtitle = "Perintah ADB Shizuku / Shell lokal",
                            icon = Icons.Filled.Terminal,
                            accent = AccentEmerald,
                            onClick = { onOpenSubRoute(SubRoute.QuickShell) },
                            testTag = "quick_quickshell_card"
                        )
                    }
                }
            }

            // 6. Collapsible Live Trend Chart (keeps Home airy until needed)
            item {
                GroupedListCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTrendChart = !showTrendChart }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Grafik Tren RAM & Suhu",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "RAM ${telemetry.ramUsagePercent.toInt()}%  •  Suhu ${"%.1f".format(telemetry.batteryTempC)}°C",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Icon(
                            imageVector = if (showTrendChart) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Tampilkan grafik",
                            tint = TextMuted
                        )
                    }
                    AnimatedVisibility(visible = showTrendChart) {
                        Column(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HairlineDivider()
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text("RAM (%)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    Spacer(Modifier.height(4.dp))
                                    LiveSparklineChart(
                                        samples = history.ramSamples,
                                        lineColor = NeonCyan,
                                        minValue = 0f,
                                        maxValue = 100f,
                                        height = 54.dp
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text("SUHU (°C)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    Spacer(Modifier.height(4.dp))
                                    LiveSparklineChart(
                                        samples = history.tempSamples,
                                        lineColor = thermalColor,
                                        minValue = 22f,
                                        maxValue = 50f,
                                        height = 54.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (optimizationReport != null) {
        AlertDialog(
            onDismissRequest = onDismissReport,
            containerColor = ElevatedCarbon,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Laporan Optimasi", style = MaterialTheme.typography.titleLarge, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = optimizationReport.presetTitle + (optimizationReport.gameName?.let { " • $it" } ?: ""),
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan
                    )
                    optimizationReport.items.forEach { item ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = if (item.succeeded) Icons.Filled.CheckCircle else Icons.Filled.Close,
                                contentDescription = null,
                                tint = if (item.succeeded) ThermalGood else ThermalWarm,
                                modifier = Modifier.size(16.dp).padding(top = 2.dp)
                            )
                            Column {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(item.detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = onDismissReport,
                    modifier = Modifier.testTag("dismiss_report_button")
                ) {
                    Text("SELESAI", color = NeonCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun EditorialTopBar(
    isGamingModeActive: Boolean,
    isHudRunning: Boolean,
    shizukuLabel: String,
    shizukuColor: Color,
    onOpenShizuku: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Ariel",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isGamingModeActive) ThermalGood.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.06f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = when {
                        isGamingModeActive && isHudRunning -> "AKTIF • HUD"
                        isGamingModeActive -> "AKTIF"
                        else -> "SIAGA"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isGamingModeActive) ThermalGood else TextMuted
                )
            }
        }
        StatusPill(
            label = shizukuLabel,
            color = shizukuColor,
            icon = Icons.Filled.Shield,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenShizuku()
                }
                .testTag("dashboard_shizuku_pill")
        )
    }
}

@Composable
private fun UnifiedCockpitPanel(
    telemetry: TelemetrySnapshot,
    history: TelemetryHistory,
    gpuInfo: GpuHardwareInfo,
    thermalColor: Color,
    selectedGame: GameProfileEntity?,
    isGamingModeActive: Boolean,
    liveRecording: LiveRecordingUi,
    onActivateGamingMode: () -> Unit,
    onStopGamingMode: () -> Unit,
    onToggleRecord: () -> Unit,
    onOpenGamesTab: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_gaming_hero_1798381648322)
    } else null
    val shape = RoundedCornerShape(24.dp)

    val pulse = rememberInfiniteTransition(label = "recPulse")
    val recDotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(720), RepeatMode.Reverse),
        label = "recDot"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CarbonSurface)
            .border(
                width = if (isGamingModeActive) 1.dp else 0.6.dp,
                color = if (isGamingModeActive) NeonCyan.copy(alpha = 0.45f) else HairlineBorder,
                shape = shape
            )
    ) {
        // Subtle banner visual fading cleanly into the dark cockpit panel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(174.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_gaming_hero_1798381648322,
                contentDescription = "Cockpit backdrop",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.32f)
            )
            // Deep gradient scrim fading into panel surface
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBlack.copy(alpha = 0.40f),
                                CarbonSurface.copy(alpha = 0.85f),
                                CarbonSurface
                            )
                        )
                    )
            )
            // Ambient sparkline woven softly into the cockpit background
            if (history.ramSamples.size >= 2) {
                LiveSparklineChart(
                    samples = history.ramSamples,
                    lineColor = NeonCyan.copy(alpha = 0.28f),
                    minValue = 0f,
                    maxValue = 100f,
                    height = 56.dp,
                    showContainer = false,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Target Game Selector pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ObsidianBlack.copy(alpha = 0.55f))
                            .border(0.6.dp, HairlineBorder, RoundedCornerShape(50))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenGamesTab()
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsEsports,
                            contentDescription = "Pilih Game",
                            tint = if (selectedGame != null) NeonCyan else TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = selectedGame?.appName ?: "Pilih Target Game",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Text(
                        text = "${gpuInfo.maxRefreshRateHz.toInt()} Hz",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                // Giant Tabular Hero Readout
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = if (liveRecording.isRecording) {
                                val m = liveRecording.elapsedSeconds / 60
                                val s = liveRecording.elapsedSeconds % 60
                                "MEREKAM • %02d:%02d".format(m, s)
                            } else "FRAME RATE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (liveRecording.isRecording) ThermalCritical else TextMuted,
                            letterSpacing = 1.sp
                        )
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RollingNumberText(
                                text = telemetry.measuredAppFps?.toInt()?.toString() ?: "--",
                                style = MaterialTheme.typography.displayLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "FPS",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = telemetry.onePercentLowFps?.let { "1% LOW ${it.toInt()}" } ?: telemetry.fpsSourceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(thermalColor)
                            )
                            Text(
                                text = "${"%.1f".format(telemetry.batteryTempC)}°C • ${telemetry.thermalLevel.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = thermalColor
                            )
                        }
                    }
                }
            }
        }

        HairlineDivider()

        // Clean single-row hairline telemetry strip (no 4 separate gauge boxes!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            InlineStat("RAM", "${telemetry.ramUsagePercent.toInt()}%", "${telemetry.ramAvailMb}M")
            VerticalHairline()
            InlineStat("CPU", telemetry.cpuUsagePercent?.let { "${it.toInt()}%" } ?: "N/A", "${telemetry.cpuCoreCount}C")
            VerticalHairline()
            InlineStat("DAYA", telemetry.powerWatts?.let { "%.1fW".format(it) } ?: "N/A", if (telemetry.isCharging) "CHG" else "BAT")
            VerticalHairline()
            InlineStat("BATERAI", "${telemetry.batteryPercent}%", if (telemetry.isCharging) "ISI" else "OK")
        }

        // Integrated Primary Action Row (Start/Stop + REC FPS)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeonActionButton(
                text = if (isGamingModeActive) "Hentikan Gaming Mode" else "Aktifkan Gaming Mode",
                icon = if (isGamingModeActive) Icons.Filled.Close else Icons.Filled.Bolt,
                isActive = isGamingModeActive,
                onClick = if (isGamingModeActive) onStopGamingMode else onActivateGamingMode,
                testTag = "activate_gaming_mode_button",
                modifier = Modifier.weight(1f)
            )

            // Compact tactile REC button
            Row(
                modifier = Modifier
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (liveRecording.isRecording) ThermalCritical.copy(alpha = 0.2f)
                        else ElevatedCarbon
                    )
                    .border(
                        width = if (liveRecording.isRecording) 1.dp else 0.6.dp,
                        color = if (liveRecording.isRecording) ThermalCritical.copy(alpha = 0.7f) else HairlineBorder,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleRecord()
                    }
                    .padding(horizontal = 16.dp)
                    .testTag("home_record_fps_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (liveRecording.isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                    contentDescription = if (liveRecording.isRecording) "Hentikan rekaman FPS" else "Mulai rekam FPS",
                    tint = if (liveRecording.isRecording) ThermalCritical else NeonCyan,
                    modifier = Modifier
                        .size(16.dp)
                        .alpha(if (liveRecording.isRecording) recDotAlpha else 1f)
                )
                Text(
                    text = if (liveRecording.isRecording) "STOP" else "REC",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (liveRecording.isRecording) ThermalCritical else TextPrimary
                )
            }
        }
    }
}

@Composable
private fun InlineStat(label: String, value: String, hint: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        RollingNumberText(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
        Text(hint, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun VerticalHairline() {
    Box(
        modifier = Modifier
            .width(0.6.dp)
            .height(30.dp)
            .background(HairlineBorder)
    )
}

@Composable
private fun ThermalAlertStrip(
    coolingActive: Boolean,
    tempC: Float,
    onOpenCooling: () -> Unit
) {
    val accent = if (tempC >= 43f) ThermalCritical else ThermalWarm
    CyberCard(
        borderColor = accent,
        cornerRadius = 16.dp,
        contentPadding = 12.dp,
        onClick = onOpenCooling,
        modifier = Modifier.testTag("dashboard_thermal_alert")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Filled.AcUnit, contentDescription = "Suhu", tint = accent, modifier = Modifier.size(18.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (coolingActive) "Smart Cooling Sedang Berjalan" else "Suhu Naik (${"%.1f".format(tempC)}°C)",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text("Ketuk untuk mengatur pendinginan otomatis", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextMuted)
        }
    }
}

@Composable
private fun ModeSelectorStrip(
    activePresetId: String,
    onSelectPreset: (PerformancePreset) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PerformancePreset.entries.forEach { preset ->
            val selected = preset.id == activePresetId
            val interaction = remember { MutableInteractionSource() }
            val scale = rememberPressScale(interaction)
            val bg by animateColorAsState(
                if (selected) SurfaceSelected else CarbonSurface,
                spring(),
                label = "presetBg"
            )
            val fg by animateColorAsState(
                if (selected) NeonCyan else TextSecondary,
                spring(),
                label = "presetFg"
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .scale(scale)
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .border(
                        width = if (selected) 0.9.dp else 0.6.dp,
                        color = if (selected) NeonCyan.copy(alpha = 0.55f) else HairlineBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = androidx.compose.material3.ripple(color = NeonCyan.copy(alpha = 0.16f)),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectPreset(preset)
                        }
                    )
                    .padding(horizontal = 15.dp)
                    .testTag("preset_chip_${preset.id.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = preset.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = fg,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun BentoActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    CyberCard(
        modifier = modifier.testTag(testTag),
        cornerRadius = 18.dp,
        onClick = onClick,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun UtilityListRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color = NeonCyan,
    onClick: () -> Unit,
    testTag: String
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 13.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(17.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
    }
}
