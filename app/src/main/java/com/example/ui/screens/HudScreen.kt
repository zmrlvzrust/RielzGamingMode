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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
                        HudPreviewStage(hudConfig = hudConfig, telemetry = telemetry)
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
                    item { HudPreviewStage(hudConfig = hudConfig, telemetry = telemetry) }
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
    telemetry: TelemetrySnapshot
) {
    CyberCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
        SectionHeader(
            title = "Live Viewport Preview",
            subtitle = "Seret HUD bebas kecuali Touch Pass-Through aktif"
        )
        Spacer(Modifier.height(8.dp))
        val boxAlign = when (hudConfig.position) {
            HudPosition.TOP_LEFT -> Alignment.TopStart
            HudPosition.TOP_RIGHT -> Alignment.TopEnd
            HudPosition.BOTTOM_LEFT -> Alignment.BottomStart
            HudPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF132238), Color(0xFF0B111C), Color(0xFF06090F))
                    )
                )
                .border(0.9.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            Text(
                text = "GAME VIEWPORT PREVIEW",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted.copy(alpha = 0.40f),
                modifier = Modifier.align(Alignment.Center)
            )
            val tempColor = when {
                telemetry.batteryTempC >= 43f -> com.example.ui.theme.AccentCoral
                telemetry.batteryTempC >= 39.5f -> com.example.ui.theme.AccentAmber
                telemetry.batteryTempC >= 34f -> NeonCyan
                else -> ThermalGood
            }
            val previewMetrics = buildList {
                if (hudConfig.showFps) add("FPS" to (telemetry.measuredAppFps?.toInt()?.toString() ?: "--"))
                if (hudConfig.showCpu) add("CPU" to (telemetry.cpuUsagePercent?.let { "${it.toInt()}%" } ?: "--"))
                if (hudConfig.showGpu) add("GPU" to (telemetry.gpuUsagePercent?.let { "${it.toInt()}%" } ?: "--"))
                if (hudConfig.showRam) add("RAM" to "${telemetry.ramUsagePercent.toInt()}%")
                if (hudConfig.showTemp) add("TMP" to "${"%.0f".format(telemetry.batteryTempC)}°")
                if (hudConfig.showPower) add("PWR" to (telemetry.powerWatts?.let { "${"%.1f".format(it)}W" } ?: "--"))
            }
            Column(
                modifier = Modifier
                    .align(boxAlign)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF131C2D).copy(alpha = hudConfig.opacity.coerceIn(0.30f, 1f)),
                                ObsidianBlack.copy(alpha = hudConfig.opacity.coerceIn(0.35f, 1f))
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.verticalGradient(listOf(tempColor.copy(alpha = 0.85f), NeonCyan.copy(alpha = 0.35f))),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(tempColor)
                            .height(5.dp)
                            .padding(horizontal = 2.5.dp)
                    )
                    Text(
                        text = if (hudConfig.compactMode) "ARIEL HUD" else "ARIEL COCKPIT",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    StatusPill("LIVE", tempColor)
                }
                if (hudConfig.compactMode) {
                    Text(
                        text = previewMetrics.joinToString("  •  ") { "${it.first} ${it.second}" },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        previewMetrics.take(3).forEach { (k, v) ->
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .border(0.6.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 7.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(k, style = MaterialTheme.typography.labelSmall, color = tempColor)
                                Text(v, style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (previewMetrics.size > 3) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            previewMetrics.drop(3).forEach { (k, v) ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.05f))
                                        .border(0.6.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 7.dp, vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(k, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                    Text(v, style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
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
