package com.example.ui.screens.engine

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.config.EngineConfigCatalog
import com.example.core.device.DeviceInfoSnapshot
import com.example.core.telemetry.GpuHardwareInfo
import com.example.core.telemetry.TelemetrySnapshot
import com.example.ui.components.AccentSectionBanner
import com.example.ui.components.CyberCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalCritical
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm

@Composable
fun EngineDiagnosticsTab(
    deviceInfo: DeviceInfoSnapshot?,
    gpuInfo: GpuHardwareInfo,
    telemetry: TelemetrySnapshot,
    shizukuReady: Boolean,
    thermalZonesText: String,
    onRefreshThermalZones: () -> Unit
) {
    LaunchedEffect(shizukuReady) {
        onRefreshThermalZones()
    }

    val analysis = EngineConfigCatalog.analyzeDevice(deviceInfo, telemetry.batteryTempC)
    val tempColor = when {
        telemetry.batteryTempC >= 43f -> ThermalCritical
        telemetry.batteryTempC >= 39f -> ThermalWarm
        else -> ThermalGood
    }
    val ramGb = (telemetry.ramTotalMb / 1024f)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CyberCard(cornerRadius = 22.dp, borderColor = tempColor.copy(alpha = 0.5f)) {
            AccentSectionBanner(
                title = "TERMAL & STABILITAS THROTTLING",
                subtitle = "Pantau suhu baterai & sensor thermal zone",
                icon = Icons.Filled.Thermostat,
                accent = tempColor,
                trailing = {
                    IconButton(onClick = onRefreshThermalZones) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh thermal", tint = NeonCyan)
                    }
                }
            )
            Spacer(Modifier.height(8.dp))
            InfoKeyValueRow("Suhu Baterai", "${"%.1f".format(telemetry.batteryTempC)}°C (${telemetry.thermalLevel.label})", tempColor)
            InfoKeyValueRow("Rekomendasi", if (analysis.isHot) "Turunkan ke 45 FPS / Cool" else "Aman untuk 60 FPS+", if (analysis.isHot) ThermalWarm else ThermalGood)
            if (thermalZonesText.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBlack.copy(alpha = 0.78f))
                        .border(1.dp, GlassStroke, RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = thermalZonesText,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = TextPrimary,
                        lineHeight = 14.sp
                    )
                }
            }
        }

        CyberCard(cornerRadius = 22.dp) {
            AccentSectionBanner(
                title = "DRIVER GRAFIS & CHIPSET",
                subtitle = analysis.socTierLabel,
                icon = Icons.Filled.Videocam
            )
            Spacer(Modifier.height(6.dp))
            InfoKeyValueRow("SoC / Hardware", deviceInfo?.socHardware ?: "Unknown", NeonCyan)
            InfoKeyValueRow("Vulkan Support", gpuInfo.vulkanVersionString, if (gpuInfo.vulkanSupported) ThermalGood else ThermalWarm)
            InfoKeyValueRow("OpenGL ES", "OpenGL ES ${gpuInfo.glesMajorMinor}", NeonCyan)
            InfoKeyValueRow("Refresh Rate Maks", "${gpuInfo.maxRefreshRateHz.toInt()} Hz", TextPrimary)
        }

        CyberCard(cornerRadius = 22.dp) {
            AccentSectionBanner(
                title = "KAPASITAS RAM FISIK",
                subtitle = analysis.recommendedSummary,
                icon = Icons.Filled.Memory
            )
            Spacer(Modifier.height(6.dp))
            InfoKeyValueRow("Total RAM", "${"%.1f".format(ramGb)} GB", NeonCyan)
            InfoKeyValueRow("RAM Tersedia", "${telemetry.ramAvailMb} MB", ThermalGood)
            InfoKeyValueRow("Preset Disarankan", analysis.recommendedPresetId.uppercase(), ThermalGood)
        }

        CyberCard(cornerRadius = 22.dp, borderColor = if (shizukuReady) ThermalGood.copy(alpha = 0.45f) else ThermalWarm.copy(alpha = 0.45f)) {
            AccentSectionBanner(
                title = "BACKEND SHIZUKU (NON-ROOT)",
                icon = Icons.Filled.Security,
                accent = if (shizukuReady) ThermalGood else ThermalWarm,
                trailing = { StatusPill(if (shizukuReady) "READY" else "OFFLINE", if (shizukuReady) ThermalGood else ThermalWarm) }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (shizukuReady) {
                    "Semua fitur ADB non-root aktif: CMD Downscale, Dex2OAT, Game Mode, pm trim-caches 999G, App Freezer, App Manager, Crash Log, dan QuickShell."
                } else {
                    "Aktifkan Shizuku melalui Wireless Debugging untuk membuka fitur penuh tanpa root."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}
