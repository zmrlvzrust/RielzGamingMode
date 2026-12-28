package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.optimization.PerformanceTweakCatalog
import com.example.core.telemetry.TelemetrySnapshot
import com.example.data.db.TweakStateEntity
import com.example.ui.components.CyberCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShizukuRequiredBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm

@Composable
fun PerformanceTweaksTab(
    telemetry: TelemetrySnapshot,
    tweakStates: List<TweakStateEntity>,
    shizukuReady: Boolean,
    onToggleTweak: (String, Boolean) -> Unit,
    onPingNetwork: () -> Unit,
    onRestoreAll: () -> Unit,
    onOpenShizuku: () -> Unit
) {
    val stateMap = tweakStates.associate { it.tweakId to it.isEnabled }
    val grouped = PerformanceTweakCatalog.allTweaks.groupBy { it.category }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!shizukuReady) {
            ShizukuRequiredBanner(
                onOpenShizuku = onOpenShizuku,
                message = "Some tweaks require Shizuku. Non-root unsupported tweaks are clearly marked."
            )
        }

        // Network Monitoring Section (Category E)
        CyberCard {
            SectionHeader(
                title = "Network Monitoring",
                subtitle = "Live TrafficStats throughput & real TCP latency probe"
            )
            InfoKeyValueRow("Download Speed", "${"%.1f".format(telemetry.downloadKbps)} KB/s", NeonCyan)
            InfoKeyValueRow("Upload Speed", "${"%.1f".format(telemetry.uploadKbps)} KB/s")
            InfoKeyValueRow(
                "Latency (8.8.8.8:53)",
                telemetry.pingMs?.let { "$it ms" } ?: "Tap Test Ping",
                telemetry.pingMs?.let { if (it < 60) ThermalGood else if (it < 120) ThermalWarm else TextPrimary } ?: TextSecondary
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onPingNetwork,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ping_network_button")
            ) {
                Icon(Icons.Filled.NetworkPing, contentDescription = null)
                Text("  TEST LATENCY")
            }
        }

        grouped.forEach { (category, list) ->
            SectionHeader(title = category)
            list.forEach { tweak ->
                val apiSupported = Build.VERSION.SDK_INT >= tweak.minApi && tweak.supportedOverrideNote == null
                val shizukuSatisfied = !tweak.requiresShizuku || shizukuReady
                val canToggle = apiSupported && shizukuSatisfied
                val enabled = stateMap[tweak.id] ?: false
                val badgeText = when {
                    !apiSupported -> "UNSUPPORTED"
                    !shizukuSatisfied -> "NEEDS SHIZUKU"
                    else -> "SUPPORTED"
                }
                val badgeColor = when {
                    !apiSupported -> ThermalWarm
                    !shizukuSatisfied -> ThermalWarm
                    else -> ThermalGood
                }

                CyberCard(borderColor = badgeColor.copy(alpha = 0.25f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tweak.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Spacer(Modifier.height(2.dp))
                            StatusPill(badgeText, badgeColor)
                        }
                        Switch(
                            checked = enabled && canToggle,
                            onCheckedChange = { if (canToggle) onToggleTweak(tweak.id, it) },
                            enabled = canToggle,
                            modifier = Modifier.testTag("tweak_switch_${tweak.id}")
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(tweak.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("How: ${tweak.howItWorks}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("Permission: ${tweak.permissionRequired}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text("Impact: ${tweak.potentialImpact}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    if (tweak.supportedOverrideNote != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(tweak.supportedOverrideNote, style = MaterialTheme.typography.labelSmall, color = ThermalWarm)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onRestoreAll,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("tweaks_restore_default_button")
        ) {
            Icon(Icons.Filled.Restore, contentDescription = null)
            Text("  RESTORE ALL DEFAULTS")
        }
    }
}
