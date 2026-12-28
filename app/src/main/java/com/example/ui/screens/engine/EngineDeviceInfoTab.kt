package com.example.ui.screens.engine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.device.DeviceInfoSnapshot
import com.example.core.telemetry.TelemetryHistory
import com.example.core.telemetry.TelemetrySnapshot
import com.example.ui.components.CyberCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.LiveSparklineChart
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.thermalColorFor
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TacticalPurple
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm

@Composable
fun EngineDeviceInfoTab(
    deviceInfo: DeviceInfoSnapshot?,
    telemetry: TelemetrySnapshot,
    history: TelemetryHistory
) {
    val thermalColor = thermalColorFor(telemetry.thermalLevel.label)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile(
                label = "Daya Estimasi",
                value = telemetry.powerWatts?.let { "%.2f".format(it) } ?: "N/A",
                unit = if (telemetry.powerWatts != null) "W" else "",
                badge = if (telemetry.powerWatts != null) "V×A" else "N/A",
                accent = if (telemetry.isCharging) ThermalWarm else ThermalGood,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Baterai",
                value = "${telemetry.batteryPercent}",
                unit = "%",
                badge = "%.1f°C".format(telemetry.batteryTempC),
                accent = thermalColor,
                modifier = Modifier.weight(1f)
            )
        }

        if (deviceInfo != null) {
            CyberCard(cornerRadius = 22.dp) {
                SectionHeader(title = "Identitas Perangkat")
                InfoKeyValueRow("Model", deviceInfo.brandModel, NeonCyan)
                InfoKeyValueRow("Device / Board", deviceInfo.deviceCode)
                InfoKeyValueRow("Android", deviceInfo.androidVersion)
                InfoKeyValueRow("Security Patch", deviceInfo.securityPatch)
                InfoKeyValueRow("SoC / Hardware", deviceInfo.socHardware)
                InfoKeyValueRow("ABI", deviceInfo.supportedAbis)
                InfoKeyValueRow("CPU Cores", "${deviceInfo.cpuCores} core")
            }

            CyberCard(cornerRadius = 22.dp) {
                SectionHeader(title = "Memori & Penyimpanan")
                InfoKeyValueRow("RAM Total", "${"%.1f".format(deviceInfo.ramTotalGb)} GB", NeonCyan)
                InfoKeyValueRow("RAM Tersedia", "${"%.1f".format(deviceInfo.ramAvailGb)} GB", ThermalGood)
                InfoKeyValueRow("Storage Total", "${"%.1f".format(deviceInfo.storageTotalGb)} GB")
                InfoKeyValueRow("Storage Kosong", "${"%.1f".format(deviceInfo.storageAvailGb)} GB", ElectricBlue)
            }

            CyberCard(cornerRadius = 22.dp) {
                SectionHeader(title = "Grafis & Layar")
                InfoKeyValueRow("Resolusi Layar", deviceInfo.displayResolution)
                InfoKeyValueRow("Max Refresh Rate", "${deviceInfo.maxRefreshRateHz.toInt()} Hz", NeonCyan)
                InfoKeyValueRow("GPU Renderer", deviceInfo.gpuRenderer, TacticalPurple)
                InfoKeyValueRow("GPU Vendor", deviceInfo.gpuVendor)
                InfoKeyValueRow("Vulkan", deviceInfo.vulkanVersion, ThermalGood)
                InfoKeyValueRow("OpenGL ES", deviceInfo.glesVersion)
            }

            CyberCard(cornerRadius = 22.dp) {
                SectionHeader(title = "Baterai & Thermal")
                InfoKeyValueRow("Kesehatan Baterai", deviceInfo.batteryHealth, ThermalGood)
                InfoKeyValueRow("Teknologi", deviceInfo.batteryTech)
                InfoKeyValueRow("Tegangan", deviceInfo.batteryVoltageV?.let { "%.2f V".format(it) } ?: "N/A")
                InfoKeyValueRow("Status Charging", if (telemetry.isCharging) "Mengisi Daya" else "Baterai (Discharge)")
                InfoKeyValueRow("Thermal Android", telemetry.androidThermalLabel, thermalColor)
                Spacer(Modifier.height(6.dp))
                LiveSparklineChart(samples = history.tempSamples, lineColor = thermalColor, minValue = 22f, maxValue = 50f, height = 52.dp)
            }
        }
    }
}
