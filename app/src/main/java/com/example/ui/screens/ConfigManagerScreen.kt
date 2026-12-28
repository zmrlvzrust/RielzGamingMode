package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.config.ConfigFileType
import com.example.core.config.ConfigPreset
import com.example.core.config.EngineConfigCatalog
import com.example.core.config.GameConfigTarget
import com.example.core.config.GraphicPatchItem
import com.example.core.device.DeviceInfoSnapshot
import com.example.ui.components.AccentSectionBanner
import com.example.ui.components.CyberCard
import com.example.ui.components.NeonActionButton
import com.example.ui.components.ShizukuRequiredBanner
import com.example.ui.components.StatusPill
import com.example.data.db.GameProfileEntity
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentIris
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedCarbon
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

@Composable
fun ConfigManagerScreen(
    deviceInfo: DeviceInfoSnapshot?,
    batteryTempC: Float,
    shizukuReady: Boolean,
    configTargets: List<GameConfigTarget>,
    gameProfiles: List<GameProfileEntity>,
    configTargetId: String,
    activeConfigText: String,
    configStatusLog: String,
    configBusy: Boolean,
    onSelectTarget: (String) -> Unit,
    onScanGamePaths: (String, String) -> Unit,
    onSaveCustomTarget: (String, String, String, String) -> Unit,
    onUpdateText: (String) -> Unit,
    onLoadFile: (GameConfigTarget, ConfigFileType) -> Unit,
    onSaveFile: (GameConfigTarget, ConfigFileType, String, Boolean) -> Unit,
    onDeleteFile: (GameConfigTarget, ConfigFileType) -> Unit,
    onApplyPreset: (GameConfigTarget, ConfigPreset, Boolean) -> Unit,
    onApplyPatches: (GameConfigTarget, List<GraphicPatchItem>) -> Unit,
    onImportZipUri: (Uri, GameConfigTarget) -> Unit,
    onCopiedMessage: (String) -> Unit,
    onOpenShizuku: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var subTab by remember { mutableIntStateOf(0) }
    var targetMenuOpen by remember { mutableStateOf(false) }
    var scanMenuOpen by remember { mutableStateOf(false) }
    var showCustomPathDialog by remember { mutableStateOf(false) }
    var spoofAdreno825 by remember { mutableStateOf(false) }
    var activeFileType by remember { mutableStateOf(ConfigFileType.ENGINE) }

    val selectedPatches = remember {
        mutableStateMapOf<String, Boolean>().apply {
            EngineConfigCatalog.graphicPatches.forEach { put(it.id, it.defaultChecked) }
        }
    }

    val target = remember(configTargetId, configTargets) {
        configTargets.firstOrNull { it.id == configTargetId }
            ?: configTargets.firstOrNull()
            ?: EngineConfigCatalog.targets.first()
    }
    val analysis = remember(deviceInfo, batteryTempC) {
        EngineConfigCatalog.analyzeDevice(deviceInfo, batteryTempC)
    }

    val zipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportZipUri(uri, target)
    }

    val subTabs = listOf("Preset Siap Pakai", "Editor INI Game", "Patch Grafis")

    Column(modifier = Modifier.fillMaxSize()) {
        // Glass Pill Segmented Tab Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(50))
                .background(CarbonSurface.copy(alpha = 0.86f))
                .border(1.dp, GlassStroke, RoundedCornerShape(50))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            subTabs.forEachIndexed { idx, label ->
                val active = subTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (active) Brush.horizontalGradient(listOf(AccentEmerald.copy(alpha = 0.92f), NeonCyan.copy(alpha = 0.85f)))
                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable { subTab = idx }
                        .testTag("config_subtab_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) ObsidianBlack else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        AnimatedContent(
            targetState = subTab,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "configSubTab"
        ) { tab ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!shizukuReady) {
                    item {
                        ShizukuRequiredBanner(
                            onOpenShizuku = onOpenShizuku,
                            message = "Menulis Engine.ini & ekstrak ZIP ke /Android/data/ membutuhkan Shizuku aktif. Tanpa Shizuku kamu tetap bisa salin manual."
                        )
                    }
                }

                // Target Game Selector
                item {
                    CyberCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
                        AccentSectionBanner(
                            title = "TARGET GAME CONFIG",
                            subtitle = target.packageName,
                            icon = Icons.Filled.Tune,
                            accent = AccentEmerald
                        )
                        Spacer(Modifier.height(10.dp))
                        Box {
                            OutlinedButton(
                                onClick = { targetMenuOpen = true },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("config_target_picker")
                            ) {
                                Text(target.label, color = AccentEmerald, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            DropdownMenu(expanded = targetMenuOpen, onDismissRequest = { targetMenuOpen = false }) {
                                configTargets.forEach { t ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(t.label, style = MaterialTheme.typography.bodyMedium)
                                                Text(t.packageName, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                            }
                                        },
                                        onClick = {
                                            onSelectTarget(t.id)
                                            targetMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedButton(
                                    onClick = { scanMenuOpen = true },
                                    enabled = gameProfiles.isNotEmpty() && !configBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("config_autoscan_button")
                                ) {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (shizukuReady) "Auto-Scan Game" else "Scan (Shizuku)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                DropdownMenu(expanded = scanMenuOpen, onDismissRequest = { scanMenuOpen = false }) {
                                    gameProfiles.forEach { gp ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(gp.appName, style = MaterialTheme.typography.bodyMedium)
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
                                onClick = { showCustomPathDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(46.dp).testTag("config_custom_path_button")
                            ) {
                                Icon(Icons.Filled.EditLocationAlt, contentDescription = null, tint = AccentIris, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Path Manual", maxLines = 1)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = target.baseConfigDir,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                when (tab) {
                    0 -> {
                        // Spec Analysis Card
                        item {
                            CyberCard(
                                cornerRadius = 22.dp,
                                borderColor = if (analysis.isHot) ThermalWarm else NeonCyan.copy(alpha = 0.55f)
                            ) {
                                AccentSectionBanner(
                                    title = "ANALISIS SPESIFIKASI OTOMATIS",
                                    subtitle = "${analysis.socTierLabel} • ${"%.1f".format(batteryTempC)}°C",
                                    icon = Icons.Filled.AutoAwesome,
                                    accent = if (analysis.isHot) ThermalWarm else NeonCyan
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = analysis.recommendedSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.04f))
                                        .border(0.8.dp, GlassStroke, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = if (spoofAdreno825) "Mode Spoof: Adreno 825 (dp.Override)" else "Mode Bersih: No Spoof Device",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (spoofAdreno825) ThermalWarm else ThermalGood
                                        )
                                        Text(
                                            text = analysis.spoofAdvice,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Switch(
                                        checked = spoofAdreno825,
                                        onCheckedChange = { spoofAdreno825 = it }
                                    )
                                }
                            }
                        }

                        // 5 Vulkan-Only Presets
                        items(EngineConfigCatalog.presets.size) { i ->
                            val preset = EngineConfigCatalog.presets[i]
                            val isRecommended = preset.id == analysis.recommendedPresetId
                            PresetCard(
                                preset = preset,
                                isRecommended = isRecommended,
                                spoofEnabled = spoofAdreno825,
                                busy = configBusy,
                                shizukuReady = shizukuReady,
                                onApply = { onApplyPreset(target, preset, spoofAdreno825) },
                                onCopy = {
                                    val txt = EngineConfigCatalog.applySpoofFlag(preset.engineIniContent, spoofAdreno825)
                                    clipboard.setText(AnnotatedString(txt))
                                    onCopiedMessage("Engine.ini '${preset.title}' disalin!")
                                }
                            )
                        }
                    }

                    1 -> {
                        // Editor INI Game + SAF ZIP Import
                        item {
                            CyberCard(cornerRadius = 22.dp, borderColor = TacticalPurple.copy(alpha = 0.55f)) {
                                AccentSectionBanner(
                                    title = "EKSTRAK CONFIG (.ZIP)",
                                    subtitle = "Pilih file ZIP config via Android Photo/File Picker aman (tanpa izin storage luas)",
                                    icon = Icons.Filled.FolderZip,
                                    accent = TacticalPurple
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { zipPicker.launch(arrayOf("application/zip", "application/octet-stream")) },
                                    enabled = shizukuReady && !configBusy,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("config_import_zip_button")
                                ) {
                                    Icon(Icons.Filled.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Pilih & Ekstrak .ZIP ke ${target.label}")
                                }
                            }
                        }

                        item {
                            CyberCard(cornerRadius = 22.dp) {
                                AccentSectionBanner(
                                    title = "EDITOR INI GAME",
                                    subtitle = activeFileType.fileName,
                                    icon = Icons.Filled.Description
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ConfigFileType.entries.forEach { ft ->
                                        val selected = ft == activeFileType
                                        FilterChip(
                                            selected = selected,
                                            onClick = { activeFileType = ft },
                                            label = { Text(ft.fileName) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = NeonCyan.copy(alpha = 0.18f),
                                                selectedLabelColor = NeonCyan,
                                                containerColor = ElevatedCarbon
                                            )
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = activeConfigText,
                                    onValueChange = onUpdateText,
                                    textStyle = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp,
                                        color = TextPrimary
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = GlassStroke,
                                        focusedContainerColor = ObsidianBlack.copy(alpha = 0.72f),
                                        unfocusedContainerColor = ObsidianBlack.copy(alpha = 0.65f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 240.dp, max = 380.dp)
                                        .testTag("config_ini_editor")
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onLoadFile(target, activeFileType) },
                                        enabled = !configBusy,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Baca", maxLines = 1)
                                    }
                                    Button(
                                        onClick = { onSaveFile(target, activeFileType, activeConfigText, true) },
                                        enabled = !configBusy,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Simpan", fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(activeConfigText))
                                            onCopiedMessage("Teks ${activeFileType.fileName} disalin!")
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Salin", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { onDeleteFile(target, activeFileType) },
                                        enabled = shizukuReady && !configBusy,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = null, tint = ThermalCritical, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Hapus", color = ThermalCritical, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // Patch Grafis Checklist
                        item {
                            CyberCard(cornerRadius = 22.dp) {
                                AccentSectionBanner(
                                    title = "PATCH GRAFIS INSTAN",
                                    subtitle = "Centang tweak yang ingin disuntikkan ke Engine.ini (otomatis backup .bak)",
                                    icon = Icons.Filled.Bolt
                                )
                                Spacer(Modifier.height(8.dp))
                                EngineConfigCatalog.graphicPatches.forEach { patch ->
                                    val checked = selectedPatches[patch.id] == true
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (checked) NeonCyan.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.03f))
                                            .border(
                                                0.8.dp,
                                                if (checked) NeonCyan.copy(alpha = 0.45f) else GlassStroke,
                                                RoundedCornerShape(14.dp)
                                            )
                                            .clickable { selectedPatches[patch.id] = !checked }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { selectedPatches[patch.id] = it },
                                            colors = CheckboxDefaults.colors(checkedColor = NeonCyan, checkmarkColor = ObsidianBlack)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = patch.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TextPrimary,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                StatusPill(patch.category, ElectricBlue)
                                            }
                                            Text(
                                                text = patch.description,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                NeonActionButton(
                                    text = "Terapkan Patch Grafis ke Engine.ini",
                                    icon = Icons.Filled.CheckCircle,
                                    onClick = {
                                        val chosen = EngineConfigCatalog.graphicPatches.filter { selectedPatches[it.id] == true }
                                        onApplyPatches(target, chosen)
                                    },
                                    testTag = "apply_graphic_patches_button"
                                )
                            }
                        }
                    }
                }

                // Live Config Log Box
                item {
                    CyberCard(cornerRadius = 18.dp, contentPadding = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("LOG STATUS CONFIG", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NeonCyan)
                            if (configBusy) CircularProgressIndicator(modifier = Modifier.size(16.dp), color = NeonCyan, strokeWidth = 2.dp)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = configStatusLog,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }

    if (showCustomPathDialog) {
        var pkg by remember { mutableStateOf(target.packageName) }
        var label by remember { mutableStateOf(target.label.substringBefore(" (")) }
        var cfgDir by remember { mutableStateOf(target.baseConfigDir) }
        var logPath by remember { mutableStateOf(target.logFilePath) }
        AlertDialog(
            onDismissRequest = { showCustomPathDialog = false },
            containerColor = ElevatedCarbon,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Atur Path Config & Log Manual", style = MaterialTheme.typography.titleMedium, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Nama Game") }, singleLine = true)
                    OutlinedTextField(value = pkg, onValueChange = { pkg = it }, label = { Text("Package Name") }, singleLine = true)
                    OutlinedTextField(
                        value = cfgDir,
                        onValueChange = { cfgDir = it },
                        label = { Text("Folder Config (Android/data/...)") },
                        maxLines = 3
                    )
                    OutlinedTextField(
                        value = logPath,
                        onValueChange = { logPath = it },
                        label = { Text("Path File .log (opsional)") },
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pkg.isNotBlank() && cfgDir.isNotBlank()) {
                        onSaveCustomTarget(pkg, label.ifBlank { pkg }, cfgDir, logPath)
                    }
                    showCustomPathDialog = false
                }) {
                    Text("SIMPAN", color = AccentEmerald, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomPathDialog = false }) { Text("BATAL", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun PresetCard(
    preset: ConfigPreset,
    isRecommended: Boolean,
    spoofEnabled: Boolean,
    busy: Boolean,
    shizukuReady: Boolean,
    onApply: () -> Unit,
    onCopy: () -> Unit
) {
    CyberCard(
        cornerRadius = 22.dp,
        borderColor = if (isRecommended) NeonCyan.copy(alpha = 0.72f) else GlassStroke,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = preset.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            StatusPill(
                label = if (isRecommended) "TERBAIK" else preset.badge,
                color = if (isRecommended) ThermalGood else NeonCyan
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(preset.chipHint, style = MaterialTheme.typography.labelSmall, color = ElectricBlue, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        Text(preset.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill("${preset.targetFps} FPS", NeonCyan)
            StatusPill("Skala ${preset.screenPercent}%", ElectricBlue)
            StatusPill("Pool ${preset.poolSizeMb}MB", TacticalPurple)
            StatusPill("GC ${preset.gcIntervalSec}s", ThermalGood)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onCopy,
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(0.9f).height(48.dp)
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Salin INI", maxLines = 1)
            }
            Button(
                onClick = onApply,
                enabled = !busy,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack),
                modifier = Modifier.weight(1.2f).height(48.dp)
            ) {
                Text(
                    text = if (shizukuReady) "Terapkan${if (spoofEnabled) " +Spoof" else ""}" else "Muat Editor",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}
