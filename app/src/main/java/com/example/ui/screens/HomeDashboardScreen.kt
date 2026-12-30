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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Eco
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
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanDim
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SurfaceSelected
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
    autoDetectGameEnabled: Boolean = true,
    superLowRamMode: Boolean = true,
    isSuperLowRamActive: Boolean = false,
    onToggleAutoDetectGame: (Boolean) -> Unit = {},
    onToggleSuperLowRam: (Boolean) -> Unit = {},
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
            contentPadding = PaddingValues(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Ocean Blue Ashley Hero Banner (Ref #1 style)
            item {
                OceanAshleyHero(
                    isGamingModeActive = isGamingModeActive,
                    isHudRunning = isHudRunning,
                    shizukuLabel = shizukuLabel,
                    shizukuColor = shizukuColor,
                    selectedGame = selectedGame,
                    maxRefreshHz = gpuInfo.maxRefreshRateHz.toInt(),
                    onOpenShizuku = { onOpenSubRoute(SubRoute.ShizukuManager) },
                    onOpenGamesTab = onOpenGamesTab
                )
            }

            // 1b. Important Shizuku notice banner (auto-hides when connected)
            if (!shizukuStatus.isReady) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(ThermalWarm.copy(alpha = 0.12f))
                            .border(1.dp, ThermalWarm.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                            .clickable { onOpenSubRoute(SubRoute.ShizukuManager) }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("home_shizuku_warning_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ThermalWarm.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = "Peringatan Shizuku",
                                tint = ThermalWarm,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Penting: Sambungkan ke Shizuku",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ThermalWarm
                            )
                            Text(
                                text = if (shizukuStatus.isRunning) {
                                    "Shizuku berjalan — ketuk untuk memberi izin agar FPS, GPU MEM, bersih cache & 60Hz aktif."
                                } else {
                                    "Aktifkan & hubungkan Shizuku agar FPS game, GPU MEM, bersih cache & 60Hz bekerja penuh."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Buka Shizuku",
                            tint = ThermalWarm,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 2. Prominent Gaming Mode Toggle Card (Ref #1 switch right under hero)
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    GamingModeToggleCard(
                        isActive = isGamingModeActive,
                        activePreset = activePreset,
                        selectedGame = selectedGame,
                        onToggle = {
                            if (isGamingModeActive) onStopGamingMode() else onActivateGamingMode()
                        }
                    )
                }
            }

            // 2b. Flagship Automation Strip: Auto-Detect Game & Mode Super Hemat RAM
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    FlagshipAutomationCard(
                        autoDetectGameEnabled = autoDetectGameEnabled,
                        superLowRamMode = superLowRamMode,
                        isSuperLowRamActive = isSuperLowRamActive,
                        onToggleAutoDetectGame = onToggleAutoDetectGame,
                        onToggleSuperLowRam = onToggleSuperLowRam
                    )
                }
            }

            // 3. Live FPS Sparkline Hero Card (Ref #1 center graph card)
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    OceanFpsSparklineCard(
                        telemetry = telemetry,
                        history = history,
                        thermalColor = thermalColor,
                        liveRecording = liveRecording,
                        onToggleRecord = onToggleRecord,
                        onOpenLiveBench = { onOpenEngineTab(0) }
                    )
                }
            }

            // Conditional Thermal Warning
            item {
                AnimatedVisibility(visible = coolingActive || telemetry.batteryTempC >= 40f) {
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        ThermalAlertStrip(
                            coolingActive = coolingActive,
                            tempC = telemetry.batteryTempC,
                            onOpenCooling = { onOpenSubRoute(SubRoute.SmartCooling) }
                        )
                    }
                }
            }

            // 4. 2x2 Stat Card Grid (Ref #1 CPU / GPU-Daya / RAM / Temp)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OceanStatBadgeCard(
                            label = "CPU",
                            value = telemetry.cpuUsagePercent?.let { "${it.toInt()}%" } ?: "N/A",
                            detail = "${telemetry.cpuCoreCount} Cores",
                            icon = Icons.Filled.DeveloperBoard,
                            accent = NeonCyan,
                            progress = telemetry.cpuUsagePercent?.div(100f),
                            modifier = Modifier.weight(1f)
                        )
                        OceanStatBadgeCard(
                            label = "DAYA",
                            value = telemetry.powerWatts?.let { "%.1fW".format(it) } ?: "N/A",
                            detail = if (telemetry.isCharging) "Mengisi ${telemetry.batteryPercent}%" else "Baterai ${telemetry.batteryPercent}%",
                            icon = Icons.Filled.BatteryChargingFull,
                            accent = AccentIris,
                            progress = telemetry.batteryPercent / 100f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OceanStatBadgeCard(
                            label = "RAM",
                            value = "${telemetry.ramUsagePercent.toInt()}%",
                            detail = "${telemetry.ramAvailMb} MB sisa",
                            icon = Icons.Filled.Memory,
                            accent = AccentEmerald,
                            progress = telemetry.ramUsagePercent / 100f,
                            modifier = Modifier.weight(1f)
                        )
                        OceanStatBadgeCard(
                            label = "SUHU",
                            value = "${"%.1f".format(telemetry.batteryTempC)}°C",
                            detail = telemetry.thermalLevel.label,
                            icon = Icons.Filled.Thermostat,
                            accent = thermalColor,
                            progress = ((telemetry.batteryTempC - 24f) / 26f).coerceIn(0f, 1f),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 5. Ocean Mode Performa Cards (Ref #2 vertical selectable cards with crown + check)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionOverline(
                        title = "Mode Performa",
                        trailing = activePreset.title
                    )
                    PerformancePresetCardsBlock(
                        activePresetId = activePresetId,
                        onSelectPreset = onSelectPreset
                    )
                }
            }

            // 6. Primary Action Bento Grid
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                            subtitle = "Simulasi & Probe",
                            icon = Icons.Filled.Layers,
                            accent = AccentIris,
                            onClick = { onOpenSubRoute(SubRoute.FrameGen) },
                            testTag = "quick_framegen_card",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 7. Grouped Utility List
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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

            // 8. Collapsible Live Trend Chart
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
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
            }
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
private fun OceanAshleyHero(
    isGamingModeActive: Boolean,
    isHudRunning: Boolean,
    shizukuLabel: String,
    shizukuColor: Color,
    selectedGame: GameProfileEntity?,
    maxRefreshHz: Int,
    onOpenShizuku: () -> Unit,
    onOpenGamesTab: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.about_banner_ashley)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(228.dp)
    ) {
        // Full-bleed ocean-blue Ashley artwork
        AsyncImage(
            model = R.drawable.about_banner_ashley,
            contentDescription = "Ariel Gaming Mode Hero Banner",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        )

        // Left-to-right + bottom fade into deep ocean abyss
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ObsidianBlack.copy(alpha = 0.92f),
                        0.52f to ObsidianBlack.copy(alpha = 0.62f),
                        1.0f to Color(0x280284C7)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianBlack.copy(alpha = 0.45f),
                        0.60f to Color.Transparent,
                        1.0f to ObsidianBlack
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Status chip + Shizuku pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ObsidianBlack.copy(alpha = 0.62f))
                        .border(
                            0.8.dp,
                            if (isGamingModeActive) ThermalGood.copy(alpha = 0.55f) else NeonCyan.copy(alpha = 0.28f),
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isGamingModeActive) ThermalGood else NeonCyan)
                    )
                    Text(
                        text = when {
                            isGamingModeActive && isHudRunning -> "AKTIF • HUD"
                            isGamingModeActive -> "AKTIF"
                            else -> "$maxRefreshHz Hz • SIAGA"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isGamingModeActive) ThermalGood else TextPrimary
                    )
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

            // Bottom hero brand + target game pill
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(NeonCyan.copy(alpha = 0.34f), NeonCyanDim.copy(alpha = 0.22f))
                                )
                            )
                            .border(1.1.dp, NeonCyan.copy(alpha = 0.78f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "A",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "ARIEL",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = "GAMING MODE",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan,
                            letterSpacing = 2.2.sp
                        )
                    }
                }
                Text(
                    text = "Game Freely. Play Better.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                // Target game pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xB808182C))
                        .border(0.8.dp, ElectricBlue.copy(alpha = 0.36f), RoundedCornerShape(50))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenGamesTab()
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SportsEsports,
                        contentDescription = "Pilih Game",
                        tint = if (selectedGame != null) NeonCyan else TextSecondary,
                        modifier = Modifier.size(15.dp)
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
                        tint = NeonCyan,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GamingModeToggleCard(
    isActive: Boolean,
    activePreset: PerformancePreset,
    selectedGame: GameProfileEntity?,
    onToggle: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(22.dp)
    val glowBorder = if (isActive) NeonCyan else ElectricBlue.copy(alpha = 0.34f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    if (isActive) {
                        listOf(Color(0xFF0E3456), Color(0xFF0A2138))
                    } else {
                        listOf(Color(0xFF0D233B), CarbonSurface)
                    }
                )
            )
            .border(
                width = if (isActive) 1.25.dp else 0.9.dp,
                brush = Brush.horizontalGradient(
                    listOf(glowBorder.copy(alpha = 0.85f), glowBorder.copy(alpha = 0.25f))
                ),
                shape = shape
            )
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("activate_gaming_mode_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        if (isActive) listOf(NeonCyan.copy(alpha = 0.34f), NeonCyanDim.copy(alpha = 0.20f))
                        else listOf(ElectricBlue.copy(alpha = 0.20f), Color(0xFF0B1C30))
                    )
                )
                .border(1.dp, if (isActive) NeonCyan.copy(alpha = 0.72f) else ElectricBlue.copy(alpha = 0.30f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = "Gaming Mode",
                tint = if (isActive) NeonCyan else ElectricBlue,
                modifier = Modifier.size(22.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Gaming Mode",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = if (isActive) {
                    "${activePreset.title} aktif${selectedGame?.let { " • ${it.appName}" } ?: ""}"
                } else {
                    "Optimalkan performa untuk sesi gaming"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isActive) NeonCyan else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Switch(
            checked = isActive,
            onCheckedChange = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle()
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = NeonCyan,
                checkedBorderColor = NeonCyan,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Color(0xFF061322),
                uncheckedBorderColor = ElectricBlue.copy(alpha = 0.36f)
            )
        )
    }
}

