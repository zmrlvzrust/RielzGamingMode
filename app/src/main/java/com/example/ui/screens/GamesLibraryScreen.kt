package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.core.games.InstalledAppItem
import com.example.core.optimization.PerformancePreset
import com.example.core.optimization.ResolutionPreset
import com.example.data.db.GameProfileEntity
import com.example.ui.components.CyberCard
import com.example.ui.components.SectionHeader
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesLibraryScreen(
    gameProfiles: List<GameProfileEntity>,
    installedApps: List<InstalledAppItem>,
    selectedGamePackage: String?,
    onSelectGame: (String) -> Unit,
    onAddGameProfile: (GameProfileEntity) -> Unit,
    onRemoveGameProfile: (String) -> Unit,
    onLaunchGame: (GameProfileEntity) -> Unit,
    onOpenResApi: (String) -> Unit = {}
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<GameProfileEntity?>(null) }
    var appSearch by remember { mutableStateOf("") }

    val iconMap = remember(installedApps) { installedApps.associate { it.packageName to it.icon } }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        val columns = if (maxWidth >= 600.dp) 2 else 1
        val rows = remember(gameProfiles, columns) { gameProfiles.chunked(columns) }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = "Game Library",
                    subtitle = "${gameProfiles.size} profil game tersimpan lokal",
                    trailing = {
                        Button(
                            onClick = { showAddDialog = true },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = ObsidianBlack
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_game_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add game", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ADD", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            if (gameProfiles.isEmpty()) {
                item {
                    CyberCard(cornerRadius = 24.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(NeonCyan.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SportsEsports,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                text = "Belum ada game terdeteksi",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Tekan ADD untuk memilih game atau aplikasi dan membuat profil performa khusus.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(rows) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { profile ->
                            val isSelected = profile.packageName == selectedGamePackage
                            val iconDrawable = iconMap[profile.packageName]
                            GameShowcaseCard(
                                profile = profile,
                                isSelected = isSelected,
                                iconDrawable = iconDrawable,
                                onSelect = { onSelectGame(profile.packageName) },
                                onEdit = { editingProfile = profile },
                                onOpenResApi = { onOpenResApi(profile.packageName) },
                                onRemove = { onRemoveGameProfile(profile.packageName) },
                                onLaunch = { onLaunchGame(profile) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size < columns) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showAddDialog) {
        val existingPkgs = gameProfiles.map { it.packageName }.toSet()
        val filtered = installedApps.filter {
            it.packageName !in existingPkgs &&
                (appSearch.isBlank() || it.appName.contains(appSearch, true) || it.packageName.contains(appSearch, true))
        }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = ElevatedCarbon,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Add Game / App", color = NeonCyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = appSearch,
                        onValueChange = { appSearch = it },
                        label = { Text("Search installed apps") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_game_search")
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                    ) {
                        items(filtered.take(50), key = { it.packageName }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onAddGameProfile(
                                            GameProfileEntity(
                                                packageName = item.packageName,
                                                appName = item.appName,
                                                isManuallyAdded = true
                                            )
                                        )
                                        showAddDialog = false
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.appName, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        item.packageName,
                                        color = TextMuted,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (item.isDetectedGame) {
                                    StatusPill("GAME", ThermalGood)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("CLOSE", color = NeonCyan, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    editingProfile?.let { current ->
        var perf by remember(current) { mutableStateOf(current.performancePreset) }
        var res by remember(current) { mutableStateOf(current.resolutionPreset) }
        var api by remember(current) { mutableStateOf(current.graphicsApi) }
        var fpsCap by remember(current) { mutableIntStateOf(current.targetFpsCap) }
        var hudOn by remember(current) { mutableStateOf(current.hudEnabled) }
        var ramRec by remember(current) { mutableStateOf(current.ramRecommendationEnabled) }
        var thermalAlert by remember(current) { mutableStateOf(current.thermalAlertEnabled) }

        ModalBottomSheet(
            onDismissRequest = { editingProfile = null },
            containerColor = ElevatedCarbon,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Profile: ${current.appName}", style = MaterialTheme.typography.titleLarge, color = NeonCyan)

                Text("Performance Preset", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PerformancePreset.entries.forEach { p ->
                        FilterChip(
                            selected = perf == p.id,
                            onClick = { perf = p.id },
                            label = { Text(p.title.take(12)) }
                        )
                    }
                }

                Text("Graphics API Preference", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("AUTO" to "Auto", "VULKAN" to "Vulkan", "GLES32" to "OpenGL ES 3.2").forEach { (id, label) ->
                        FilterChip(
                            selected = api == id,
                            onClick = { api = id },
                            label = { Text(label) }
                        )
                    }
                }

                Text("Target FPS (30–120)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0, 30, 40, 45, 50, 60, 90, 120).forEach { cap ->
                        FilterChip(
                            selected = fpsCap == cap,
                            onClick = { fpsCap = cap },
                            label = { Text(if (cap == 0) "Default" else "$cap") }
                        )
                    }
                }

                Text("Resolution Preset", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ResolutionPreset.entries.take(4).forEach { r ->
                        FilterChip(
                            selected = res == r.id,
                            onClick = { res = r.id },
                            label = { Text(r.label.substringBefore(" ")) }
                        )
                    }
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-enable Floating HUD", color = TextPrimary)
                    Switch(checked = hudOn, onCheckedChange = { hudOn = it })
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("RAM Recommendations", color = TextPrimary)
                    Switch(checked = ramRec, onCheckedChange = { ramRec = it })
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Thermal Alerts", color = TextPrimary)
                    Switch(checked = thermalAlert, onCheckedChange = { thermalAlert = it })
                }
                Button(
                    onClick = {
                        onAddGameProfile(
                            current.copy(
                                performancePreset = perf,
                                resolutionPreset = res,
                                graphicsApi = api,
                                targetFpsCap = fpsCap,
                                hudEnabled = hudOn,
                                ramRecommendationEnabled = ramRec,
                                thermalAlertEnabled = thermalAlert,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                        editingProfile = null
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_game_profile_button")
                ) {
                    Text("SAVE PROFILE", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun GameShowcaseCard(
    profile: GameProfileEntity,
    isSelected: Boolean,
    iconDrawable: android.graphics.drawable.Drawable?,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onOpenResApi: () -> Unit,
    onRemove: () -> Unit,
    onLaunch: () -> Unit,
    modifier: Modifier = Modifier
) {
    CyberCard(
        borderColor = if (isSelected) NeonCyan else GlassStroke,
        cornerRadius = 24.dp,
        contentPadding = 14.dp,
        onClick = onSelect,
        modifier = modifier.testTag("game_card_${profile.packageName}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CarbonSurface)
                    .border(0.7.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (iconDrawable != null) {
                    val bmp = remember(profile.packageName) {
                        runCatching { iconDrawable.toBitmap(96, 96).asImageBitmap() }.getOrNull()
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = profile.appName,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(13.dp))
                        )
                    } else {
                        Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = NeonCyan)
                    }
                } else {
                    Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = NeonCyan)
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = profile.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isSelected) {
                        StatusPill("TARGET", ThermalGood)
                    }
                }
                Text(
                    text = profile.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MetaBadge(
                text = when (profile.graphicsApi) {
                    "VULKAN" -> "VULKAN"
                    "GLES32" -> "GLES 3.2"
                    else -> "API AUTO"
                },
                tint = TacticalPurple
            )
            MetaBadge(
                text = if (profile.targetFpsCap > 0) "${profile.targetFpsCap} FPS" else "FPS AUTO",
                tint = ElectricBlue
            )
            MetaBadge(
                text = "${(profile.downscaleFactor * 100).toInt()}% RES",
                tint = NeonCyan
            )
            MetaBadge(
                text = if (profile.hudEnabled) "HUD ON" else "HUD OFF",
                tint = TextSecondary
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.05f))
                        .testTag("edit_game_${profile.packageName}")
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = "Edit profile", tint = NeonCyan, modifier = Modifier.size(18.dp))
                }
                TextButton(
                    onClick = onOpenResApi,
                    modifier = Modifier.testTag("resapi_game_${profile.packageName}")
                ) {
                    Text("Res/API", style = MaterialTheme.typography.labelMedium, color = TacticalPurple)
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.05f))
                        .testTag("remove_game_${profile.packageName}")
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "Remove game", tint = ThermalCritical, modifier = Modifier.size(18.dp))
                }
            }
            Button(
                onClick = onLaunch,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonCyan,
                    contentColor = ObsidianBlack
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("launch_game_${profile.packageName}")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Launch", modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text("LAUNCH", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MetaBadge(text: String, tint: Color = TextSecondary) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.12f))
            .border(0.6.dp, tint.copy(alpha = 0.25f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}
