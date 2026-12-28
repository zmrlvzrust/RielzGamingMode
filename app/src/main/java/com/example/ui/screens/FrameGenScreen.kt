package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.framegen.FrameGenBackend
import com.example.core.framegen.FrameGenCompatibilityReport
import com.example.core.framegen.FrameGenCompatibilityTier
import com.example.core.framegen.FrameGenMode
import com.example.core.framegen.FrameGenProfile
import com.example.core.telemetry.TelemetrySnapshot
import com.example.data.prefs.FrameGenSettings
import com.example.ui.components.CyberCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TacticalPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalCritical
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm
import kotlin.math.sin

@Composable
fun FrameGenScreen(
    report: FrameGenCompatibilityReport?,
    fgSettings: FrameGenSettings,
    telemetry: TelemetrySnapshot,
    onUpdateSettings: (FrameGenSettings) -> Unit,
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) BackHandler(onBack = onBack)

    val selectedBackend = FrameGenBackend.entries.firstOrNull { it.id == fgSettings.backendId } ?: FrameGenBackend.SHIZUKU
    val selectedMode = FrameGenMode.entries.firstOrNull { it.id == fgSettings.modeId } ?: FrameGenMode.OFF
    val selectedProfile = FrameGenProfile.entries.firstOrNull { it.id == fgSettings.profileId } ?: FrameGenProfile.BALANCED

    val thermalSafetyLock = telemetry.batteryTempC >= 43f
    val labActive = selectedMode != FrameGenMode.OFF && !thermalSafetyLock

    val transition = rememberInfiniteTransition(label = "framegenLab")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "labPhase"
    )

    val interpLagMs = if (labActive) {
        val base = when (selectedProfile) {
            FrameGenProfile.LOW_LATENCY -> 5.0f
            FrameGenProfile.RECORD_SAFE -> 6.8f
            FrameGenProfile.BALANCED -> 7.8f
            FrameGenProfile.CINEMATIC -> 11.2f
            FrameGenProfile.CUSTOM -> 6.0f + fgSettings.blendStrength * 6.5f
        }
        base * (selectedMode.multiplier - 1f).coerceAtLeast(0f)
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        if (onBack != null) {
            SubScreenTopBar(
                title = "FrameGen (RecordSafe)",
                subtitle = "Shizuku / MediaProjection Lab • Aman Record & Live",
                onBack = onBack
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val preview = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_framegen_banner_1798381649674)
                } else null
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(
                            1.1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    (if (labActive) TacticalPurple else NeonCyan).copy(alpha = 0.68f),
                                    Color.White.copy(alpha = 0.08f)
                                )
                            ),
                            RoundedCornerShape(24.dp)
                        )
                ) {
                    AsyncImage(
                        model = R.drawable.img_framegen_banner_1798381649674,
                        contentDescription = "FrameGen RecordSafe banner",
                        placeholder = preview,
                        error = preview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(ObsidianBlack.copy(alpha = 0.25f), ObsidianBlack.copy(alpha = 0.90f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatusPill(
                                label = "SIMULASI & PROBE",
                                color = ThermalGood,
                                icon = Icons.Filled.Videocam
                            )
                            StatusPill(selectedBackend.label.substringBefore(" "), NeonCyan)
                        }
                        Column {
                            Text(
                                "FrameGen Preview (Simulasi)",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                "Cek kompatibilitas GPU asli & simulasi jeda interpolasi",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Honest Android notice
            item {
                CyberCard(cornerRadius = 20.dp, borderColor = ThermalWarm.copy(alpha = 0.4f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = ThermalWarm)
                        Text("Status Kejujuran Sistem", style = MaterialTheme.typography.titleSmall, color = ThermalWarm)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Android non-root melarang injeksi frame ke game pihak ketiga (dan berisiko anti-cheat). Manfaat asli di layar ini adalah Probe Kompatibilitas GPU/Vulkan/RAM perangkatmu, sedangkan grafik multiplier & slider hanya simulasi visual efek lag/ghosting.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Backend Selector: Shizuku / MediaProjection RecordSafe
            item {
                CyberCard(cornerRadius = 22.dp) {
                    SectionHeader(
                        title = "Mode Backend (Default Shizuku)",
                        subtitle = "Pilih jalur aman untuk perekaman layar & TikTok Live"
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FrameGenBackend.entries.forEach { b ->
                            val selected = selectedBackend == b
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateSettings(fgSettings.copy(backendId = b.id)) },
                                label = { Text(b.label) },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.16f),
                                    selectedLabelColor = NeonCyan,
                                    containerColor = CarbonSurface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = GlassStroke,
                                    selectedBorderColor = NeonCyan.copy(alpha = 0.55f)
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(selectedBackend.description, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Aman direkam & live: layar ini tidak memasang hook, overlay DRM, atau modifikasi binary game apa pun.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ThermalGood
                    )
                }
            }

            // Metrics Row
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile(
                        label = "Source FPS",
                        value = telemetry.measuredAppFps?.let { it.toInt().toString() } ?: "N/A",
                        unit = if (telemetry.measuredAppFps != null) "fps" else "",
                        badge = "ASLI",
                        accent = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Multiplier Lab",
                        value = if (labActive) "${selectedMode.shortLabel}" else "OFF",
                        badge = "MODEL",
                        accent = TacticalPurple,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Est. Lag",
                        value = if (labActive) "+${"%.1f".format(interpLagMs)}" else "0.0",
                        unit = "ms",
                        badge = if (labActive) "LAB" else "IDLE",
                        accent = if (labActive) ThermalWarm else ThermalGood,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Preset Multiplier Combo Cepat
            item {
                CyberCard(cornerRadius = 22.dp) {
                    SectionHeader(
                        title = "Preset Multiplier Combo Cepat",
                        subtitle = if (thermalSafetyLock) "Terkunci OFF sementara (>= 43°C)" else "Pilih rasio interpolasi lab secara instan"
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FrameGenMode.entries.forEach { m ->
                            val selected = selectedMode == m
                            FilterChip(
                                selected = selected,
                                enabled = !thermalSafetyLock || m == FrameGenMode.OFF,
                                onClick = { onUpdateSettings(fgSettings.copy(modeId = m.id)) },
                                label = { Text(m.label) },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TacticalPurple.copy(alpha = 0.2f),
                                    selectedLabelColor = NeonCyan
                                )
                            )
                        }
                    }
                }
            }

            // Template Flow & Shader + Custom Sliders
            item {
                CyberCard(cornerRadius = 22.dp) {
                    SectionHeader(
                        title = "Template Flow & Shader",
                        subtitle = "Pilih preset stabil & halus atau atur manual"
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FrameGenProfile.entries.forEach { p ->
                            val selected = selectedProfile == p
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateSettings(
                                        fgSettings.copy(
                                            profileId = p.id,
                                            flowSensitivity = if (p == FrameGenProfile.CUSTOM) fgSettings.flowSensitivity else p.flowSensitivity,
                                            blendStrength = if (p == FrameGenProfile.CUSTOM) fgSettings.blendStrength else p.blendStrength,
                                            shaderSharpness = if (p == FrameGenProfile.CUSTOM) fgSettings.shaderSharpness else p.shaderSharpness,
                                            edgeProtection = if (p == FrameGenProfile.CUSTOM) fgSettings.edgeProtection else p.edgeProtection
                                        )
                                    )
                                },
                                label = { Text(p.label) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.18f),
                                    selectedLabelColor = NeonCyan,
                                    containerColor = CarbonSurface,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = GlassStroke,
                                    selectedBorderColor = NeonCyan.copy(alpha = 0.60f)
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(selectedProfile.description, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Spacer(Modifier.height(10.dp))

                    Text("Motion Flow Sensitivity: ${(fgSettings.flowSensitivity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    Slider(
                        value = fgSettings.flowSensitivity,
                        onValueChange = { onUpdateSettings(fgSettings.copy(profileId = FrameGenProfile.CUSTOM.id, flowSensitivity = it)) },
                        valueRange = 0.2f..1.0f
                    )
                    Text("Optical Blend Strength: ${(fgSettings.blendStrength * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    Slider(
                        value = fgSettings.blendStrength,
                        onValueChange = { onUpdateSettings(fgSettings.copy(profileId = FrameGenProfile.CUSTOM.id, blendStrength = it)) },
                        valueRange = 0.0f..1.0f
                    )
                    Text("Shader Sharpness: ${(fgSettings.shaderSharpness * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    Slider(
                        value = fgSettings.shaderSharpness,
                        onValueChange = { onUpdateSettings(fgSettings.copy(profileId = FrameGenProfile.CUSTOM.id, shaderSharpness = it)) },
                        valueRange = 0.0f..1.0f
                    )
                    Text("Edge Protection (Anti-Ghosting): ${(fgSettings.edgeProtection * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    Slider(
                        value = fgSettings.edgeProtection,
                        onValueChange = { onUpdateSettings(fgSettings.copy(profileId = FrameGenProfile.CUSTOM.id, edgeProtection = it)) },
                        valueRange = 0.0f..1.0f
                    )
                }
            }

            // Motion-Vector Preview Canvas
            item {
                CyberCard(cornerRadius = 22.dp) {
                    SectionHeader(
                        title = "Preview Interpolasi Motion-Vector",
                        subtitle = "Atas: keyframe native • Bawah: simulasi blend optik lab"
                    )
                    Spacer(Modifier.height(8.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(124.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianBlack.copy(alpha = 0.72f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    ) {
                        val w = size.width
                        val h = size.height
                        val pad = 28f
                        val steppedPhase = ((phase * 8f).toInt() / 8f)
                        val topX = pad + steppedPhase * (w - pad * 2)
                        val topY = h * 0.28f + sin(steppedPhase * 6.28f) * 14f

                        drawLine(Color.White.copy(alpha = 0.1f), Offset(pad, h * 0.28f), Offset(w - pad, h * 0.28f), 2f)
                        drawCircle(color = ElectricBlue, radius = 11f, center = Offset(topX, topY))

                        val interpSteps = if (labActive) (selectedMode.multiplier * 8f).coerceAtLeast(8f) else 8f
                        val smoothPhase = ((phase * interpSteps).toInt() / interpSteps)
                        val botX = pad + smoothPhase * (w - pad * 2)
                        val botY = h * 0.72f + sin(smoothPhase * 6.28f) * 14f
                        drawLine(Color.White.copy(alpha = 0.1f), Offset(pad, h * 0.72f), Offset(w - pad, h * 0.72f), 2f)

                        if (labActive) {
                            val trailCount = (selectedMode.multiplier.toInt()).coerceIn(1, 4)
                            for (i in 1..trailCount) {
                                val ghostPhase = (smoothPhase - i * (0.015f + fgSettings.flowSensitivity * 0.02f)).coerceAtLeast(0f)
                                val gx = pad + ghostPhase * (w - pad * 2)
                                val gy = h * 0.72f + sin(ghostPhase * 6.28f) * 14f
                                drawLine(
                                    color = TacticalPurple.copy(alpha = (0.25f + fgSettings.blendStrength * 0.45f)),
                                    start = Offset(gx, gy),
                                    end = Offset(botX, botY),
                                    strokeWidth = 3f,
                                    cap = StrokeCap.Round
                                )
                                drawCircle(
                                    color = TacticalPurple.copy(alpha = (0.2f + fgSettings.blendStrength * 0.4f)),
                                    radius = 8f,
                                    center = Offset(gx, gy)
                                )
                            }
                        }
                        drawCircle(color = NeonCyan, radius = 11f, center = Offset(botX, botY))
                    }
                }
            }

            // Hardware Compatibility Report
            if (report != null) {
                item {
                    val tierColor = when (report.tier) {
                        FrameGenCompatibilityTier.FULLY_SUPPORTED -> ThermalGood
                        FrameGenCompatibilityTier.PARTIALLY_SUPPORTED -> NeonCyan
                        FrameGenCompatibilityTier.EXPERIMENTAL -> ThermalWarm
                        FrameGenCompatibilityTier.UNSUPPORTED -> ThermalCritical
                    }
                    CyberCard(cornerRadius = 22.dp, borderColor = tierColor.copy(alpha = 0.4f)) {
                        SectionHeader(
                            title = "Probe Kompatibilitas Hardware",
                            trailing = { StatusPill(report.tier.label.substringBefore(" (").uppercase(), tierColor) }
                        )
                        InfoKeyValueRow("Android", report.androidVersionLabel)
                        InfoKeyValueRow("GPU Renderer", report.gpuRenderer, NeonCyan)
                        InfoKeyValueRow("Vulkan", report.vulkanLabel)
                        InfoKeyValueRow("OpenGL ES", report.glesLabel)
                        InfoKeyValueRow("RAM Total", "${"%.1f".format(report.ramGb)} GB")
                        InfoKeyValueRow("Max Refresh", "${report.maxRefreshHz.toInt()} Hz")
                        InfoKeyValueRow("External Game Hook", "Tidak Didukung (Android)", ThermalWarm)
                        Spacer(Modifier.height(4.dp))
                        Text(report.reason, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
