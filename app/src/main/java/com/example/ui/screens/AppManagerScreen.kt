package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.games.InstalledAppItem
import com.example.data.db.FrozenAppEntity
import com.example.ui.components.CyberCard
import com.example.ui.components.ShizukuRequiredBanner
import com.example.ui.components.StatusPill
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
fun AppManagerScreen(
    apps: List<InstalledAppItem>,
    frozenApps: List<FrozenAppEntity>,
    shizukuReady: Boolean,
    onRefresh: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onClearData: (String, String) -> Unit,
    onUninstall: (String, String) -> Unit,
    onFreezeOrThawSingle: (InstalledAppItem, Boolean) -> Unit,
    onDex2OatSingle: (String) -> Unit,
    onBatchFreeze: (List<InstalledAppItem>, Boolean) -> Unit,
    onBatchKill: (List<InstalledAppItem>) -> Unit,
    onBatchDex2Oat: (List<InstalledAppItem>) -> Unit,
    onCopiedMessage: (String) -> Unit,
    onOpenShizuku: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var tabIdx by remember { mutableIntStateOf(0) } // 0=Terpasang, 1=Sistem, 2=Nonaktif
    var query by remember { mutableStateOf("") }
    var detailApp by remember { mutableStateOf<InstalledAppItem?>(null) }
    val selectedPkgs = remember { mutableStateMapOf<String, Boolean>() }

    val frozenSet = remember(frozenApps) { frozenApps.map { it.packageName }.toSet() }

    val filtered = remember(apps, tabIdx, query, frozenSet) {
        apps.filter { app ->
            val tabMatch = when (tabIdx) {
                0 -> !app.isSystemApp
                1 -> app.isSystemApp
                else -> !app.isEnabled || app.packageName in frozenSet
            }
            val qMatch = query.isBlank() ||
                app.appName.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            tabMatch && qMatch
        }
    }

    val selectedApps = remember(apps, selectedPkgs.toMap()) {
        apps.filter { selectedPkgs[it.packageName] == true }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Glass Segmented Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0E253F), CarbonSurface.copy(alpha = 0.94f))
                    )
                )
                .border(
                    0.85.dp,
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f))
                    ),
                    RoundedCornerShape(50)
                )
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Terpasang", "Sistem", "Nonaktif").forEachIndexed { idx, label ->
                val active = tabIdx == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (active) Brush.horizontalGradient(listOf(ElectricBlue, NeonCyan))
                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable { tabIdx = idx }
                        .testTag("appmgr_tab_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) ObsidianBlack else TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        // Batch bar when apps selected
        if (selectedApps.isNotEmpty()) {
            CyberCard(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                cornerRadius = 18.dp,
                borderColor = NeonCyan.copy(alpha = 0.6f),
                contentPadding = 10.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedApps.size} dipilih",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan
                    )
                    TextButton(onClick = { selectedPkgs.clear() }) {
                        Text("Batal", color = TextSecondary)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BatchChip("Beku", Icons.Filled.AcUnit, TacticalPurple, Modifier.weight(1f)) {
                        onBatchFreeze(selectedApps, tabIdx != 2)
                        selectedPkgs.clear()
                    }
                    BatchChip("Kill", Icons.Filled.Stop, ThermalWarm, Modifier.weight(1f)) {
                        onBatchKill(selectedApps)
                        selectedPkgs.clear()
                    }
                    BatchChip("Dex2OAT", Icons.Filled.Build, NeonCyan, Modifier.weight(1f)) {
                        onBatchDex2Oat(selectedApps)
                        selectedPkgs.clear()
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!shizukuReady) {
                item {
                    ShizukuRequiredBanner(
                        onOpenShizuku = onOpenShizuku,
                        message = "Aksi Freeze, Clear Data, Uninstall, Kill, dan Dex2OAT membutuhkan Shizuku."
                    )
                }
            }
            items(filtered, key = { it.packageName }) { app ->
                val isFrozen = app.packageName in frozenSet || !app.isEnabled
                val isChecked = selectedPkgs[app.packageName] == true
                CyberCard(
                    cornerRadius = 20.dp,
                    borderColor = if (isChecked) NeonCyan.copy(alpha = 0.7f) else GlassStroke,
                    onClick = { detailApp = app },
                    contentPadding = 12.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppIconThumbnail(app.icon, app.appName, 44.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (app.isDetectedGame) StatusPill("GAME", NeonCyan)
                                if (isFrozen) StatusPill("BEKU", TacticalPurple)
                                if (app.versionName.isNotBlank()) {
                                    Text("v${app.versionName}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { selectedPkgs[app.packageName] = it },
                            colors = CheckboxDefaults.colors(checkedColor = NeonCyan, checkmarkColor = ObsidianBlack)
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(10.dp)) }
        }

        // Bottom Search Bar + Refresh
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = NeonCyan) },
                placeholder = { Text("Cari nama atau package (${filtered.size})...", maxLines = 1) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = GlassStroke,
                    focusedContainerColor = CarbonSurface,
                    unfocusedContainerColor = CarbonSurface
                ),
                modifier = Modifier.weight(1f).testTag("appmgr_search_input")
            )
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ElevatedCarbon)
                    .border(1.dp, GlassStroke, CircleShape)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh apps", tint = NeonCyan)
            }
        }
    }

    // APK Detail Dialog (styled directly after the attached screenshot, Electric Sapphire Blue!)
    detailApp?.let { app ->
        val isFrozen = app.packageName in frozenSet || !app.isEnabled
        ApkDetailDialog(
            app = app,
            isFrozen = isFrozen,
            onDismiss = { detailApp = null },
            onCopy = { label, value ->
                clipboard.setText(AnnotatedString(value))
                onCopiedMessage("$label disalin!")
            },
            onOpenAppInfo = { onOpenAppInfo(app.packageName) },
            onLaunch = {
                detailApp = null
                onLaunchApp(app.packageName)
            },
            onClearData = {
                onClearData(app.packageName, app.appName)
                detailApp = null
            },
            onUninstall = {
                onUninstall(app.packageName, app.appName)
                detailApp = null
            },
            onFreezeThaw = {
                onFreezeOrThawSingle(app, !isFrozen)
                detailApp = null
            },
            onDex2Oat = {
                onDex2OatSingle(app.packageName)
                detailApp = null
            }
        )
    }
}

