package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.shizuku.ShizukuStatus
import com.example.data.db.GameProfileEntity
import com.example.ui.components.CyberCard
import com.example.ui.components.NeonActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShizukuRequiredBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm

@Composable
fun PerAppGpuFilterScreen(
    gameProfiles: List<GameProfileEntity>,
    selectedGamePackage: String?,
    shizukuStatus: ShizukuStatus,
    onSaveProfile: (GameProfileEntity, Boolean) -> Unit,
    onOpenShizuku: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var chosenPkg by remember(gameProfiles, selectedGamePackage) {
        mutableStateOf(
            selectedGamePackage?.takeIf { pkg -> gameProfiles.any { it.packageName == pkg } }
                ?: gameProfiles.firstOrNull()?.packageName
        )
    }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val activeProfile = gameProfiles.firstOrNull { it.packageName == chosenPkg }

    var anisotropic by remember(activeProfile) { mutableIntStateOf(activeProfile?.anisotropicLevel ?: 0) }
    var texFilter by remember(activeProfile) { mutableStateOf(activeProfile?.textureFilterMode ?: "BALANCED") }
    var useGameDriver by remember(activeProfile) { mutableStateOf(activeProfile?.useUpdatableGameDriver ?: false) }
    var downscale by remember(activeProfile) { mutableFloatStateOf(activeProfile?.downscaleFactor ?: 1.0f) }
    var targetFps by remember(activeProfile) { mutableIntStateOf(activeProfile?.targetFpsCap ?: 0) }
    var autoDnd by remember(activeProfile) { mutableStateOf(activeProfile?.autoDndEnabled ?: false) }
    var autoBrightLock by remember(activeProfile) { mutableStateOf(activeProfile?.autoLockBrightness ?: false) }
    var brightValue by remember(activeProfile) { mutableFloatStateOf((activeProfile?.autoBrightnessValue ?: 180).toFloat()) }
    var imageStab by remember(activeProfile) { mutableStateOf(activeProfile?.imageStabilizationEnabled ?: false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SubScreenTopBar(
            title = "Pengaturan GPU per APK",
            subtitle = "Anisotropik, Tekstur, Downscale & Launch Automation",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!shizukuStatus.isReady) {
                item {
                    ShizukuRequiredBanner(
                        onOpenShizuku = onOpenShizuku,
                        message = "Downscale per-game (cmd game set), Game Driver, DND & Kunci Kecerahan butuh Shizuku."
                    )
                }
            }

            // 1. APK Picker
            item {
                CyberCard(borderColor = NeonCyan.copy(alpha = 0.4f)) {
                    SectionHeader(
                        title = "Pilih Aplikasi / Game",
                        subtitle = "Atur profil GPU & downscale khusus untuk APK ini"
                    )
                    Spacer(Modifier.height(6.dp))
                    Box {
                        OutlinedButton(
                            onClick = { dropdownExpanded = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.9.dp, NeonCyan.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gpu_apk_picker_button")
                        ) {
                            Text(
                                text = activeProfile?.appName ?: "Belum ada game di Library",
                                color = NeonCyan
                            )
                        }
                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            gameProfiles.forEach { profile ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(profile.appName, style = MaterialTheme.typography.bodyMedium)
                                            Text(profile.packageName, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                    },
                                    onClick = {
                                        chosenPkg = profile.packageName
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    if (activeProfile != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(activeProfile.packageName, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }

            // 2. Per-App GPU Settings (Anisotropic + Texture Filtering)
            item {
                CyberCard {
                    SectionHeader(
                        title = "Pengaturan GPU per APK",
                        subtitle = "Catatan Profil Lokal (tidak diinjeksi ke shader game)",
                        trailing = { StatusPill("PROFIL LOKAL", ThermalWarm) }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Penyaringan Anisotropik (Anisotropic Filtering)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    val anisoLevels = listOf(0 to "Nonaktif", 2 to "2x", 4 to "4x", 8 to "8x", 16 to "16x")
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        anisoLevels.forEach { (level, label) ->
                            FilterChip(
                                selected = anisotropic == level,
                                onClick = { anisotropic = level },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = NeonCyan,
                                    containerColor = CarbonSurface,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = anisotropic == level,
                                    borderColor = GlassStroke,
                                    selectedBorderColor = NeonCyan
                                ),
                                modifier = Modifier.testTag("aniso_chip_$level")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Filter Tekstur (Texture Filtering)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    val textureModes = listOf(
                        "SPEED" to "Kecepatan Diutamakan",
                        "BALANCED" to "Ekualisasi",
                        "QUALITY" to "Kualitas Pertama"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        textureModes.forEach { (id, label) ->
                            FilterChip(
                                selected = texFilter == id,
                                onClick = { texFilter = id },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = NeonCyan,
                                    containerColor = CarbonSurface,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = texFilter == id,
                                    borderColor = GlassStroke,
                                    selectedBorderColor = NeonCyan
                                ),
                                modifier = Modifier.testTag("texture_chip_${id.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Updatable Game Driver (Android 10+)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text("Via Shizuku global opt-in jika OEM menyediakan driver", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = useGameDriver,
                            onCheckedChange = { useGameDriver = it },
                            enabled = shizukuStatus.isReady
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Catatan jujur: Android non-root tidak mengizinkan injeksi Anisotropic/Texture Filter paksa ke shader game orang lain. Pilihan ini tersimpan sebagai profil target & dipadukan dengan optimasi resmi yang didukung (Game Driver + Downscale).",
                        style = MaterialTheme.typography.labelSmall,
                        color = ThermalWarm
                    )
                }
            }

            // 3. Per-Game Downscale & FPS Cap (cmd game set)
            item {
                CyberCard(borderColor = NeonCyan.copy(alpha = 0.35f)) {
                    SectionHeader(
                        title = "Per-Game Downscale (Android 12+)",
                        subtitle = "Turunkan resolusi render game saja — layar HP tetap tajam",
                        trailing = {
                            Icon(Icons.Filled.DisplaySettings, contentDescription = null, tint = NeonCyan)
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Skala Resolusi Game: ${(downscale * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Slider(
                        value = downscale,
                        onValueChange = { downscale = it },
                        valueRange = 0.50f..1.00f
                    )
                    val scaleQuick = listOf(0.50f, 0.65f, 0.75f, 0.85f, 1.00f)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        scaleQuick.forEach { sc ->
                            val selected = kotlin.math.abs(downscale - sc) < 0.03f
                            FilterChip(
                                selected = selected,
                                onClick = { downscale = sc },
                                label = { Text("${(sc * 100).toInt()}%") },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.20f),
                                    selectedLabelColor = NeonCyan,
                                    containerColor = CarbonSurface,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = GlassStroke,
                                    selectedBorderColor = NeonCyan.copy(alpha = 0.65f)
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("Target Batas FPS (jika OEM mendukung)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    val fpsCaps = listOf(0 to "Default", 30 to "30", 45 to "45", 60 to "60", 90 to "90", 120 to "120")
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        fpsCaps.forEach { (fps, label) ->
                            val selected = targetFps == fps
                            FilterChip(
                                selected = selected,
                                onClick = { targetFps = fps },
                                label = { Text(label) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.20f),
                                    selectedLabelColor = NeonCyan,
                                    containerColor = CarbonSurface,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = GlassStroke,
                                    selectedBorderColor = NeonCyan.copy(alpha = 0.65f)
                                )
                            )
                        }
                    }
                }
            }

            // 4. Launch & Forget Automation
            item {
                CyberCard {
                    SectionHeader(
                        title = "Otomasi Launch & Forget",
                        subtitle = "Aktif otomatis saat launch game, kembali normal saat keluar",
                        trailing = { Icon(Icons.Filled.AutoFixHigh, contentDescription = null, tint = ThermalGood) }
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Otomatis Do Not Disturb (DND)", color = TextPrimary)
                        Switch(checked = autoDnd, onCheckedChange = { autoDnd = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Kunci Kecerahan Layar", color = TextPrimary)
                        Switch(checked = autoBrightLock, onCheckedChange = { autoBrightLock = it })
                    }
                    if (autoBrightLock) {
                        Text("Level Kecerahan: ${brightValue.toInt()}/255", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Slider(value = brightValue, onValueChange = { brightValue = it }, valueRange = 20f..255f)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Stabilisasi Gambar (Frame Pacing)", color = TextPrimary)
                            Text("Kunci refresh rate stabil untuk mengurangi micro-stutter", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(checked = imageStab, onCheckedChange = { imageStab = it })
                    }
                }
            }

            if (activeProfile != null) {
                item {
                    val buildUpdated = {
                        activeProfile.copy(
                            anisotropicLevel = anisotropic,
                            textureFilterMode = texFilter,
                            useUpdatableGameDriver = useGameDriver,
                            downscaleFactor = downscale,
                            targetFpsCap = targetFps,
                            autoDndEnabled = autoDnd,
                            autoLockBrightness = autoBrightLock,
                            autoBrightnessValue = brightValue.toInt(),
                            imageStabilizationEnabled = imageStab
                        )
                    }
                    NeonActionButton(
                        text = if (shizukuStatus.isReady) "Simpan & Terapkan via Shizuku" else "Simpan Profil GPU",
                        icon = Icons.Filled.Check,
                        onClick = { onSaveProfile(buildUpdated(), shizukuStatus.isReady) },
                        testTag = "save_gpu_filter_profile_button"
                    )
                }
            }
        }
    }
}