@Composable
private fun OceanFpsSparklineCard(
    telemetry: TelemetrySnapshot,
    history: TelemetryHistory,
    thermalColor: Color,
    liveRecording: LiveRecordingUi,
    onToggleRecord: () -> Unit,
    onOpenLiveBench: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val pulse = rememberInfiniteTransition(label = "recPulse")
    val recDotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(720), RepeatMode.Reverse),
        label = "recDot"
    )

    CyberCard(
        borderColor = if (liveRecording.isRecording) ThermalCritical else ElectricBlue.copy(alpha = 0.35f),
        cornerRadius = 22.dp,
        contentPadding = 16.dp,
        onClick = onOpenLiveBench
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(0.95f)) {
                Text(
                    text = if (liveRecording.isRecording) {
                        val m = liveRecording.elapsedSeconds / 60
                        val s = liveRecording.elapsedSeconds % 60
                        "REC • %02d:%02d".format(m, s)
                    } else "FRAME RATE",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (liveRecording.isRecording) ThermalCritical else TextMuted,
                    letterSpacing = 1.sp
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    RollingNumberText(
                        text = telemetry.measuredAppFps?.toInt()?.toString() ?: "--",
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = TextPrimary
                    )
                    Text(
                        text = "FPS",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(thermalColor)
                    )
                    Text(
                        text = telemetry.onePercentLowFps?.let { "1%L ${it.toInt()} • ${telemetry.thermalLevel.label}" }
                            ?: telemetry.fpsSourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1.05f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (liveRecording.isRecording) ThermalCritical.copy(alpha = 0.24f)
                            else Color(0xFF0E2A47)
                        )
                        .border(
                            0.85.dp,
                            if (liveRecording.isRecording) ThermalCritical.copy(alpha = 0.78f)
                            else NeonCyan.copy(alpha = 0.45f),
                            RoundedCornerShape(50)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleRecord()
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("home_record_fps_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (liveRecording.isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                        contentDescription = if (liveRecording.isRecording) "Hentikan rekaman FPS" else "Mulai rekam FPS",
                        tint = if (liveRecording.isRecording) ThermalCritical else NeonCyan,
                        modifier = Modifier
                            .size(13.dp)
                            .alpha(if (liveRecording.isRecording) recDotAlpha else 1f)
                    )
                    Text(
                        text = if (liveRecording.isRecording) "STOP" else "REC",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (liveRecording.isRecording) ThermalCritical else TextPrimary
                    )
                }

                LiveSparklineChart(
                    samples = if (history.fpsSamples.size >= 2) history.fpsSamples else history.ramSamples,
                    lineColor = if (history.fpsSamples.size >= 2) NeonCyan else AccentEmerald,
                    minValue = if (history.fpsSamples.size >= 2) 0f else 0f,
                    maxValue = if (history.fpsSamples.size >= 2) 120f else 100f,
                    height = 54.dp,
                    showContainer = false
                )
            }
        }
    }
}

