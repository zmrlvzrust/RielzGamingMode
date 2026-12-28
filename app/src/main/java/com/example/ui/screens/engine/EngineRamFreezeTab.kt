package com.example.ui.screens.engine

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.games.InstalledAppItem
import com.example.core.telemetry.TelemetrySnapshot
import com.example.data.db.FrozenAppEntity
import com.example.data.db.ProtectedAppEntity
import com.example.ui.components.AccentSectionBanner
import com.example.ui.components.CyberCard
import com.example.ui.components.MetricTile
import com.example.ui.components.NeonActionButton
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
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EngineRamFreezeTab(
    telemetry: TelemetrySnapshot,
    shizukuReady: Boolean,
    selectedGameName: String?,
    selectedGamePkg: String?,
    installedApps: List<InstalledAppItem>,
    protectedApps: List<ProtectedAppEntity>,
    frozenApps: List<FrozenAppEntity>,
    ramCleanLog: String,
    onKillAllSafe: () -> Unit,
    onTrimCacheSafe: () -> Unit,
    onFreezeMultiple: (List<InstalledAppItem>, String) -> Unit,
    onUnfreezeApp: (FrozenAppEntity) -> Unit,
    onUnfreezeAll: () -> Unit,
    onOpenShizuku: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var freezeMode by remember { mutableStateOf("SUSPEND") }
    val selectedBatch = remember { mutableStateMapOf<String, Boolean>() }

    val frozenPkgs = remember(frozenApps) { frozenApps.map { it.packageName }.toSet() }
    val protectedPkgs = remember(protectedApps, selectedGamePkg) {
        protectedApps.map { it.packageName }.toSet() + listOfNotNull(selectedGamePkg)
    }
    val freezerCandidates = remember(installedApps, search, frozenPkgs, protectedPkgs) {
        installedApps.filter {
            !it.isSystemApp &&
                it.packageName !in protectedPkgs &&
                it.packageName !in frozenPkgs &&
                (search.isBlank() || it.appName.contains(search, true) || it.packageName.contains(search, true))
        }
    }
    val checkedApps = freezerCandidates.filter { selectedBatch[it.packageName] == true }
    val isPerfActive = frozenApps.isNotEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!shizukuReady) {
            ShizukuRequiredBanner(
                onOpenShizuku = onOpenShizuku,
                message = "Kill All Safe, pm trim-caches 999G + sync, dan Mode Performa (App Freezer Batch) butuh Shizuku."
            )
        }

        // RAM Summary
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile(
                label = "RAM Terpakai",
                value = "${telemetry.ramUsagePercent.toInt()}",
                unit = "%",
                badge = "${"%.1f".format(telemetry.ramUsedMb / 1024f)}/${"%.0f".format(telemetry.ramTotalMb / 1024f)}G",
                accent = if (telemetry.ramUsagePercent > 85f) ThermalWarm else NeonCyan,
                progress = telemetry.ramUsagePercent / 100f,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "RAM Tersedia",
                value = "${telemetry.ramAvailMb}",
                unit = "MB",
                badge = telemetry.ramCachedMb?.let { "Cache ${it}M" } ?: "LIVE",
                accent = ThermalGood,
                modifier = Modifier.weight(1f)
            )
        }

        // Kill All & Trim Cache Card
        CyberCard(cornerRadius = 24.dp, borderColor = NeonCyan.copy(alpha = 0.4f)) {
            AccentSectionBanner(
                title = "RAM CLEANER & KILL ALL SAFE",
                subtitle = "pm trim-caches 999G && sync + Kill All dengan proteksi penuh",
                icon = Icons.Filled.CleaningServices
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                buildList {
                    add("SystemUI")
                    add("Launcher")
                    add("Keyboard")
                    add("Shizuku")
                    add("Wi-Fi/Telepon")
                    add("Ariel")
                    if (!selectedGameName.isNullOrBlank()) add("Game: $selectedGameName")
                }.forEach { label ->
                    StatusPill(label, ThermalGood, icon = Icons.Filled.Shield)
                }
            }
            Spacer(Modifier.height(10.dp))
            NeonActionButton(
                text = "Kill All Background (Protected)",
                icon = Icons.Filled.CleaningServices,
                onClick = onKillAllSafe,
                testTag = "kill_all_safe_button"
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onTrimCacheSafe,
                enabled = shizukuReady,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("trim_caches_button")
            ) {
                Text("Trim Cache 999G & Sync (Shizuku)")
            }
            Spacer(Modifier.height(8.dp))
            // HASIL PEMBERSIHAN MEMORI log box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBlack.copy(alpha = 0.78f))
                    .border(1.dp, GlassStroke, RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Column {
                    Text("HASIL PEMBERSIHAN MEMORI", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NeonCyan)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = ramCleanLog,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = TextSecondary,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // Mode Performa (App Freezer Batch) Card
        CyberCard(cornerRadius = 24.dp, borderColor = TacticalPurple.copy(alpha = 0.5f)) {
            AccentSectionBanner(
                title = "MODE PERFORMA (APP FREEZER)",
                subtitle = if (isPerfActive) "${frozenApps.size} aplikasi sedang dibekukan" else "Centang aplikasi berat lalu aktifkan Mode Performa sekaligus",
                icon = Icons.Filled.AcUnit,
                accent = TacticalPurple,
                trailing = { StatusPill(if (isPerfActive) "AKTIF" else "SIAGA", if (isPerfActive) TacticalPurple else TextMuted) }
            )
            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = freezeMode == "SUSPEND",
                    onClick = { freezeMode = "SUSPEND" },
                    label = { Text("Suspend (Aman)") }
                )
                FilterChip(
                    selected = freezeMode == "DISABLE",
                    onClick = { freezeMode = "DISABLE" },
                    label = { Text("Disable-User") }
                )
            }

            Spacer(Modifier.height(6.dp))
            // Main 1-button toggle
            NeonActionButton(
                text = if (isPerfActive) {
                    "Matikan Mode Performa (Cairkan ${frozenApps.size} App)"
                } else {
                    "Aktifkan Mode Performa (${checkedApps.size} dipilih)"
                },
                icon = if (isPerfActive) Icons.Filled.LockOpen else Icons.Filled.AcUnit,
                isActive = isPerfActive,
                onClick = {
                    if (isPerfActive) {
                        onUnfreezeAll()
                    } else if (checkedApps.isNotEmpty()) {
                        onFreezeMultiple(checkedApps, freezeMode)
                        selectedBatch.clear()
                    }
                },
                testTag = "toggle_perf_freezer_button"
            )

            if (frozenApps.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("SEDANG DIBEKUKAN:", style = MaterialTheme.typography.labelSmall, color = TacticalPurple, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                frozenApps.forEach { frozen ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(frozen.appName, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${frozen.freezeMode} • ${frozen.packageName}", style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        TextButton(onClick = { onUnfreezeApp(frozen) }) {
                            Text("Cairkan", color = ThermalGood)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = NeonCyan) },
                placeholder = { Text("Cari app untuk dibekukan...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = GlassStroke
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { freezerCandidates.forEach { selectedBatch[it.packageName] = true } }) {
                    Text("Pilih Semua (${freezerCandidates.size})", color = NeonCyan)
                }
                TextButton(onClick = { selectedBatch.clear() }) {
                    Text("Batal Semua", color = TextSecondary)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(freezerCandidates.take(50), key = { it.packageName }) { item ->
                    val checked = selectedBatch[item.packageName] == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (checked) ElectricBlue.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.03f))
                            .border(0.6.dp, if (checked) NeonCyan.copy(alpha = 0.45f) else GlassStroke, RoundedCornerShape(12.dp))
                            .clickable { selectedBatch[item.packageName] = !checked }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { selectedBatch[item.packageName] = it },
                            colors = CheckboxDefaults.colors(checkedColor = NeonCyan, checkmarkColor = ObsidianBlack)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.appName, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.packageName, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
