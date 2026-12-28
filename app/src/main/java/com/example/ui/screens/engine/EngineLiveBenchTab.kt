package com.example.ui.screens.engine

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.telemetry.TelemetryHistory
import com.example.core.telemetry.TelemetrySnapshot
import com.example.data.db.GameProfileEntity
import com.example.data.db.GamingSessionEntity
import com.example.ui.components.CyberCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.LiveSparklineChart
import com.example.ui.components.MetricTile
import com.example.ui.components.NeonActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.thermalColorFor
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TacticalPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalCritical
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm
import com.example.viewmodel.LiveRecordingUi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EngineLiveBenchTab(
    telemetry: TelemetrySnapshot,
    history: TelemetryHistory,
    selectedGame: GameProfileEntity?,
    liveRecording: LiveRecordingUi,
    sessions: List<GamingSessionEntity>,
    onStartRecording: (String?) -> Unit,
    onStopRecording: () -> Unit,
    onDeleteSession: (Long) -> Unit,
    onClearAllSessions: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }
    var sessionAId by remember(sessions) { mutableStateOf(sessions.getOrNull(0)?.id) }
    var sessionBId by remember(sessions) { mutableStateOf(sessions.getOrNull(1)?.id) }
    val sA = sessions.firstOrNull { it.id == sessionAId }
    val sB = sessions.firstOrNull { it.id == sessionBId }
    val thermalColor = thermalColorFor(telemetry.thermalLevel.label)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Real-time FPS Recorder Card
        CyberCard(
            borderColor = if (liveRecording.isRecording) ThermalCritical else NeonCyan.copy(alpha = 0.35f),
            cornerRadius = 24.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Metrics & Rekam FPS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = if (liveRecording.isRecording) {
                            "Merekam: ${liveRecording.gameName}"
                        } else {
                            "Target: ${selectedGame?.appName ?: "Sesi Umum"}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    label = if (liveRecording.isRecording) "REC ${formatElapsed(liveRecording.elapsedSeconds)}" else "STANDBY",
                    color = if (liveRecording.isRecording) ThermalCritical else NeonCyan
                )
            }

            Spacer(Modifier.height(10.dp))

            // Dramatic Ocean Blue FPS Ring Gauge (Ref #7 style)
            OceanFpsRingGauge(
                fps = telemetry.measuredAppFps,
                onePercentLow = telemetry.onePercentLowFps,
                tempC = telemetry.batteryTempC,
                thermalLabel = telemetry.thermalLevel.label,
                thermalColor = thermalColor
            )

            Spacer(Modifier.height(10.dp))

            // 3 Mini AVG / MIN / MAX cards (always visible when recording or from latest session)
            val latestSession = sessions.firstOrNull()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OceanMiniStatCard(
                    label = "RATA-RATA",
                    value = (if (liveRecording.isRecording) liveRecording.avgFps else latestSession?.avgFps)?.toInt()?.toString() ?: "--",
                    unit = "FPS",
                    color = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                OceanMiniStatCard(
                    label = "MINIMUM",
                    value = (if (liveRecording.isRecording) liveRecording.minFps else latestSession?.minFps)?.toInt()?.toString() ?: "--",
                    unit = "FPS",
                    color = ThermalWarm,
                    modifier = Modifier.weight(1f)
                )
                OceanMiniStatCard(
                    label = "MAKSIMUM",
                    value = (if (liveRecording.isRecording) liveRecording.maxFps else latestSession?.maxFps)?.toInt()?.toString() ?: "--",
                    unit = "FPS",
                    color = ThermalGood,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            NeonActionButton(
                text = if (liveRecording.isRecording) "Hentikan & Simpan Sesi" else "Mulai Rekam Sesi FPS",
                icon = if (liveRecording.isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                isActive = liveRecording.isRecording,
                onClick = {
                    if (liveRecording.isRecording) onStopRecording() else onStartRecording(selectedGame?.packageName)
                },
                testTag = "engine_record_fps_button"
            )

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Sumber: ${telemetry.fpsSourceLabel}. Jika game tidak mengizinkan readout tanpa root, nilai dicatat jujur sebagai N/A.",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }

        // Live Graphs
        CyberCard(cornerRadius = 22.dp) {
            SectionHeader(title = "Grafik Live FPS & Suhu")
            Spacer(Modifier.height(6.dp))
            Text("FPS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            LiveSparklineChart(samples = history.fpsSamples, lineColor = NeonCyan, height = 54.dp)
            Spacer(Modifier.height(8.dp))
            Text("Suhu Baterai (°C)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            LiveSparklineChart(samples = history.tempSamples, lineColor = thermalColor, minValue = 22f, maxValue = 50f, height = 50.dp)
        }

        // A/B Session Compare
        if (sessions.size >= 2) {
            CyberCard(cornerRadius = 22.dp, borderColor = TacticalPurple.copy(alpha = 0.4f)) {
                SectionHeader(
                    title = "Bandingkan Sesi (A/B)",
                    subtitle = "Pilih 2 sesi untuk cek setting paling stabil",
                    trailing = { Icon(Icons.Filled.CompareArrows, contentDescription = null, tint = TacticalPurple) }
                )
                Spacer(Modifier.height(4.dp))
                Text("Sesi A", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    sessions.take(8).forEach { s ->
                        FilterChip(
                            selected = sessionAId == s.id,
                            onClick = { sessionAId = s.id },
                            label = { Text(s.gameName.take(10)) }
                        )
                    }
                }
                Text("Sesi B", style = MaterialTheme.typography.labelSmall, color = TacticalPurple)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    sessions.take(8).forEach { s ->
                        FilterChip(
                            selected = sessionBId == s.id,
                            onClick = { sessionBId = s.id },
                            label = { Text(s.gameName.take(10)) }
                        )
                    }
                }
                if (sA != null && sB != null) {
                    Spacer(Modifier.height(6.dp))
                    InfoKeyValueRow("Avg FPS", "${sA.avgFps?.toInt() ?: "N/A"} vs ${sB.avgFps?.toInt() ?: "N/A"}")
                    InfoKeyValueRow("Min / Max", "${sA.minFps?.toInt() ?: "-"}–${sA.maxFps?.toInt() ?: "-"} vs ${sB.minFps?.toInt() ?: "-"}–${sB.maxFps?.toInt() ?: "-"}")
                    val deltaT = sB.peakTempC - sA.peakTempC
                    InfoKeyValueRow(
                        "Peak Temp",
                        "${"%.1f".format(sA.peakTempC)}°C vs ${"%.1f".format(sB.peakTempC)}°C (${if (deltaT >= 0) "+" else ""}${"%.1f".format(deltaT)}°)",
                        if (deltaT <= 0) ThermalGood else ThermalWarm
                    )
                }
            }
        }

        // Benchmark Session History List
        SectionHeader(
            title = "Riwayat Sesi Benchmark (${sessions.size})",
            subtitle = "APK, Min/Avg/Max FPS, tanggal & jam, suhu, durasi"
        )

        if (sessions.isEmpty()) {
            CyberCard(cornerRadius = 22.dp) {
                Text(
                    text = "Belum ada riwayat benchmark. Tekan 'Mulai Rekam Sesi FPS' untuk merekam sesi pertamamu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        } else {
            sessions.forEach { s ->
                CyberCard(cornerRadius = 22.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.gameName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${dateFmt.format(Date(s.startedAt))} • ${formatElapsed(s.durationSeconds)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        StatusPill(s.presetUsed.take(8), NeonCyan)
                        IconButton(
                            onClick = { onDeleteSession(s.id) },
                            modifier = Modifier.clip(CircleShape)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus sesi", tint = ThermalCritical, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatMini("AVG", s.avgFps?.toInt()?.toString() ?: "N/A", NeonCyan)
                        StatMini("MIN", s.minFps?.toInt()?.toString() ?: "N/A", ThermalWarm)
                        StatMini("MAX", s.maxFps?.toInt()?.toString() ?: "N/A", ThermalGood)
                        StatMini("1%L", s.onePercentLowFps?.toInt()?.toString() ?: "-", ElectricBlue)
                    }
                    Spacer(Modifier.height(6.dp))
                    InfoKeyValueRow("APK", s.packageName)
                    InfoKeyValueRow("Suhu (Avg / Peak)", "${"%.1f".format(s.avgTempC)}°C / ${"%.1f".format(s.peakTempC)}°C")
                    InfoKeyValueRow("RAM Rata-rata", "${s.avgRamPercent.toInt()}%")
                    InfoKeyValueRow("Catatan", s.notes.ifBlank { "-" })
                }
            }

            OutlinedButton(
                onClick = onClearAllSessions,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text("Hapus Semua Riwayat", color = ThermalCritical)
            }
        }
    }
}

@Composable
private fun OceanFpsRingGauge(
    fps: Float?,
    onePercentLow: Float?,
    tempC: Float,
    thermalLabel: String,
    thermalColor: Color
) {
    val targetProgress = ((fps ?: 0f) / 120f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 95f),
        label = "fpsRing"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(196.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(182.dp)) {
            val stroke = 13.dp.toPx()
            val inset = stroke / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val startAngle = 140f
            val sweepTotal = 260f

            // Outer whisper glow halo
            drawArc(
                color = NeonCyan.copy(alpha = 0.12f),
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke + 10.dp.toPx(), cap = StrokeCap.Round)
            )
            // Track arc
            drawArc(
                color = Color(0xFF0F2B49),
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            // Active luminous Ocean-Blue -> Aqua sweep arc
            if (fps != null && animatedProgress > 0.01f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFF0284C7),
                            NeonCyan,
                            ThermalGood,
                            Color(0xFF818CF8),
                            Color(0xFF0284C7)
                        )
                    ),
                    startAngle = startAngle,
                    sweepAngle = sweepTotal * animatedProgress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = fps?.toInt()?.toString() ?: "--",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 46.sp
                ),
                color = TextPrimary
            )
            Text(
                text = "FPS",
                style = MaterialTheme.typography.labelLarge,
                color = NeonCyan,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (onePercentLow != null) "1%L ${onePercentLow.toInt()} • ${"%.1f".format(tempC)}°C"
                else "${"%.1f".format(tempC)}°C • $thermalLabel",
                style = MaterialTheme.typography.labelSmall,
                color = thermalColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun OceanMiniStatCard(
    label: String,
    value: String,
    unit: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A1E34))
            .border(0.8.dp, color.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            Text(unit, style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.padding(bottom = 1.dp))
        }
    }
}

@Composable
private fun StatMini(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
    }
}

private fun formatElapsed(totalSeconds: Long): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return "%02d:%02d".format(m, s)
}
