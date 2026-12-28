package com.example.ui.screens.engine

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.telemetry.GpuHardwareInfo
import com.example.data.db.GameProfileEntity
import com.example.ui.components.AccentSectionBanner
import com.example.ui.components.CyberCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.NeonActionButton
import com.example.ui.components.ShizukuRequiredBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm
import java.util.Locale

/**
 * Full CMD Downscale Resolusi Game (replacing removed wm size) + Game Graphics API & FPS control.
 */
@Composable
fun EngineResApiTab(
    gameProfiles: List<GameProfileEntity>,
    selectedGamePackage: String?,
    gpuInfo: GpuHardwareInfo,
    shizukuReady: Boolean,
    downscaleLog: String,
    onApplyDownscale: (String, Float) -> Unit,
    onResetDownscale: (String) -> Unit,
    onLaunchGame: (String) -> Unit,
    onRestartGame: (String) -> Unit,
    onApplyGameApiAndFps: (String, Boolean, Int) -> Unit,
    onResetGameApi: (String) -> Unit,
    onJumpToDex2Oat: () -> Unit,
    onOpenShizuku: () -> Unit
) {
    var chosenPkg by remember(gameProfiles, selectedGamePackage) {
        mutableStateOf(
            selectedGamePackage?.takeIf { p -> gameProfiles.any { it.packageName == p } }
                ?: gameProfiles.firstOrNull()?.packageName
                ?: ""
        )
    }
    var menuOpen by remember { mutableStateOf(false) }
    val active = gameProfiles.firstOrNull { it.packageName == chosenPkg }
    val hasTarget = chosenPkg.isNotBlank()

    var downscale by remember(active) { mutableFloatStateOf((active?.downscaleFactor ?: 1.0f).coerceIn(0.50f, 1.00f)) }
    var useVulkan by remember(active) {
        mutableStateOf((active?.graphicsApi ?: "VULKAN") !in setOf("GLES32", "GLES_32"))
    }
    var targetFps by remember(active) { mutableIntStateOf(if ((active?.targetFpsCap ?: 0) > 0) active!!.targetFpsCap else 60) }

    val ratioStr = "%.2f".format(Locale.US, downscale)
    val cmdPreview = if (hasTarget) "cmd game set --downscale $ratioStr $chosenPkg" else "cmd game set --downscale $ratioStr <package_game>"

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!shizukuReady) {
            ShizukuRequiredBanner(
                onOpenShizuku = onOpenShizuku,
                message = "CMD Downscale, Game API, dan batas FPS menggunakan Android GameManager via Shizuku (non-root)."
            )
        }

        // Target APK selector
        CyberCard(cornerRadius = 22.dp) {
            AccentSectionBanner(
                title = "CMD DOWNSCALE RESOLUSI GAME",
                subtitle = "Per-game render scaling resmi Android 12–16 (tanpa mengubah resolusi UI layar)",
                icon = Icons.Filled.AspectRatio
            )
            Spacer(Modifier.height(10.dp))
            Box {
                OutlinedButton(
                    onClick = { menuOpen = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("downscale_target_picker")
                ) {
                    Text(
                        text = active?.appName ?: chosenPkg.ifBlank { "Pilih Game Target" },
                        color = if (hasTarget) com.example.ui.theme.AccentAmber else TextMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    gameProfiles.forEach { p ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(p.appName)
                                    Text(p.packageName, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            },
                            onClick = {
                                chosenPkg = p.packageName
                                menuOpen = false
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            // Scale slider + quick preset chips
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Skala Resolusi Internal Game", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Text("${(downscale * 100).toInt()}% ($ratioStr)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NeonCyan)
            }
            Slider(
                value = downscale,
                onValueChange = { downscale = it },
                valueRange = 0.50f..1.00f,
                colors = SliderDefaults.colors(
                    thumbColor = NeonCyan,
                    activeTrackColor = NeonCyan,
                    inactiveTrackColor = ElevatedCarbon
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0.50f, 0.65f, 0.75f, 0.85f, 1.00f).forEach { s ->
                    val selected = kotlin.math.abs(downscale - s) < 0.025f
                    FilterChip(
                        selected = selected,
                        onClick = { downscale = s },
                        label = { Text("${(s * 100).toInt()}%") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                            selectedLabelColor = NeonCyan,
                            containerColor = ElevatedCarbon
                        )
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            // Live shell command preview box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBlack.copy(alpha = 0.78f))
                    .border(1.dp, GlassStroke, RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Column {
                    Text("PRATINJAU PERINTAH ADB/SHIZUKU:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$ $cmdPreview",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = NeonCyan,
                        fontSize = 11.5.sp
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            NeonActionButton(
                text = if (hasTarget) "Terapkan Downscale ${(downscale * 100).toInt()}%" else "Pilih Game Terlebih Dahulu",
                icon = Icons.Filled.Check,
                enabled = hasTarget,
                onClick = { if (hasTarget) onApplyDownscale(chosenPkg, downscale) },
                testTag = "apply_downscale_button"
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        downscale = 1.0f
                        if (hasTarget) onResetDownscale(chosenPkg)
                    },
                    enabled = hasTarget,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset 100%", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { if (hasTarget) onRestartGame(chosenPkg) },
                    enabled = hasTarget,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Restart", maxLines = 1)
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = { if (hasTarget) onLaunchGame(chosenPkg) },
                enabled = hasTarget,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Buka Game Target", fontWeight = FontWeight.Bold)
            }
        }

        // Graphics API & Target FPS Card
        CyberCard(cornerRadius = 22.dp) {
            AccentSectionBanner(
                title = "API GAME & GRAFIS ENGINE",
                subtitle = "cmd game mode 2 + patch Engine.ini otomatis (khusus game Unreal Engine)",
                icon = Icons.Filled.Tune,
                accent = com.example.ui.theme.AccentEmerald,
                trailing = { StatusPill(if (useVulkan) "VULKAN" else "GLES 3.2", if (useVulkan) ThermalGood else NeonCyan) }
            )
            Spacer(Modifier.height(6.dp))
            InfoKeyValueRow("Vulkan Hardware", gpuInfo.vulkanVersionString, if (gpuInfo.vulkanSupported) ThermalGood else ThermalWarm)
            InfoKeyValueRow("OpenGL ES", "OpenGL ES ${gpuInfo.glesMajorMinor}", NeonCyan)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = useVulkan,
                    onClick = { useVulkan = true },
                    label = { Text("Vulkan API (Tinggi)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ThermalGood.copy(alpha = 0.2f),
                        selectedLabelColor = ThermalGood,
                        containerColor = ElevatedCarbon
                    ),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = !useVulkan,
                    onClick = { useVulkan = false },
                    label = { Text("OpenGL ES 3.2") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                        selectedLabelColor = NeonCyan,
                        containerColor = ElevatedCarbon
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text("Target Batas FPS:", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(30, 45, 60, 90, 120).forEach { fps ->
                    FilterChip(
                        selected = targetFps == fps,
                        onClick = { targetFps = fps },
                        label = { Text("$fps FPS") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                            selectedLabelColor = NeonCyan,
                            containerColor = ElevatedCarbon
                        )
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { if (hasTarget) onApplyGameApiAndFps(chosenPkg, useVulkan, targetFps) },
                    enabled = hasTarget,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.AccentEmerald, contentColor = ObsidianBlack),
                    modifier = Modifier.weight(1.3f).height(48.dp).testTag("apply_game_api_button")
                ) {
                    Text("Terapkan Game API", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { if (hasTarget) onResetGameApi(chosenPkg) },
                    enabled = hasTarget,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(0.9f).height(48.dp)
                ) {
                    Text("Reset Standar", maxLines = 1)
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onJumpToDex2Oat,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text("Lanjut ke Dex2OAT & Prioritas CPU")
            }
        }

        // Execution log
        CyberCard(cornerRadius = 18.dp, contentPadding = 12.dp) {
            Text("LOG CMD DOWNSCALE & API", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NeonCyan)
            Spacer(Modifier.height(4.dp))
            Text(
                text = downscaleLog,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = TextSecondary
            )
        }
    }
}
