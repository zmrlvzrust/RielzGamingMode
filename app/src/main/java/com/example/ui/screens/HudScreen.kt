package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.core.telemetry.TelemetryHistory
import com.example.core.telemetry.TelemetrySnapshot
import com.example.data.prefs.HudConfig
import com.example.data.prefs.HudPosition
import com.example.ui.components.CyberCard
import com.example.ui.components.LiveSparklineChart
import com.example.ui.components.NeonActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm

@Composable
fun HudScreen(
    hudConfig: HudConfig,
    telemetry: TelemetrySnapshot,
    history: TelemetryHistory,
    hasOverlayPermission: Boolean,
    isHudRunning: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onToggleHud: () -> Unit,
    onUpdateConfig: (HudConfig) -> Unit,
    onToggleDnd: (Boolean) -> Unit,
    onToggleStabilization: (Boolean) -> Unit,
    onToggleNetworkBoost: () -> Unit,
    onQuickCleanRam: () -> Unit,
    onOpenGpuFilterLab: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        if (onBack != null) {
            SubScreenTopBar(
                title = "Floating HUD Studio",
                subtitle = "Overlay real-time transparan di atas game",
                onBack = onBack
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
        ) {
            val isWide = maxWidth >= 600.dp

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HudStatusHeader(isHudRunning = isHudRunning, showTitle = onBack == null)
                        HudPrimaryAction(
                            hasOverlayPermission = hasOverlayPermission,
                            isHudRunning = isHudRunning,
                            onRequestOverlayPermission = onRequestOverlayPermission,
                            onToggleHud = onToggleHud
                        )
                        HudPreviewStage(hudConfig = hudConfig, telemetry = telemetry, history = history)
                        HudGraphsCard(history = history)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HudModeControlsCard(
                            hudConfig = hudConfig,
                            onUpdateConfig = onUpdateConfig,
                            onToggleDnd = onToggleDnd,
                            onToggleStabilization = onToggleStabilization,
                            onToggleNetworkBoost = onToggleNetworkBoost,
                            onQuickCleanRam = onQuickCleanRam,
                            onOpenGpuFilterLab = onOpenGpuFilterLab
                        )
                        HudMetricsCard(hudConfig = hudConfig, onUpdateConfig = onUpdateConfig)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        HudStatusHeader(isHudRunning = isHudRunning, showTitle = onBack == null)
                    }
                    item {
                        HudPrimaryAction(
                            hasOverlayPermission = hasOverlayPermission,
                            isHudRunning = isHudRunning,
                            onRequestOverlayPermission = onRequestOverlayPermission,
                            onToggleHud = onToggleHud
                        )
                    }
                    item { HudPreviewStage(hudConfig = hudConfig, telemetry = telemetry, history = history) }
                    item {
                        HudModeControlsCard(
                            hudConfig = hudConfig,
                            onUpdateConfig = onUpdateConfig,
                            onToggleDnd = onToggleDnd,
                            onToggleStabilization = onToggleStabilization,
                            onToggleNetworkBoost = onToggleNetworkBoost,
                            onQuickCleanRam = onQuickCleanRam,
                            onOpenGpuFilterLab = onOpenGpuFilterLab
                        )
                    }
                    item { HudMetricsCard(hudConfig = hudConfig, onUpdateConfig = onUpdateConfig) }
                    item { HudGraphsCard(history = history) }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun HudStatusHeader(isHudRunning: Boolean, showTitle: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showTitle) {
            androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                SectionHeader(
                    title = "Floating HUD Studio",
                    subtitle = "Overlay real-time transparan di atas game"
                )
            }
        } else {
            Text(
                text = "Status Overlay",
                style = MaterialTheme.typography.titleSmall,
                color = TextSecondary
            )
        }
        StatusPill(
            label = if (isHudRunning) "RUNNING" else "STOPPED",
            color = if (isHudRunning) ThermalGood else TextSecondary
        )
    }
}