@Composable
private fun BatchChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(0.8.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
    }
}

@Composable
private fun ApkDetailDialog(
    app: InstalledAppItem,
    isFrozen: Boolean,
    onDismiss: () -> Unit,
    onCopy: (String, String) -> Unit,
    onOpenAppInfo: () -> Unit,
    onLaunch: () -> Unit,
    onClearData: () -> Unit,
    onUninstall: () -> Unit,
    onFreezeThaw: () -> Unit,
    onDex2Oat: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(ElevatedCarbon, ObsidianBlack)))
                .border(
                    1.2.dp,
                    Brush.verticalGradient(listOf(NeonCyan.copy(alpha = 0.8f), ElectricBlue.copy(alpha = 0.35f))),
                    RoundedCornerShape(28.dp)
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIconThumbnail(app.icon, app.appName, 54.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Version Name: ${app.versionName.ifBlank { "-" }}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "Version Code: ${app.versionCode}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = TextPrimary)
                    }
                }

                // PackageName box
                CopyableInfoBox("PackageName", app.packageName) { onCopy("PackageName", app.packageName) }

                // InstallPath box
                CopyableInfoBox("InstallPath", app.installPath.ifBlank { "-" }) { onCopy("InstallPath", app.installPath) }

                // TargetSDK / MinSDK / AppInfo / Launch row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SdkMiniBox("TargetSDK", "SDK${app.targetSdk}", Modifier.weight(1f))
                    SdkMiniBox("MinSDK", "SDK${app.minSdk}", Modifier.weight(1f))
                    IconButton(
                        onClick = onOpenAppInfo,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(CarbonSurface)
                            .border(1.dp, GlassStroke, RoundedCornerShape(16.dp))
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = "Info Aplikasi", tint = NeonCyan)
                    }
                    IconButton(
                        onClick = onLaunch,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(CarbonSurface)
                            .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Buka Aplikasi", tint = NeonCyan)
                    }
                }

                // Stacked action cards
                DetailActionRow("Clear Data", "Hapus data aplikasi dan bebaskan penyimpanan", Icons.Filled.CleaningServices, NeonCyan, onClearData)
                DetailActionRow("Uninstall", "Copot aplikasi yang dipilih", Icons.Filled.Delete, ThermalCritical, onUninstall)
                DetailActionRow(
                    if (isFrozen) "Thaw (Aktifkan Kembali)" else "Freeze / Suspend",
                    if (isFrozen) "Cairkan aplikasi agar bisa dipakai kembali" else "Bekukan sementara agar hemat RAM & CPU",
                    Icons.Filled.AcUnit,
                    TacticalPurple,
                    onFreezeThaw
                )
                DetailActionRow("Dex2oat", "Kompilasi speed mode untuk aplikasi ini", Icons.Filled.Build, ThermalGood, onDex2Oat)
            }
        }
    }
}

@Composable
private fun CopyableInfoBox(label: String, value: String, onCopy: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianBlack.copy(alpha = 0.55f))
            .border(1.dp, GlassStroke, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                color = TextPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onCopy) {
            Icon(Icons.Filled.ContentCopy, contentDescription = "Salin $label", tint = NeonCyan, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SdkMiniBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CarbonSurface)
            .border(1.dp, GlassStroke, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
    }
}

@Composable
private fun DetailActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E253F), CarbonSurface.copy(alpha = 0.94f))
                )
            )
            .border(
                0.8.dp,
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.03f))
                ),
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.08f))
                    )
                )
                .border(0.8.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AppIconThumbnail(drawable: Drawable?, contentDescription: String, sizeDp: androidx.compose.ui.unit.Dp) {
    val bmp = remember(drawable) {
        drawable?.let { d ->
            runCatching {
                val b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                val c = Canvas(b)
                d.setBounds(0, 0, c.width, c.height)
                d.draw(c)
                b
            }.getOrNull()
        }
    }
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = Modifier.size(sizeDp).clip(RoundedCornerShape(14.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp)
                .clip(RoundedCornerShape(14.dp))
                .background(ElectricBlue.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Android, contentDescription = contentDescription, tint = NeonCyan)
        }
    }
}
