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
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanDim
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
    var filterIndex by remember { mutableIntStateOf(0) } // 0 = Semua, 1 = Target, 2 = Manual

    val iconMap = remember(installedApps) { installedApps.associate { it.packageName to it.icon } }
    val filteredProfiles = remember(gameProfiles, filterIndex, selectedGamePackage) {
        when (filterIndex) {
            1 -> gameProfiles.filter { it.packageName == selectedGamePackage }
            2 -> gameProfiles.filter { it.isManuallyAdded }
            else -> gameProfiles
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        val columns = when {
            maxWidth >= 700.dp -> 4
            maxWidth >= 480.dp -> 3
            else -> 2
        }
        val gridItems = remember(filteredProfiles) { filteredProfiles.map<GameProfileEntity, GameProfileEntity?> { it } + null }
        val rows = remember(gridItems, columns) { gridItems.chunked(columns) }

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

            // Filter Pills (Ref #4 style)
            item {
                val filterLabels = listOf("Semua", "Target", "Manual")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filterLabels.forEachIndexed { idx, label ->
                        val active = filterIndex == idx
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) Brush.horizontalGradient(listOf(NeonCyan, NeonCyanDim))
                                    else Brush.verticalGradient(listOf(Color(0xFF0C2038), CarbonSurface))
                                )
                                .border(
                                    0.8.dp,
                                    if (active) NeonCyan else ElectricBlue.copy(alpha = 0.25f),
                                    RoundedCornerShape(50)
                                )
                                .clickable { filterIndex = idx }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) ObsidianBlack else TextSecondary
                            )
                        }
                    }
                }
            }

            if (filteredProfiles.isEmpty() && filterIndex != 0) {
                item {
                    CyberCard(cornerRadius = 22.dp) {
                        Text(
                            text = "Belum ada game pada filter ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                items(rows) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { profile ->
                            if (profile == null) {
                                AddGamePosterTile(
                                    onClick = { showAddDialog = true },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                val isSelected = profile.packageName == selectedGamePackage
                                val iconDrawable = iconMap[profile.packageName]
                                GamePosterCard(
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
                        }
                        repeat(columns - rowItems.size) {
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
                            label = { Text(p.title) }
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
private fun GamePosterCard(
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
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (isSelected) listOf(Color(0xFF123659), Color(0xFF091B30))
                    else listOf(Color(0xFF0D233B), Color(0xFF071322))
                )
            )
            .border(
                width = if (isSelected) 1.3.dp else 0.8.dp,
                brush = Brush.verticalGradient(
                    if (isSelected) listOf(NeonCyan, NeonCyanDim.copy(alpha = 0.35f))
                    else listOf(ElectricBlue.copy(alpha = 0.25f), ElectricBlue.copy(alpha = 0.05f))
                ),
                shape = shape
            )
            .clickable(onClick = onSelect)
            .padding(10.dp)
            .testTag("game_card_${profile.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Poster artwork box with icon & star badge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.radialGradient(
                        listOf(
                            if (isSelected) NeonCyan.copy(alpha = 0.26f) else ElectricBlue.copy(alpha = 0.14f),
                            Color(0xFF061222)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (iconDrawable != null) {
                val bmp = remember(profile.packageName) {
                    runCatching { iconDrawable.toBitmap(128, 128).asImageBitmap() }.getOrNull()
                }
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = profile.appName,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                } else {
                    Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(34.dp))
                }
            } else {
                Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(34.dp))
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(AccentAmber),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Target Game",
                        tint = ObsidianBlack,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        Text(
            text = profile.appName,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetaBadge(
                text = when (profile.graphicsApi) {
                    "VULKAN" -> "VK"
                    "GLES32" -> "GL"
                    else -> "AUTO"
                },
                tint = TacticalPurple
            )
            MetaBadge(
                text = "${(profile.downscaleFactor * 100).toInt()}%",
                tint = AccentEmerald
            )
        }

        // Launch CTA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.horizontalGradient(listOf(NeonCyan, NeonCyanDim)))
                .clickable(onClick = onLaunch)
                .testTag("launch_game_${profile.packageName}"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = "Launch", tint = ObsidianBlack, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(3.dp))
            Text("MAIN", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ObsidianBlack)
        }

        // Compact secondary controls (48dp touch targets preserved via IconButton)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("edit_game_${profile.packageName}")
            ) {
                Icon(Icons.Filled.Tune, contentDescription = "Edit profile", tint = NeonCyan, modifier = Modifier.size(18.dp))
            }
            TextButton(
                onClick = onOpenResApi,
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.testTag("resapi_game_${profile.packageName}")
            ) {
                Text("API", style = MaterialTheme.typography.labelSmall, color = TacticalPurple, fontWeight = FontWeight.Bold)
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("remove_game_${profile.packageName}")
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Remove game", tint = ThermalCritical, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AddGamePosterTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .height(246.dp)
            .clip(shape)
            .background(Color(0xFF071626))
            .border(1.dp, ElectricBlue.copy(alpha = 0.34f), shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(NeonCyan.copy(alpha = 0.14f))
                .border(0.9.dp, NeonCyan.copy(alpha = 0.50f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Tambah Game", tint = NeonCyan, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Tambah Game",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Buat profil baru",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MetaBadge(text: String, tint: Color = TextSecondary) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.14f))
            .border(0.6.dp, tint.copy(alpha = 0.28f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}