@Composable
private fun HudPrimaryAction(
    hasOverlayPermission: Boolean,
    isHudRunning: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onToggleHud: () -> Unit
) {
    if (!hasOverlayPermission) {
        CyberCard(borderColor = ThermalWarm, cornerRadius = 22.dp, contentPadding = 14.dp) {
            Text(
                text = "Izin Overlay Diperlukan",
                style = MaterialTheme.typography.titleSmall,
                color = ThermalWarm,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Aktifkan 'Display over other apps' (SYSTEM_ALERT_WINDOW) agar HUD bisa tampil di atas game.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(Modifier.height(10.dp))
            NeonActionButton(
                text = "Grant Overlay Permission",
                icon = Icons.Filled.Visibility,
                onClick = onRequestOverlayPermission,
                testTag = "grant_overlay_permission_button"
            )
        }
    } else {
        NeonActionButton(
            text = if (isHudRunning) "Stop Floating HUD" else "Launch Floating HUD",
            icon = if (isHudRunning) Icons.Filled.Close else Icons.Filled.PlayArrow,
            isActive = isHudRunning,
            onClick = onToggleHud,
            testTag = "toggle_floating_hud_button"
        )
    }
}

@Composable
private fun HudPreviewStage(
    hudConfig: HudConfig,
    telemetry: TelemetrySnapshot,
    history: TelemetryHistory
) {
    var previewExpanded by remember { mutableStateOf(true) }
    val clockText = remember(telemetry.timestampMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(telemetry.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()))
    }

    CyberCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f)) {
                SectionHeader(
                    title = "Live Viewport Preview",
                    subtitle = "Ketuk tab pinggir AR untuk buka / tutup cockpit"
                )
            }
            if (hudConfig.sidePanelMode) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(NeonCyan.copy(alpha = 0.14f))
                        .border(0.8.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .clickable { previewExpanded = !previewExpanded }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("hud_preview_toggle_drawer"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (previewExpanded) "Tutup Tab" else "Buka Cockpit",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        val isRight = hudConfig.position == HudPosition.TOP_RIGHT || hudConfig.position == HudPosition.BOTTOM_RIGHT
        val boxAlign = when (hudConfig.position) {
            HudPosition.TOP_LEFT -> Alignment.TopStart
            HudPosition.TOP_RIGHT -> Alignment.TopEnd
            HudPosition.BOTTOM_LEFT -> Alignment.BottomStart
            HudPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
        }
        val tempColor = when {
            telemetry.batteryTempC >= 42f -> com.example.ui.theme.AccentCoral
            telemetry.batteryTempC >= 39f -> com.example.ui.theme.AccentAmber
            telemetry.batteryTempC >= 34f -> NeonCyan
            else -> ThermalGood
        }
        val fpsLabel = when {
            telemetry.fpsSourceLabel.startsWith("TS") -> "FPS•TS"
            telemetry.fpsSourceLabel.startsWith("SF*") -> "FPS•SF*"
            telemetry.fpsSourceLabel.startsWith("SF") -> "FPS•SF"
            telemetry.fpsSourceLabel.startsWith("GFX") -> "FPS•GFX"
            telemetry.fpsSourceLabel == "NO_SHIZUKU" -> "SHZ?"
            telemetry.fpsSourceLabel == "NO_GAME" -> "GAME?"
            else -> "FPS"
        }
        val gpuPair = when {
            telemetry.gpuUsagePercent != null -> "GPU" to "${telemetry.gpuUsagePercent.toInt()}%"
            telemetry.gpuClockMhz != null -> "MHz" to "${telemetry.gpuClockMhz}"
            telemetry.gpuMemoryMb != null -> "GMEM" to "${telemetry.gpuMemoryMb}M"
            else -> "GPU" to "N/A"
        }
        val previewMetrics = buildList {
            if (hudConfig.showFps) add(fpsLabel to (telemetry.measuredAppFps?.toInt()?.toString() ?: "--"))
            if (hudConfig.showCpu) add("CPU" to (telemetry.cpuUsagePercent?.let { "${it.toInt()}%" } ?: "N/A"))
            if (hudConfig.showGpu) add(gpuPair)
            if (hudConfig.showRam) add("RAM" to "${telemetry.ramUsagePercent.toInt()}%")
            if (hudConfig.showTemp) add("TEMP" to "${"%.1f".format(telemetry.batteryTempC)}°")
            if (hudConfig.showPower) add("PWR" to (telemetry.powerWatts?.let { "${"%.1f".format(it)}W" } ?: "N/A"))
        }
        val showCard = !hudConfig.sidePanelMode || previewExpanded
        val alpha = hudConfig.opacity.coerceIn(0.32f, 1f)
        val previewScale = hudConfig.scale.coerceIn(0.8f, 1.08f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (showCard && !hudConfig.compactMode) 372.dp else 184.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF13263E), Color(0xFF0A1220), Color(0xFF050911))
                    )
                )
                .border(0.9.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                .padding(10.dp)
        ) {
            Text(
                text = "GAME VIEWPORT PREVIEW",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted.copy(alpha = 0.32f),
                modifier = Modifier.align(Alignment.Center)
            )

            Row(
                modifier = Modifier
                    .align(boxAlign)
                    .scale(previewScale),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val edgeTab: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF0B223A).copy(alpha = 0.95f), ObsidianBlack.copy(alpha = 0.96f))
                                )
                            )
                            .border(1.dp, tempColor.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                            .clickable { previewExpanded = !previewExpanded }
                            .padding(horizontal = 5.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(tempColor)
                                .height(36.dp)
                                .padding(horizontal = 1.5.dp)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("AR", fontSize = 6.5.sp, color = TextMuted, fontWeight = FontWeight.Bold)
                            Text(
                                telemetry.measuredAppFps?.toInt()?.toString() ?: "--",
                                fontSize = 12.sp,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${"%.0f".format(telemetry.batteryTempC)}°",
                                fontSize = 7.sp,
                                color = tempColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (isRight) {
                                if (previewExpanded) "›" else "‹"
                            } else {
                                if (previewExpanded) "‹" else "›"
                            },
                            fontSize = 12.sp,
                            color = TextPrimary.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                val cockpitCard: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF0B223A).copy(alpha = alpha),
                                        ObsidianBlack.copy(alpha = (alpha + 0.04f).coerceAtMost(1f))
                                    )
                                )
                            )
                            .border(
                                1.1.dp,
                                Brush.verticalGradient(listOf(tempColor.copy(alpha = 0.85f), NeonCyan.copy(alpha = 0.35f))),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Header: Dot + ARIEL + Clock/Batt + Mode Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(ThermalGood)
                                    .height(7.dp)
                                    .padding(horizontal = 3.5.dp)
                            )
                            Text("ARIEL", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text(
                                text = "$clockText • ${telemetry.batteryPercent}%",
                                fontSize = 8.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(NeonCyan.copy(alpha = 0.16f))
                                    .border(0.7.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(50))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("SEIMBANG", fontSize = 6.5.sp, color = NeonCyan, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Thermal warning preview (shows live when >= 39°C)
                        if (telemetry.batteryTempC >= 39f) {
                            val isHot = telemetry.batteryTempC >= 42f
                            val warnColor = if (isHot) com.example.ui.theme.AccentCoral else com.example.ui.theme.AccentAmber
                            Text(
                                text = if (isHot) "⚠ PANAS ${"%.1f".format(telemetry.batteryTempC)}°C — Turunkan kecerahan!" else "Suhu hangat (${"%.1f".format(telemetry.batteryTempC)}°C) • Pantau throttling",
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(warnColor.copy(alpha = 0.24f))
                                    .border(0.7.dp, warnColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                    .padding(vertical = 3.dp, horizontal = 6.dp)
                            )
                        }

                        if (hudConfig.compactMode) {
                            Text(
                                text = previewMetrics.joinToString("  •  ") { "${it.first} ${it.second}" },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            // 3x2 Telemetry Grid
                            val rowA = previewMetrics.take(3)
                            val rowB = previewMetrics.drop(3)
                            if (rowA.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    rowA.forEachIndexed { idx, (k, v) ->
                                        val c = when (idx) {
                                            0 -> NeonCyan
                                            1 -> com.example.ui.theme.AccentIris
                                            else -> com.example.ui.theme.AccentTeal
                                        }
                                        PreviewMetricChip(k, v, c, Modifier.weight(1f))
                                    }
                                }
                            }
                            if (rowB.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    rowB.forEachIndexed { idx, (k, v) ->
                                        val c = when (idx) {
                                            0 -> ThermalGood
                                            1 -> tempColor
                                            else -> com.example.ui.theme.AccentCoral
                                        }
                                        PreviewMetricChip(k, v, c, Modifier.weight(1f))
                                    }
                                }
                            }

                            // Mini RAM & Temp Bars
                            PreviewProgressBar(
                                progress = (telemetry.ramUsagePercent / 100f).coerceIn(0f, 1f),
                                color = ThermalGood
                            )
                            PreviewProgressBar(
                                progress = ((telemetry.batteryTempC - 26f) / 24f).coerceIn(0f, 1f),
                                color = tempColor
                            )

                            // Live Sparkline
                            if (hudConfig.showGraphs) {
                                val series = if (history.fpsSamples.size >= 2) history.fpsSamples else history.ramSamples
                                val lineColor = if (history.fpsSamples.size >= 2) NeonCyan else ThermalGood
                                LiveSparklineChart(
                                    samples = series,
                                    lineColor = lineColor,
                                    height = 28.dp
                                )
                            }

                            if (hudConfig.sidePanelMode) {
                                // Mode Performa strip
                                Text("MODE PERFORMA", fontSize = 6.5.sp, color = TextMuted, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    PreviewActionTile("Hemat", ThermalGood, false, Modifier.weight(1f))
                                    PreviewActionTile("Seimbang", NeonCyan, true, Modifier.weight(1f))
                                    PreviewActionTile("Perf", com.example.ui.theme.AccentAmber, false, Modifier.weight(1f))
                                    PreviewActionTile("Extreme", com.example.ui.theme.AccentCoral, false, Modifier.weight(1f))
                                }

                                // Live Sliders preview (Brightness & Media Volume)
                                Text("LAYAR & AUDIO", fontSize = 6.5.sp, color = TextMuted, fontWeight = FontWeight.Bold)
                                PreviewMiniSlider(
                                    icon = { Icon(Icons.Filled.Brightness6, null, tint = com.example.ui.theme.AccentAmber, modifier = Modifier.height(12.dp)) },
                                    progress = 0.65f,
                                    pct = "65%",
                                    accent = com.example.ui.theme.AccentAmber
                                )
                                PreviewMiniSlider(
                                    icon = { Icon(Icons.Filled.VolumeUp, null, tint = NeonCyan, modifier = Modifier.height(12.dp)) },
                                    progress = 0.50f,
                                    pct = "50%",
                                    accent = NeonCyan
                                )

                                // Quick Tools Grid
                                Text("FITUR CEPAT", fontSize = 6.5.sp, color = TextMuted, fontWeight = FontWeight.Bold)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PreviewActionTile("AFK Gelap", com.example.ui.theme.AccentIris, false, Modifier.weight(1f))
                                    PreviewActionTile("Popup OFF", com.example.ui.theme.AccentCoral, hudConfig.headsUpBlocked, Modifier.weight(1f))
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PreviewActionTile("DND", com.example.ui.theme.AccentAmber, hudConfig.dndActive, Modifier.weight(1f))
                                    PreviewActionTile("60Hz", com.example.ui.theme.AccentTeal, hudConfig.imageStabilization, Modifier.weight(1f))
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PreviewActionTile("Bersih RAM", ThermalGood, false, Modifier.weight(1f))
                                    PreviewActionTile("Cek Ping", NeonCyan, false, Modifier.weight(1f))
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PreviewActionTile("Restore", NeonCyan, false, Modifier.weight(1f))
                                    PreviewActionTile("Tutup ×", TextSecondary, false, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (isRight) {
                    if (showCard) cockpitCard()
                    if (hudConfig.sidePanelMode) edgeTab()
                } else {
                    if (hudConfig.sidePanelMode) edgeTab()
                    if (showCard) cockpitCard()
                }
            }
        }
    }
}

@Composable
private fun PreviewMetricChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0D1826).copy(alpha = 0.72f))
            .border(0.6.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
            .padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 6.2.sp, color = accent, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(value, fontSize = 9.5.sp, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PreviewProgressBar(progress: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.14f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0.03f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}

@Composable
private fun PreviewMiniSlider(
    icon: @Composable () -> Unit,
    progress: Float,
    pct: String,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0D1826).copy(alpha = 0.72f))
            .border(0.6.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        icon()
        Box(
            modifier = Modifier
                .weight(1f)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.18f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(accent)
            )
        }
        Text(pct, fontSize = 7.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PreviewActionTile(
    label: String,
    accent: Color,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) accent.copy(alpha = 0.26f) else Color(0xFF0E1826).copy(alpha = 0.85f))
            .border(
                width = if (active) 1.dp else 0.7.dp,
                color = if (active) accent.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(vertical = 4.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 7.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) accent else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HudModeControlsCard(
    hudConfig: HudConfig,
    onUpdateConfig: (HudConfig) -> Unit,
    onToggleDnd: (Boolean) -> Unit,
    onToggleStabilization: (Boolean) -> Unit,
    onToggleNetworkBoost: () -> Unit,
    onQuickCleanRam: () -> Unit,
    onOpenGpuFilterLab: () -> Unit
) {
    CyberCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
        SectionHeader(title = "Side-Panel & Layout Controls")
        HudToggleRow("Mode Side-Panel Game Turbo", hudConfig.sidePanelMode) {
            onUpdateConfig(hudConfig.copy(sidePanelMode = it))
        }
        HudToggleRow("Compact Single-Line Mode", hudConfig.compactMode) {
            onUpdateConfig(hudConfig.copy(compactMode = it))
        }
        HudToggleRow("Kunci 60Hz (Frame Pacing • Shizuku)", hudConfig.imageStabilization, onToggleStabilization)
        HudToggleRow("Do Not Disturb (Shizuku)", hudConfig.dndActive, onToggleDnd)

        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HudQuickPill("Cek Ping", onToggleNetworkBoost, Modifier.weight(1f))
            HudQuickPill("Bersih RAM", onQuickCleanRam, Modifier.weight(1f))
            HudQuickPill("GPU Driver", onOpenGpuFilterLab, Modifier.weight(1f))
        }

        Spacer(Modifier.height(8.dp))
        HudToggleRow("Touch Pass-Through (Game Safe)", hudConfig.touchPassThrough) {
            onUpdateConfig(hudConfig.copy(touchPassThrough = it))
        }
        HudToggleRow("Show Sparkline Graph", hudConfig.showGraphs) {
            onUpdateConfig(hudConfig.copy(showGraphs = it))
        }
        Spacer(Modifier.height(6.dp))
        Text("Opacity: ${(hudConfig.opacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Slider(
            value = hudConfig.opacity,
            onValueChange = { onUpdateConfig(hudConfig.copy(opacity = it)) },
            valueRange = 0.25f..1.0f
        )
        Text("Scale Size: ${(hudConfig.scale * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Slider(
            value = hudConfig.scale,
            onValueChange = { onUpdateConfig(hudConfig.copy(scale = it)) },
            valueRange = 0.8f..1.3f
        )
        Text("Anchor Position", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HudPosition.entries.forEach { pos ->
                val selected = hudConfig.position == pos
                FilterChip(
                    selected = selected,
                    onClick = { onUpdateConfig(hudConfig.copy(position = pos)) },
                    label = { Text(pos.label) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(alpha = 0.16f),
                        selectedLabelColor = NeonCyan,
                        containerColor = CarbonSurface.copy(alpha = 0.85f),
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = GlassStroke,
                        selectedBorderColor = NeonCyan.copy(alpha = 0.55f)
                    )
                )
            }
        }
    }
}

