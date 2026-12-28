package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.telemetry.TelemetryHistory
import com.example.core.telemetry.TelemetrySnapshot
import com.example.data.db.ProtectedAppEntity
import com.example.ui.components.CyberCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.LiveSparklineChart
import com.example.ui.components.MetricTile
import com.example.ui.components.NeonActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm

@Composable
fun PerformanceRamTab(
    telemetry: TelemetrySnapshot,
    history: TelemetryHistory,
    candidates: List<String>,
    protectedApps: List<ProtectedAppEntity>,
    hasUsageAccess: Boolean,
    autoRamMonitor: Boolean,
    shizukuReady: Boolean,
    onOptimizeRam: (List<String>) -> Unit,
    onToggleAutoRam: (Boolean) -> Unit,
    onProtectApp: (String, String) -> Unit,
    onUnprotectApp: (String) -> Unit,
    onOpenUsageAccess: () -> Unit
) {
    val selected = remember(candidates) {
        mutableStateMapOf<String, Boolean>().apply {
            candidates.forEach { this[it] = true }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile(
                label = "Used RAM",
                value = "%.2f".format(telemetry.ramUsedMb / 1024f),
                unit = "GB",
                badge = "${telemetry.ramUsagePercent.toInt()}%",
                accent = if (telemetry.ramUsagePercent > 85f) ThermalWarm else NeonCyan,
                icon = Icons.Filled.Memory,
                progress = telemetry.ramUsagePercent / 100f,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Available",
                value = "%.2f".format(telemetry.ramAvailMb / 1024f),
                unit = "GB",
                badge = "${telemetry.ramAvailMb} MB",
                accent = ThermalGood,
                modifier = Modifier.weight(1f)
            )
        }

        CyberCard {
            InfoKeyValueRow("Total RAM", "${telemetry.ramTotalMb} MB (${"%.1f".format(telemetry.ramTotalMb / 1024f)} GB)")
            InfoKeyValueRow("Cached + Buffers", telemetry.ramCachedMb?.let { "$it MB" } ?: "Restricted (connect Shizuku)")
            InfoKeyValueRow("Low Memory Pressure", if (telemetry.isLowMemory) "HIGH (Low Memory)" else "Normal", if (telemetry.isLowMemory) ThermalWarm else ThermalGood)
            Spacer(Modifier.height(6.dp))
            LiveSparklineChart(samples = history.ramSamples, lineColor = NeonCyan, minValue = 0f, maxValue = 100f)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Auto RAM Monitoring", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Switch(checked = autoRamMonitor, onCheckedChange = onToggleAutoRam)
            }
        }

        NeonActionButton(
            text = "Smart RAM Optimization",
            icon = Icons.Filled.CleaningServices,
            onClick = {
                val chosen = selected.filterValues { it }.keys.toList()
                onOptimizeRam(chosen)
            },
            testTag = "smart_ram_optimize_button"
        )

        CyberCard {
            SectionHeader(
                title = "Background App Recommendations",
                subtitle = if (shizukuReady) "Uses Shizuku safe force-stop (system apps excluded)" else "Uses ActivityManager.killBackgroundProcesses (standard)"
            )
            if (!hasUsageAccess) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Usage Access permission is required to inspect recent background apps honestly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ThermalWarm
                )
                Spacer(Modifier.height(8.dp))
                NeonActionButton(
                    text = "Grant Usage Access",
                    onClick = onOpenUsageAccess,
                    testTag = "grant_usage_access_button"
                )
            } else if (candidates.isEmpty()) {
                Text(
                    text = "No safe non-protected background app candidates detected right now.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                candidates.forEach { pkg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Checkbox(
                                checked = selected[pkg] ?: false,
                                onCheckedChange = { selected[pkg] = it }
                            )
                            Column {
                                Text(pkg.substringAfterLast("."), style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text(pkg, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                        IconButton(onClick = { onProtectApp(pkg, pkg.substringAfterLast(".")) }) {
                            Icon(Icons.Filled.Shield, contentDescription = "Protect app", tint = ElectricBlue)
                        }
                    }
                }
            }
        }

        CyberCard {
            SectionHeader(
                title = "Protected Apps (Exclusion List)",
                subtitle = "System services, keyboard, launcher & listed apps are never stopped."
            )
            if (protectedApps.isEmpty()) {
                Text("No custom protected apps added yet.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            } else {
                protectedApps.forEach { app ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.appName, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(label = "PROTECTED", color = ThermalGood)
                        IconButton(onClick = { onUnprotectApp(app.packageName) }) {
                            Text("×", color = TextSecondary, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }

        CyberCard(borderColor = ElectricBlue.copy(alpha = 0.35f)) {
            Text(
                text = "Honest Note: Clearing cached RAM does NOT automatically boost FPS. Ariel avoids aggressive killing so essential services, keyboards, notifications, and your active game stay stable.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}
