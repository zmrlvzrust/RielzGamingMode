package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.GamingSessionEntity
import com.example.ui.components.CyberCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.LiveSparklineChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TacticalPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalCritical
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryAnalyticsScreen(
    sessions: List<GamingSessionEntity>,
    onDeleteSession: (Long) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val dateFmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
    var sessionAId by remember(sessions) { mutableStateOf(sessions.getOrNull(0)?.id) }
    var sessionBId by remember(sessions) { mutableStateOf(sessions.getOrNull(1)?.id) }
    val sA = sessions.firstOrNull { it.id == sessionAId }
    val sB = sessions.firstOrNull { it.id == sessionBId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SubScreenTopBar(
            title = "Performance History & A/B",
            subtitle = "${sessions.size} saved session(s) • Compare benchmarks",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (sessions.isEmpty()) {
                item {
                    CyberCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(NeonCyan.copy(alpha = 0.22f), TacticalPurple.copy(alpha = 0.10f))
                                        )
                                    )
                                    .border(0.9.dp, NeonCyan.copy(alpha = 0.36f), RoundedCornerShape(20.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.BarChart, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(32.dp))
                            }
                            Text("No Gaming Sessions Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Text(
                                "Activate Gaming Mode on the Home dashboard or launch a game from your library to record real session metrics.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                // A/B Session Comparison Card
                if (sessions.size >= 2) {
                    item {
                        CyberCard(borderColor = TacticalPurple.copy(alpha = 0.45f)) {
                            SectionHeader(
                                title = "Perbandingan Sesi (A/B Benchmark)",
                                subtitle = "Bandingkan 2 sesi berdampingan untuk cari settingan paling stabil",
                                trailing = { Icon(Icons.Filled.CompareArrows, contentDescription = null, tint = TacticalPurple) }
                            )
                            Spacer(Modifier.height(6.dp))
                            Text("Sesi A:", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                sessions.take(8).forEach { s ->
                                    FilterChip(
                                        selected = sessionAId == s.id,
                                        onClick = { sessionAId = s.id },
                                        label = { Text("${s.gameName.take(10)} (${(s.downscaleUsed * 100).toInt()}%)") }
                                    )
                                }
                            }
                            Text("Sesi B:", style = MaterialTheme.typography.labelSmall, color = TacticalPurple)
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                sessions.take(8).forEach { s ->
                                    FilterChip(
                                        selected = sessionBId == s.id,
                                        onClick = { sessionBId = s.id },
                                        label = { Text("${s.gameName.take(10)} (${(s.downscaleUsed * 100).toInt()}%)") }
                                    )
                                }
                            }
                            if (sA != null && sB != null) {
                                Spacer(Modifier.height(8.dp))
                                val tempDelta = sB.peakTempC - sA.peakTempC
                                InfoKeyValueRow(
                                    "Peak Temp (A vs B)",
                                    "${"%.1f".format(sA.peakTempC)}°C vs ${"%.1f".format(sB.peakTempC)}°C (${if (tempDelta >= 0) "+" else ""}${"%.1f".format(tempDelta)}°)",
                                    if (tempDelta <= 0f) ThermalGood else ThermalWarm
                                )
                                InfoKeyValueRow(
                                    "Avg FPS (A vs B)",
                                    "${sA.avgFps?.toInt() ?: "N/A"} vs ${sB.avgFps?.toInt() ?: "N/A"}"
                                )
                                InfoKeyValueRow(
                                    "1% Low FPS (A vs B)",
                                    "${sA.onePercentLowFps?.toInt() ?: "N/A"} vs ${sB.onePercentLowFps?.toInt() ?: "N/A"}"
                                )
                                InfoKeyValueRow(
                                    "Avg RAM (A vs B)",
                                    "${sA.avgRamPercent.toInt()}% vs ${sB.avgRamPercent.toInt()}%"
                                )
                                InfoKeyValueRow(
                                    "Est. Watt (A vs B)",
                                    "${sA.estimatedAvgPowerW?.let { "%.2fW".format(it) } ?: "N/A"} vs ${sB.estimatedAvgPowerW?.let { "%.2fW".format(it) } ?: "N/A"}"
                                )
                            }
                        }
                    }
                }

                item {
                    CyberCard {
                        SectionHeader(title = "Peak Temperature Across Sessions")
                        Spacer(Modifier.height(6.dp))
                        LiveSparklineChart(
                            samples = sessions.reversed().map { it.peakTempC },
                            lineColor = ThermalWarm,
                            minValue = 22f,
                            maxValue = 50f
                        )
                        Spacer(Modifier.height(10.dp))
                        SectionHeader(title = "Average RAM % Across Sessions")
                        Spacer(Modifier.height(6.dp))
                        LiveSparklineChart(
                            samples = sessions.reversed().map { it.avgRamPercent },
                            lineColor = NeonCyan,
                            minValue = 0f,
                            maxValue = 100f
                        )
                    }
                }

                items(sessions, key = { it.id }) { s ->
                    val mins = s.durationSeconds / 60
                    val secs = s.durationSeconds % 60
                    CyberCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.gameName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "${dateFmt.format(Date(s.startedAt))} • Scale ${(s.downscaleUsed * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            StatusPill(s.presetUsed.replace("_", " "), NeonCyan)
                            IconButton(onClick = { onDeleteSession(s.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete session", tint = ThermalCritical)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        InfoKeyValueRow("Duration", "${mins}m ${secs}s")
                        InfoKeyValueRow(
                            "FPS (Avg / 1% Low / Max)",
                            if (s.avgFps != null) "${s.avgFps.toInt()} / ${s.onePercentLowFps?.toInt() ?: "-"} / ${s.maxFps?.toInt() ?: "-"}" else "N/A (No hook)"
                        )
                        InfoKeyValueRow("Temp (Avg / Peak)", "${"%.1f".format(s.avgTempC)}°C / ${"%.1f".format(s.peakTempC)}°C")
                        InfoKeyValueRow("Average RAM", "${s.avgRamPercent.toInt()}%")
                        InfoKeyValueRow(
                            "Est. Avg Power",
                            s.estimatedAvgPowerW?.let { "${"%.2f".format(it)} W" } ?: "N/A"
                        )
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onClearAll,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.9.dp, ThermalCritical.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("CLEAR ALL HISTORY", color = ThermalCritical, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