@Composable
private fun HudMetricsCard(hudConfig: HudConfig, onUpdateConfig: (HudConfig) -> Unit) {
    CyberCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
        SectionHeader(title = "Visible HUD Metrics")
        HudToggleRow("FPS (FrameMetrics / N/A)", hudConfig.showFps) { onUpdateConfig(hudConfig.copy(showFps = it)) }
        HudToggleRow("CPU Usage", hudConfig.showCpu) { onUpdateConfig(hudConfig.copy(showCpu = it)) }
        HudToggleRow("GPU Load", hudConfig.showGpu) { onUpdateConfig(hudConfig.copy(showGpu = it)) }
        HudToggleRow("RAM Usage", hudConfig.showRam) { onUpdateConfig(hudConfig.copy(showRam = it)) }
        HudToggleRow("Battery Temperature", hudConfig.showTemp) { onUpdateConfig(hudConfig.copy(showTemp = it)) }
        HudToggleRow("Power Draw (Estimated W)", hudConfig.showPower) { onUpdateConfig(hudConfig.copy(showPower = it)) }
    }
}

@Composable
private fun HudGraphsCard(history: TelemetryHistory) {
    CyberCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
        SectionHeader(title = "Real-Time Graphs")
        Text("FPS (FrameMetrics)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        LiveSparklineChart(samples = history.fpsSamples, lineColor = NeonCyan, height = 46.dp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("RAM (%)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                LiveSparklineChart(samples = history.ramSamples, lineColor = ThermalGood, minValue = 0f, maxValue = 100f, height = 46.dp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Temp (°C)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                LiveSparklineChart(samples = history.tempSamples, lineColor = ThermalWarm, minValue = 22f, maxValue = 50f, height = 46.dp)
            }
        }
    }
}

@Composable
private fun HudQuickPill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(ElevatedCarbon)
            .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = NeonCyan, maxLines = 1)
    }
}

@Composable
private fun HudToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
