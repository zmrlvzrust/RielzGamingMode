package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.telemetry.TelemetryHistory
import com.example.core.telemetry.TelemetrySnapshot
import com.example.ui.components.CyberCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.LiveSparklineChart
import com.example.ui.components.MetricTile
import com.example.ui.components.NeonActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.thermalColorFor
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm

@Composable
fun PerformanceThermalPowerTab(
    telemetry: TelemetrySnapshot,
    history: TelemetryHistory,
    onOpenSmartCooling: () -> Unit
) {
    val thermalColor = thermalColorFor(telemetry.thermalLevel.label)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricTile(
                label = "Battery Temp",
                value = "%.1f".format(telemetry.batteryTempC),
                unit = "°C",
                badge = telemetry.thermalLevel.label.uppercase(),
                accent = thermalColor,
                icon = Icons.Filled.Thermostat,
                progress = ((telemetry.batteryTempC - 20f) / 30f).coerceIn(0f, 1f),
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Power Draw",
                value = telemetry.powerWatts?.let { "%.2f".format(it) } ?: "N/A",
                unit = if (telemetry.powerWatts != null) "W" else "",
                badge = if (telemetry.powerWatts != null) "EST V×A" else "NO SENSOR",
                accent = if (telemetry.isCharging) ThermalWarm else ThermalGood,
                icon = Icons.Filled.ElectricBolt,
                modifier = Modifier.weight(1f)
            )
        }

        CyberCard(borderColor = thermalColor.copy(alpha = 0.45f)) {
            SectionHeader(
                title = "Thermal Status",
                subtitle = "Cool • Normal • Warm • Hot • Critical",
                trailing = { StatusPill(telemetry.thermalLevel.label.uppercase(), thermalColor) }
            )
            InfoKeyValueRow("Battery Temperature", "${"%.1f".format(telemetry.batteryTempC)} °C", thermalColor)
            InfoKeyValueRow("Android Thermal API", telemetry.androidThermalLabel)
            InfoKeyValueRow("Battery Health", telemetry.batteryHealthLabel)
            InfoKeyValueRow("Charging State", if (telemetry.isCharging) "Charging" else "Discharging")
            Spacer(Modifier.height(6.dp))
            LiveSparklineChart(samples = history.tempSamples, lineColor = thermalColor, minValue = 22f, maxValue = 50f)
        }

        CyberCard {
            SectionHeader(
                title = "Power Monitoring (P = V × A)",
                subtitle = if (telemetry.batteryCurrentAvailable) {
                    "Estimated from Android BatteryManager voltage & current"
                } else {
                    "Current sensor unavailable on this device/emulator"
                }
            )
            InfoKeyValueRow("Battery Voltage", "${"%.3f".format(telemetry.batteryVoltageV)} V")
            InfoKeyValueRow(
                "Battery Current",
                telemetry.batteryCurrentMa?.let { "${it.toInt()} mA (abs)" } ?: "N/A"
            )
            InfoKeyValueRow(
                "Calculated Power",
                telemetry.powerWatts?.let { "${"%.2f".format(it)} W (Estimated)" } ?: "N/A",
                if (telemetry.powerWatts != null) NeonCyan else TextSecondary
            )
            Spacer(Modifier.height(6.dp))
            LiveSparklineChart(samples = history.powerSamples, lineColor = ThermalGood, minValue = 0f)
        }

        NeonActionButton(
            text = "Open Smart Cooling System",
            icon = Icons.Filled.AcUnit,
            onClick = onOpenSmartCooling,
            testTag = "open_smart_cooling_button"
        )

        CyberCard {
            Text(
                text = "Safety Rule: Ariel never disables Android's built-in thermal throttling. When temperature rises, reduce brightness, pause charging, or rest the device.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}
