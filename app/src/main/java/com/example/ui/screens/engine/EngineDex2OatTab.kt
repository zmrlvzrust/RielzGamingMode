package com.example.ui.screens.engine

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.GameProfileEntity
import com.example.ui.components.AccentSectionBanner
import com.example.ui.components.CyberCard
import com.example.ui.components.ShizukuRequiredBanner
import com.example.ui.components.StatusPill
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
import com.example.viewmodel.DexOptState

@Composable
fun EngineDex2OatTab(
    gameProfiles: List<GameProfileEntity>,
    selectedGamePackage: String?,
    shizukuReady: Boolean,
    dexOptState: DexOptState,
    shellExecutionLog: String,
    onRunDex2Oat: (String, String, Boolean) -> Unit,
    onRunCompact: () -> Unit,
    onResetDexopt: (String) -> Unit,
    onApplyCpuPriority: (String, Boolean) -> Unit,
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
    var forceRecompile by remember { mutableStateOf(false) }
    val active = gameProfiles.firstOrNull { it.packageName == chosenPkg }
    val hasTarget = chosenPkg.isNotBlank()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!shizukuReady) {
            ShizukuRequiredBanner(
                onOpenShizuku = onOpenShizuku,
                message = "Kompilasi Dex2OAT, Prioritas CPU, dan Game Mode membutuhkan Shizuku aktif."
            )
        }

        // Target APK selector
        CyberCard(cornerRadius = 22.dp) {
            AccentSectionBanner(
                title = "FORCE DEX2OAT & ART COMPILER",
                subtitle = "Optimasi bytecode ART untuk launch lebih cepat & minim stutter",
                icon = Icons.Filled.Build
            )
            Spacer(Modifier.height(10.dp))
            Box {
                OutlinedButton(
                    onClick = { menuOpen = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dex2oat_picker_button")
                ) {
                    Text(
                        text = active?.appName ?: chosenPkg.ifBlank { "Pilih Game Target" },
                        color = if (hasTarget) NeonCyan else TextMuted,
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
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Forced Recompile (-f)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text("Paksa kompilasi ulang walau sudah teroptimasi", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
                Switch(checked = forceRecompile, onCheckedChange = { forceRecompile = it })
            }
        }

        // 5 Dex2OAT modes + Reset
        DexModeCard(
            title = "Speed Mode (speed)",
            desc = "Kompilasi penuh semua method ke native code untuk respons cepat & stabil.",
            badge = "REKOMENDASI",
            accent = NeonCyan,
            enabled = hasTarget && shizukuReady && !dexOptState.isRunning,
            onClick = { onRunDex2Oat(chosenPkg, "speed", forceRecompile) }
        )
        DexModeCard(
            title = "Speed Profile (speed-profile)",
            desc = "Kompilasi bagian yang sering dipakai saja. Hemat storage & proses cepat.",
            badge = "SEIMBANG",
            accent = ThermalGood,
            enabled = hasTarget && shizukuReady && !dexOptState.isRunning,
            onClick = { onRunDex2Oat(chosenPkg, "speed-profile", forceRecompile) }
        )
        DexModeCard(
            title = "Everything Mode (everything)",
            desc = "Kompilasi maksimum seluruh DEX. Butuh ruang lebih besar & HP hangat sementara.",
            badge = "MAKSIMUM",
            accent = TacticalPurple,
            enabled = hasTarget && shizukuReady && !dexOptState.isRunning,
            onClick = { onRunDex2Oat(chosenPkg, "everything", forceRecompile) }
        )
        DexModeCard(
            title = "Space Mode (space)",
            desc = "Mode ringkas (hemat ruang penyimpanan) sambil tetap menjaga optimasi dasar.",
            badge = "RINGKAS",
            accent = ElectricBlue,
            icon = Icons.Filled.Compress,
            enabled = hasTarget && shizukuReady && !dexOptState.isRunning,
            onClick = { onRunDex2Oat(chosenPkg, "space", forceRecompile) }
        )
        DexModeCard(
            title = "Compact (bg-dexopt-job)",
            desc = "Menjalankan pemadatan & optimasi ART latar belakang bawaan sistem Android.",
            badge = "SISTEM",
            accent = com.example.ui.theme.AccentTeal,
            enabled = shizukuReady && !dexOptState.isRunning,
            onClick = onRunCompact
        )
        DexModeCard(
            title = "Reset DEXOPT (--reset)",
            desc = "Kembalikan hasil kompilasi target APK ke kondisi default Android.",
            badge = "RESET",
            accent = ThermalWarm,
            icon = Icons.Filled.RestartAlt,
            enabled = hasTarget && shizukuReady && !dexOptState.isRunning,
            onClick = { onResetDexopt(chosenPkg) }
        )

        // Prioritas CPU & Game Mode card
        CyberCard(cornerRadius = 22.dp, borderColor = NeonCyan.copy(alpha = 0.4f)) {
            AccentSectionBanner(
                title = "PRIORITAS CPU & GAME MODE",
                subtitle = "cmd game mode performance + percobaan renice -10 (best-effort non-root)",
                icon = Icons.Filled.Memory
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onApplyCpuPriority(chosenPkg, true) },
                    enabled = hasTarget && shizukuReady,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("cpu_priority_max_button")
                ) {
                    Text("Prioritas Maksimal", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onApplyCpuPriority(chosenPkg, false) },
                    enabled = hasTarget && shizukuReady,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(0.9f).height(48.dp)
                ) {
                    Text("Standar", maxLines = 1)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Catatan jujur: Game Mode resmi aktif di semua Android 12+. Perintah renice negatif (-10) sering ditolak kernel non-root — status aslinya tampil di Log Shell di bawah.",
                style = MaterialTheme.typography.labelSmall,
                color = ThermalWarm
            )
        }

        // Status Dex2OAT
        CyberCard(
            cornerRadius = 20.dp,
            borderColor = when (dexOptState.lastSuccess) {
                true -> ThermalGood.copy(alpha = 0.55f)
                false -> ThermalCritical.copy(alpha = 0.55f)
                null -> GlassStroke
            }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (dexOptState.isRunning) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NeonCyan, strokeWidth = 2.dp)
                    Text("Menjalankan ${dexOptState.activeModeLabel}...", style = MaterialTheme.typography.titleSmall, color = NeonCyan)
                } else {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = when (dexOptState.lastSuccess) {
                            true -> ThermalGood
                            false -> ThermalCritical
                            null -> TextMuted
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (dexOptState.lastDurationMs > 0) "Log Kompilasi (${dexOptState.lastDurationMs / 1000}s)" else "Log Kompilasi",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(dexOptState.lastOutput, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = TextSecondary)
        }

        // Live Shizuku Shell Execution Log
        CyberCard(cornerRadius = 20.dp, contentPadding = 12.dp) {
            AccentSectionBanner(
                title = "LOG EKSEKUSI SHIZUKU SHELL",
                icon = Icons.Filled.Terminal
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBlack.copy(alpha = 0.78f))
                    .border(1.dp, GlassStroke, RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = shellExecutionLog,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = NeonCyan.copy(alpha = 0.9f),
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
private fun DexModeCard(
    title: String,
    desc: String,
    badge: String,
    accent: Color,
    enabled: Boolean,
    icon: ImageVector = Icons.Filled.Build,
    onClick: () -> Unit
) {
    CyberCard(
        cornerRadius = 20.dp,
        contentPadding = 13.dp,
        onClick = if (enabled) onClick else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = if (enabled) 0.16f else 0.06f))
                    .border(0.8.dp, accent.copy(alpha = if (enabled) 0.45f else 0.1f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = if (enabled) accent else TextMuted, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = if (enabled) TextPrimary else TextMuted)
                Text(desc, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            StatusPill(badge, if (enabled) accent else TextMuted)
        }
    }
}
