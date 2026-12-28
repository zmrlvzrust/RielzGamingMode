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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.config.GameConfigTarget
import com.example.data.db.GameProfileEntity
import com.example.ui.components.AccentSectionBanner
import com.example.ui.components.CyberCard
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentIris
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalCritical
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm

@Composable
fun EngineCrashLogTab(
    configTargets: List<GameConfigTarget>,
    gameProfiles: List<GameProfileEntity>,
    shizukuReady: Boolean,
    logLines: List<String>,
    statusText: String,
    onRefreshLog: (GameConfigTarget) -> Unit,
    onScanGamePaths: (String, String) -> Unit,
    onSaveCustomTarget: (String, String, String, String) -> Unit,
    onCopiedMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedTargetId by remember(configTargets) {
        mutableStateOf(
            configTargets.firstOrNull()?.id ?: ""
        )
    }
    var keyword by remember { mutableStateOf("") }
    var scanMenuOpen by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }

    val target = configTargets.firstOrNull { it.id == selectedTargetId }
        ?: configTargets.firstOrNull()

    val logFileName = target?.logFilePath?.substringAfterLast('/')?.ifBlank { "game.log" } ?: "game.log"

    val filtered = remember(logLines, keyword) {
        if (keyword.isBlank()) logLines
        else logLines.filter { it.contains(keyword, ignoreCase = true) }
    }

    CyberCard(cornerRadius = 24.dp, borderColor = AccentAmber.copy(alpha = 0.45f)) {
        AccentSectionBanner(
            title = "LOG GAME & CRASH",
            subtitle = "Membaca $logFileName langsung via Shizuku",
            icon = Icons.Filled.BugReport,
            accent = AccentAmber,
            trailing = {
                Row {
                    IconButton(
                        onClick = { if (target != null) onRefreshLog(target) },
                        enabled = target != null,
                        modifier = Modifier.testTag("crashlog_refresh_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Baca ulang log", tint = AccentAmber)
                    }
                    IconButton(
                        onClick = {
                            val txt = filtered.joinToString("\n")
                            if (txt.isNotBlank()) {
                                clipboard.setText(AnnotatedString(txt))
                                onCopiedMessage("Log crash disalin (${filtered.size} baris)")
                            }
                        }
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin log", tint = AccentEmerald, modifier = Modifier.size(20.dp))
                    }
                }
            }
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Membaca 150 baris terakhir dari file log game yang dipilih (mendukung auto-scan semua game atau path manual di /Android/data/).",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            configTargets.forEach { t ->
                val selected = t.id == target?.id
                FilterChip(
                    selected = selected,
                    onClick = { selectedTargetId = t.id },
                    label = { Text(t.label.substringBefore(" ("), maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentAmber.copy(alpha = 0.18f),
                        selectedLabelColor = AccentAmber,
                        containerColor = ElevatedCarbon
                    )
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { scanMenuOpen = true },
                    enabled = gameProfiles.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("crashlog_autoscan_button")
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = AccentEmerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (shizukuReady) "Auto-Scan" else "Scan (Shizuku)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                DropdownMenu(expanded = scanMenuOpen, onDismissRequest = { scanMenuOpen = false }) {
                    gameProfiles.forEach { gp ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(gp.appName)
                                    Text(gp.packageName, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            },
                            onClick = {
                                scanMenuOpen = false
                                onScanGamePaths(gp.packageName, gp.appName)
                            }
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = { showCustomDialog = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(46.dp).testTag("crashlog_custom_path_button")
            ) {
                Icon(Icons.Filled.EditLocationAlt, contentDescription = null, tint = AccentIris, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Path Manual", maxLines = 1)
            }
        }
        if (target != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = target.logFilePath,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = keyword,
            onValueChange = { keyword = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextMuted) },
            placeholder = { Text("Cari keyword (Error / Crash / Shader / Vulkan)...") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentAmber,
                unfocusedBorderColor = GlassStroke,
                focusedContainerColor = ObsidianBlack.copy(alpha = 0.65f),
                unfocusedContainerColor = ObsidianBlack.copy(alpha = 0.55f)
            ),
            modifier = Modifier.fillMaxWidth().testTag("crashlog_keyword_input")
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp, max = 420.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ObsidianBlack.copy(alpha = 0.85f))
                .border(0.8.dp, GlassStroke, RoundedCornerShape(18.dp))
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            if (filtered.isEmpty()) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    color = TextPrimary,
                    lineHeight = 18.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    filtered.forEach { line ->
                        val color = when {
                            line.contains("fatal", true) || line.contains("crash", true) || line.contains("error", true) -> ThermalCritical
                            line.contains("warn", true) || line.contains("shader", true) -> ThermalWarm
                            line.contains("vulkan", true) || line.contains("success", true) -> ThermalGood
                            else -> TextPrimary.copy(alpha = 0.9f)
                        }
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = color,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        var pkg by remember { mutableStateOf(target?.packageName.orEmpty()) }
        var label by remember { mutableStateOf(target?.label?.substringBefore(" (").orEmpty()) }
        var logPath by remember { mutableStateOf(target?.logFilePath.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            containerColor = ElevatedCarbon,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Path Log Game Manual", style = MaterialTheme.typography.titleMedium, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Nama Game") }, singleLine = true)
                    OutlinedTextField(value = pkg, onValueChange = { pkg = it }, label = { Text("Package Name") }, singleLine = true)
                    OutlinedTextField(
                        value = logPath,
                        onValueChange = { logPath = it },
                        label = { Text("Path File .log") },
                        placeholder = { Text("/storage/emulated/0/Android/data/.../game.log") },
                        singleLine = false,
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val cleanPkg = pkg.trim()
                    if (cleanPkg.isNotBlank()) {
                        val cfgFallback = target?.baseConfigDir ?: "/storage/emulated/0/Android/data/$cleanPkg/files"
                        onSaveCustomTarget(cleanPkg, label.ifBlank { cleanPkg }, cfgFallback, logPath)
                    }
                    showCustomDialog = false
                }) {
                    Text("SIMPAN", color = NeonCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) { Text("BATAL", color = TextSecondary) }
            }
        )
    }
}
