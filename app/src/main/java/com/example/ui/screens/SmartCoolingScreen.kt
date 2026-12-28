package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.optimization.CoolingMode
import com.example.core.optimization.CoolingState
import com.example.core.telemetry.TelemetrySnapshot
import com.example.data.prefs.CoolingConfig
import com.example.ui.components.CyberCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.LiveSparklineChart
import com.example.ui.components.MetricTile
import com.example.ui.components.NeonActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.thermalColorFor
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm

@Composable
fun SmartCoolingScreen(
    coolingState: CoolingState,
    coolingConfig: CoolingConfig,
    telemetry: TelemetrySnapshot,
    onActivateCooling: (CoolingMode) -> Unit,
    onDeactivateCooling: () -> Unit,
    onUpdateConfig: (CoolingConfig) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val thermalColor = thermalColorFor(telemetry.thermalLevel.label)
    val activeMode = CoolingMode.entries.firstOrNull { it.id == coolingConfig.mode } ?: CoolingMode.SMART

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        SubScreenTopBar(
            title = "Smart Cooling System",
            subtitle = "Safe thermal load reduction & cooldown tracking",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val preview = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_cooling_banner_1798381648664)
                } else null
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(
                            1.1.dp,
                            Brush.verticalGradient(
                                listOf(thermalColor.copy(alpha = 0.65f), Color.White.copy(alpha = 0.08f))
                            ),
                            RoundedCornerShape(24.dp)
                        )
                ) {
                    AsyncImage(
                        model = R.drawable.img_cooling_banner_1798381648664,
                        contentDescription = "Smart cooling visual",
                        placeholder = preview,
                        error = preview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.9f))))
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        StatusPill(
                            label = if (coolingState.isActive) "COOLING ACTIVE" else "STANDBY",
                            color = if (coolingState.isActive) NeonCyan else ThermalGood
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${"%.1f".format(telemetry.batteryTempC)}°C • ${telemetry.thermalLevel.label}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            item {
                NeonActionButton(
                    text = if (coolingState.isActive) "Stop Cooling Mode" else "Activate ${activeMode.label}",
                    icon = if (coolingState.isActive) Icons.Filled.Close else Icons.Filled.AcUnit,
                    isActive = coolingState.isActive,
                    onClick = {
                        if (coolingState.isActive) onDeactivateCooling() else onActivateCooling(activeMode)
                    },
                    testTag = "toggle_cooling_button"
                )
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        label = "Progress",
                        value = "${(coolingState.progress * 100).toInt()}",
                        unit = "%",
                        accent = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Est. Time",
                        value = coolingState.estimatedMinutesLeft?.toString() ?: "—",
                        unit = if (coolingState.estimatedMinutesLeft != null) "min" else "",
                        accent = ThermalGood,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                CyberCard(borderColor = thermalColor.copy(alpha = 0.4f)) {
                    SectionHeader(title = "Cooling Status & Curve")
                    Text(coolingState.statusMessage, style = MaterialTheme.typography.titleSmall, color = NeonCyan)
                    Spacer(Modifier.height(4.dp))
                    Text(coolingState.recommendation, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { coolingState.progress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                        color = NeonCyan,
                        trackColor = Color.White.copy(alpha = 0.08f)
                    )
                    Spacer(Modifier.height(8.dp))
                    InfoKeyValueRow("Charging", if (telemetry.isCharging) "YES — consider unplugging if hot" else "No")
                    InfoKeyValueRow("CPU Usage", telemetry.cpuUsagePercent?.let { "${it.toInt()}%" } ?: "N/A")
                    InfoKeyValueRow("RAM Usage", "${telemetry.ramUsagePercent.toInt()}%")
                    Spacer(Modifier.height(8.dp))
                    LiveSparklineChart(
                        samples = coolingState.tempCurve,
                        lineColor = thermalColor,
                        minValue = 22f,
                        maxValue = 50f
                    )
                }
            }

            item {
                CyberCard {
                    SectionHeader(title = "Cooling Mode")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoolingMode.entries.forEach { mode ->
                            val selected = activeMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateConfig(coolingConfig.copy(mode = mode.id)) },
                                label = { Text(mode.label.substringBefore(" ")) },
                                shape = RoundedCornerShape(12.dp),
                                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.18f),
                                    selectedLabelColor = NeonCyan,
                                    containerColor = com.example.ui.theme.CarbonSurface,
                                    labelColor = TextSecondary
                                ),
                                border = androidx.compose.material3.FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = com.example.ui.theme.GlassStroke,
                                    selectedBorderColor = NeonCyan.copy(alpha = 0.6f)
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(activeMode.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }

            item {
                CyberCard {
                    SectionHeader(title = "Temperature Thresholds")
                    Text("Warm: ${coolingConfig.warmThresholdC.toInt()}°C", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Slider(
                        value = coolingConfig.warmThresholdC,
                        onValueChange = { onUpdateConfig(coolingConfig.copy(warmThresholdC = it)) },
                        valueRange = 34f..41f
                    )
                    Text("Hot: ${coolingConfig.hotThresholdC.toInt()}°C", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Slider(
                        value = coolingConfig.hotThresholdC,
                        onValueChange = { onUpdateConfig(coolingConfig.copy(hotThresholdC = it)) },
                        valueRange = 38f..44f
                    )
                    Text("Critical: ${coolingConfig.criticalThresholdC.toInt()}°C", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Slider(
                        value = coolingConfig.criticalThresholdC,
                        onValueChange = { onUpdateConfig(coolingConfig.copy(criticalThresholdC = it)) },
                        valueRange = 42f..50f
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Auto-cooling after gaming", color = TextPrimary)
                        Switch(
                            checked = coolingConfig.autoCoolingEnabled,
                            onCheckedChange = { onUpdateConfig(coolingConfig.copy(autoCoolingEnabled = it)) }
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Thermal Notifications", color = TextPrimary)
                        Switch(
                            checked = coolingConfig.coolingNotificationsEnabled,
                            onCheckedChange = { onUpdateConfig(coolingConfig.copy(coolingNotificationsEnabled = it)) }
                        )
                    }
                }
            }

            item {
                CyberCard(borderColor = ThermalWarm.copy(alpha = 0.4f)) {
                    Text(
                        text = "Important Limitation: Software cannot physically cool hardware. Smart Cooling works by stopping Ariel's HUD/heavy polling, reminding you to pause gaming or unplug charging, and keeping Android's thermal throttling intact.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}
