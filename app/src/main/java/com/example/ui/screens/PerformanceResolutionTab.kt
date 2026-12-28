package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.optimization.ResolutionPreset
import com.example.core.telemetry.GpuHardwareInfo
import com.example.ui.components.CyberCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShizukuRequiredBanner
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm

@Composable
fun PerformanceResolutionTab(
    gpuInfo: GpuHardwareInfo,
    shizukuReady: Boolean,
    onApplyResolution: (Int, Int, Int?) -> Unit,
    onRestoreDefaults: () -> Unit,
    onApplyRefreshRate: (Float) -> Unit,
    onOpenShizuku: () -> Unit
) {
    var selectedPreset by remember { mutableStateOf(ResolutionPreset.BALANCED) }
    var customWidth by remember { mutableStateOf("1080") }
    var customHeight by remember { mutableStateOf("2400") }
    var densitySlider by remember { mutableFloatStateOf(420f) }
    var renderScale by remember { mutableFloatStateOf(0.85f) }

    val computedW = selectedPreset.shortSidePx ?: customWidth.toIntOrNull() ?: 900
    val computedH = if (selectedPreset.shortSidePx != null) {
        (selectedPreset.shortSidePx!! * 20f / 9f).toInt()
    } else {
        customHeight.toIntOrNull() ?: 2000
    }
    val scaledW = (computedW * renderScale).toInt().coerceAtLeast(360)
    val scaledH = (computedH * renderScale).toInt().coerceAtLeast(640)

    val impactFps = when {
        scaledW <= 600 -> "+High headroom (estimated)"
        scaledW <= 800 -> "+Moderate headroom (estimated)"
        scaledW <= 1080 -> "Baseline"
        else -> "Lower FPS risk (heavy GPU load)"
    }
    val impactGpu = when {
        scaledW <= 600 -> "Low GPU Load"
        scaledW <= 800 -> "Reduced GPU Load"
        scaledW <= 1080 -> "Standard GPU Load"
        else -> "Heavy GPU Load"
    }
    val impactVisual = when {
        scaledW <= 600 -> "Soft / Pixelated"
        scaledW <= 800 -> "Slightly Soft"
        scaledW <= 1080 -> "Sharp"
        else -> "Ultra Crisp"
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!shizukuReady) {
            ShizukuRequiredBanner(
                onOpenShizuku = onOpenShizuku,
                message = "Display resolution, density, and refresh rate commands require Shizuku."
            )
        }

        CyberCard {
            SectionHeader(
                title = "Display Resolution Presets",
                subtitle = "Controls Android Display Manager (wm size) — NOT guaranteed to change internal game render buffers."
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResolutionPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = { selectedPreset = preset },
                        label = { Text(preset.label) }
                    )
                }
            }

            if (selectedPreset == ResolutionPreset.CUSTOM) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = customWidth,
                        onValueChange = { customWidth = it.filter(Char::isDigit) },
                        label = { Text("Width (px)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customHeight,
                        onValueChange = { customHeight = it.filter(Char::isDigit) },
                        label = { Text("Height (px)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text("Resolution / Render Scale: ${(renderScale * 100).toInt()}% (${scaledW}×${scaledH})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Slider(
                value = renderScale,
                onValueChange = { renderScale = it },
                valueRange = 0.55f..1.0f
            )

            Text("Screen Density (DPI): ${densitySlider.toInt()} dpi", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Slider(
                value = densitySlider,
                onValueChange = { densitySlider = it },
                valueRange = 200f..640f
            )

            Spacer(Modifier.height(8.dp))
            InfoKeyValueRow("Est. FPS Impact", impactFps, ThermalGood)
            InfoKeyValueRow("Est. GPU Load", impactGpu, NeonCyan)
            InfoKeyValueRow("Visual Clarity", impactVisual)

            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    enabled = shizukuReady,
                    onClick = { onApplyResolution(scaledW, scaledH, densitySlider.toInt()) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("apply_resolution_button")
                ) {
                    Icon(Icons.Filled.DisplaySettings, contentDescription = null)
                    Text(" APPLY")
                }
                OutlinedButton(
                    enabled = shizukuReady,
                    onClick = onRestoreDefaults,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("restore_resolution_button")
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null)
                    Text(" RESTORE")
                }
            }
        }

        CyberCard {
            SectionHeader(
                title = "Refresh Rate Selector",
                subtitle = "Detected supported display modes on this device"
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                gpuInfo.supportedRefreshRates.forEach { hz ->
                    Button(
                        enabled = shizukuReady,
                        onClick = { onApplyRefreshRate(hz) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan.copy(alpha = 0.2f),
                            contentColor = NeonCyan
                        )
                    ) {
                        Text("${hz.toInt()} Hz")
                    }
                }
            }
        }

        CyberCard(borderColor = ThermalWarm.copy(alpha = 0.45f)) {
            Text(
                text = "Important Distinction: Android 'wm size' changes the system display surface resolution. Some games scale accordingly, while others lock their internal render pipeline. Always tap RESTORE if UI elements look oversized.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}
