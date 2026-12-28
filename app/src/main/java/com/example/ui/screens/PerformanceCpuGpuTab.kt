package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.telemetry.GpuHardwareInfo
import com.example.core.telemetry.TelemetryHistory
import com.example.core.telemetry.TelemetrySnapshot
import com.example.ui.components.CyberCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.LiveSparklineChart
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TacticalPurple
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm

@Composable
fun PerformanceCpuGpuTab(
    telemetry: TelemetrySnapshot,
    history: TelemetryHistory,
    gpuInfo: GpuHardwareInfo,
    isGpuSection: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!isGpuSection) {
            // CPU Section
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "CPU Usage",
                    value = telemetry.cpuUsagePercent?.let { "${it.toInt()}" } ?: "N/A",
                    unit = if (telemetry.cpuUsagePercent != null) "%" else "",
                    badge = telemetry.cpuUsageSource,
                    accent = ElectricBlue,
                    icon = Icons.Filled.DeveloperBoard,
                    progress = telemetry.cpuUsagePercent?.div(100f),
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Cores",
                    value = "${telemetry.cpuCoreCount}",
                    unit = "cores",
                    badge = telemetry.cpuTempC?.let { "${"%.1f".format(it)}°C" } ?: "TEMP N/A",
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            CyberCard {
                SectionHeader(title = "CPU Usage Trend", subtitle = "Source: ${telemetry.cpuUsageSource}")
                Spacer(Modifier.height(6.dp))
                LiveSparklineChart(samples = history.cpuSamples, lineColor = ElectricBlue, minValue = 0f, maxValue = 100f)
            }

            CyberCard {
                SectionHeader(title = "Per-Core Frequencies", subtitle = "Read directly from /sys/devices/system/cpu/cpu*/cpufreq")
                telemetry.cpuCores.forEach { core ->
                    val cur = core.currentMhz?.let { "$it MHz" } ?: "Restricted"
                    val range = if (core.minMhz != null && core.maxMhz != null) {
                        " (${core.minMhz}–${core.maxMhz} MHz)"
                    } else ""
                    InfoKeyValueRow(
                        label = "Core ${core.index}",
                        value = "$cur$range",
                        valueColor = if (core.currentMhz != null) NeonCyan else TextSecondary
                    )
                }
            }

            CyberCard(borderColor = ThermalWarm.copy(alpha = 0.45f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("CPU Clock / Governor Lock", style = MaterialTheme.typography.titleSmall, color = ThermalWarm)
                    StatusPill("UNSUPPORTED (NON-ROOT)", ThermalWarm)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Changing CPU frequency bounds, kernel governors, or voltage tables requires ROOT or an OEM kernel interface. Ariel does not display fake frequency sliders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        } else {
            // GPU Section
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "GPU Load",
                    value = telemetry.gpuUsagePercent?.let { "${it.toInt()}" } ?: "N/A",
                    unit = if (telemetry.gpuUsagePercent != null) "%" else "",
                    badge = if (telemetry.gpuUsagePercent != null) "SYSFS" else "NON-ROOT",
                    accent = TacticalPurple,
                    icon = Icons.Filled.Videocam,
                    progress = telemetry.gpuUsagePercent?.div(100f),
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "GPU Clock",
                    value = telemetry.gpuClockMhz?.toString() ?: "N/A",
                    unit = if (telemetry.gpuClockMhz != null) "MHz" else "",
                    badge = "TEMP N/A",
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            CyberCard {
                SectionHeader(title = "GPU Hardware & Driver Probe", subtitle = "Queried via real EGL10/GLES20 & PackageManager")
                InfoKeyValueRow("Vendor", gpuInfo.vendor)
                InfoKeyValueRow("Renderer", gpuInfo.renderer, NeonCyan)
                InfoKeyValueRow("OpenGL ES", gpuInfo.glesMajorMinor)
                InfoKeyValueRow("Driver String", gpuInfo.glVersion)
                InfoKeyValueRow(
                    "Vulkan Support",
                    gpuInfo.vulkanVersionString,
                    if (gpuInfo.vulkanSupported) ThermalGood else ThermalWarm
                )
                InfoKeyValueRow("Compute Shaders", if (gpuInfo.supportsComputeShaders) "Available" else "Limited")
                InfoKeyValueRow("GL Extensions", "${gpuInfo.glExtensionsCount} extensions")
                InfoKeyValueRow("Display Max Refresh", "${gpuInfo.maxRefreshRateHz.toInt()} Hz")
            }

            CyberCard(borderColor = ThermalWarm.copy(alpha = 0.45f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("GPU Clock / Driver Tuning", style = MaterialTheme.typography.titleSmall, color = ThermalWarm)
                    StatusPill("UNSUPPORTED (NON-ROOT)", ThermalWarm)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Direct GPU clock scaling and proprietary driver parameter overrides are locked by Android without ROOT. For smoother GPU performance, lower in-game shadows/resolution or monitor thermal status.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}