@Composable
private fun OceanStatBadgeCard(
    label: String,
    value: String,
    detail: String,
    icon: ImageVector,
    accent: Color,
    progress: Float?,
    modifier: Modifier = Modifier
) {
    CyberCard(
        modifier = modifier,
        cornerRadius = 19.dp,
        contentPadding = 13.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.08f))
                        )
                    )
                    .border(0.8.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    letterSpacing = 0.6.sp
                )
                RollingNumberText(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (progress != null) {
            Spacer(Modifier.height(9.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.07f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(listOf(accent.copy(alpha = 0.65f), accent))
                        )
                )
            }
        }
    }
}

@Composable
private fun PerformancePresetCardsBlock(
    activePresetId: String,
    onSelectPreset: (PerformancePreset) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val ordered = listOf(
        PerformancePreset.EXTREME_PERFORMANCE,
        PerformancePreset.PERFORMANCE,
        PerformancePreset.BALANCED,
        PerformancePreset.BATTERY_SAVER
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ordered.forEach { preset ->
            val selected = preset.id == activePresetId
            val accent = when (preset) {
                PerformancePreset.EXTREME_PERFORMANCE -> AccentAmber
                PerformancePreset.PERFORMANCE -> NeonCyan
                PerformancePreset.BALANCED -> AccentTeal
                PerformancePreset.BATTERY_SAVER -> AccentEmerald
            }
            val icon = when (preset) {
                PerformancePreset.EXTREME_PERFORMANCE -> Icons.Filled.WorkspacePremium
                PerformancePreset.PERFORMANCE -> Icons.Filled.Bolt
                PerformancePreset.BALANCED -> Icons.Filled.Balance
                PerformancePreset.BATTERY_SAVER -> Icons.Filled.Eco
            }
            val interaction = remember { MutableInteractionSource() }
            val scale = rememberPressScale(interaction)
            val borderColor by animateColorAsState(
                if (selected) accent else ElectricBlue.copy(alpha = 0.18f),
                spring(),
                label = "presetBorder"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(scale)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(
                            if (selected) {
                                listOf(accent.copy(alpha = 0.22f), Color(0xFF0A2036))
                            } else {
                                listOf(Color(0xFF0C2038), Color(0xFF071321))
                            }
                        )
                    )
                    .border(
                        width = if (selected) 1.25.dp else 0.8.dp,
                        color = borderColor.copy(alpha = if (selected) 0.90f else 0.45f),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = androidx.compose.material3.ripple(color = accent.copy(alpha = 0.20f)),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectPreset(preset)
                        }
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("preset_chip_${preset.id.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = if (selected) 0.24f else 0.12f))
                        .border(0.8.dp, accent.copy(alpha = if (selected) 0.55f else 0.24f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = preset.title, tint = accent, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = preset.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selected) accent else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Aktif",
                            tint = ObsidianBlack,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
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
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.08f))
                        )
                    )
                    .border(0.8.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(19.dp))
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
                .background(accent.copy(alpha = 0.14f))
                .border(0.6.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(17.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun FlagshipAutomationCard(
    autoDetectGameEnabled: Boolean,
    superLowRamMode: Boolean,
    isSuperLowRamActive: Boolean,
    onToggleAutoDetectGame: (Boolean) -> Unit,
    onToggleSuperLowRam: (Boolean) -> Unit
) {
    GroupedListCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(NeonCyan.copy(alpha = 0.14f))
                    .border(0.6.dp, NeonCyan.copy(alpha = 0.30f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SportsEsports,
                    contentDescription = "Auto-Detect Game",
                    tint = NeonCyan,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Auto-Detect Game",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Profil & HUD jalan otomatis saat game dibuka",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = autoDetectGameEnabled,
                onCheckedChange = onToggleAutoDetectGame,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_auto_detect_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBlack,
                    checkedTrackColor = NeonCyan,
                    uncheckedThumbColor = TextMuted,
                    uncheckedTrackColor = ElevatedCarbon
                )
            )
        }
        HairlineDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AccentEmerald.copy(alpha = 0.14f))
                    .border(0.6.dp, AccentEmerald.copy(alpha = 0.30f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Memory,
                    contentDescription = "Super Hemat RAM",
                    tint = AccentEmerald,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Super Hemat RAM",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isSuperLowRamActive) {
                        StatusPill(label = "AKTIF", color = AccentEmerald)
                    }
                }
                Text(
                    text = "Buang cache & ringankan polling saat RAM ≥ 82%",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = superLowRamMode,
                onCheckedChange = onToggleSuperLowRam,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_super_low_ram_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBlack,
                    checkedTrackColor = AccentEmerald,
                    uncheckedThumbColor = TextMuted,
                    uncheckedTrackColor = ElevatedCarbon
                )
            )
        }
    }
}

