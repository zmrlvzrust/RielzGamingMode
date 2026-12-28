package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.cvar.CVarCatalog
import com.example.core.cvar.CVarCategory
import com.example.core.cvar.CVarEntry
import com.example.core.cvar.CVarGameProfile
import com.example.core.cvar.CVarRisk
import com.example.core.cvar.CVarTier
import com.example.ui.components.CyberCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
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
fun CVarLibraryScreen(
    onCopiedMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }
    var selectedGame by remember { mutableStateOf(CVarGameProfile.WUWA) }
    var selectedTier by remember { mutableStateOf(CVarTier.PERF) }
    var selectedCategory by remember { mutableStateOf(CVarCategory.ALL) }
    var expandedKey by remember { mutableStateOf<String?>(null) }

    val filtered = remember(query, selectedGame, selectedCategory) {
        CVarCatalog.forGame(selectedGame).filter { entry ->
            val catOk = selectedCategory == CVarCategory.ALL || entry.category == selectedCategory
            val qOk = query.isBlank() ||
                entry.name.contains(query, ignoreCase = true) ||
                entry.explanation.contains(query, ignoreCase = true) ||
                entry.recommendedText.contains(query, ignoreCase = true) ||
                entry.benefit.contains(query, ignoreCase = true)
            catOk && qOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        SubScreenTopBar(
            title = "Daftar CVar Complete",
            subtitle = "${filtered.size} CVar • WuWa, NTE, Silver Palace & UE3/4/5",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Game Filter Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "PILIH GAME",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CVarGameProfile.entries.forEach { game ->
                            val active = game == selectedGame
                            FilterChip(
                                selected = active,
                                onClick = { selectedGame = game },
                                label = { Text(game.label) },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TacticalPurple.copy(alpha = 0.22f),
                                    selectedLabelColor = NeonCyan,
                                    containerColor = CarbonSurface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = active,
                                    borderColor = GlassStroke,
                                    selectedBorderColor = NeonCyan.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier.testTag("cvar_game_${game.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Preset Engine.ini Export Card
            item {
                GamePresetExportCard(
                    game = selectedGame,
                    tier = selectedTier,
                    onSelectTier = { selectedTier = it },
                    onCopyAll = {
                        val snippet = CVarCatalog.buildEngineIniSnippet(selectedGame, selectedTier)
                        clipboard.setText(AnnotatedString(snippet))
                        onCopiedMessage("Engine.ini ${selectedGame.label} (${selectedTier.label}) disalin!")
                    }
                )
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = NeonCyan) },
                    placeholder = { Text("Cari (ScreenPercentage, Lumen, PoolSize, Shadow...)") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cvar_search_input")
                )
            }

            // Category Filter Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CVarCategory.entries.forEach { cat ->
                        val active = cat == selectedCategory
                        FilterChip(
                            selected = active,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.16f),
                                selectedLabelColor = NeonCyan,
                                containerColor = CarbonSurface
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = GlassStroke,
                                selectedBorderColor = NeonCyan.copy(alpha = 0.55f)
                            )
                        )
                    }
                }
            }

            // Honest Notice
            item {
                CyberCard(cornerRadius = 18.dp, borderColor = ThermalWarm.copy(alpha = 0.35f), contentPadding = 12.dp) {
                    Text(
                        text = "Jujur & aman: Android 11+ non-root melarang aplikasi otomatis menulis file config game pihak ketiga. Salin snippet Engine.ini di atas lalu tempel manual lewat file manager Shizuku (ZArchiver / MT Manager) bila game mendukungnya, dan selalu patuhi aturan ToS game.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            items(filtered, key = { it.name }) { entry ->
                CVarCard(
                    entry = entry,
                    expanded = expandedKey == entry.name,
                    onToggleExpand = {
                        expandedKey = if (expandedKey == entry.name) null else entry.name
                    },
                    onCopyValue = { label, value ->
                        val text = "${entry.name}=$value"
                        clipboard.setText(AnnotatedString(text))
                        onCopiedMessage("Disalin ($label): $text")
                    }
                )
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun GamePresetExportCard(
    game: CVarGameProfile,
    tier: CVarTier,
    onSelectTier: (CVarTier) -> Unit,
    onCopyAll: () -> Unit
) {
    CyberCard(
        cornerRadius = 22.dp,
        borderColor = NeonCyan.copy(alpha = 0.38f),
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(NeonCyan.copy(alpha = 0.24f), ElectricBlue.copy(alpha = 0.08f))
                        )
                    )
                    .border(0.8.dp, NeonCyan.copy(alpha = 0.36f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${game.fullName} • ${game.engineVersion}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = game.summaryNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Path: ${game.configPathHint}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = ElectricBlue,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CVarTier.entries.forEach { t ->
                val selected = t == tier
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) NeonCyan.copy(alpha = 0.18f) else ElevatedCarbon)
                        .border(
                            0.8.dp,
                            if (selected) NeonCyan.copy(alpha = 0.6f) else GlassStroke,
                            RoundedCornerShape(50)
                        )
                        .clickable { onSelectTier(t) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = t.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) NeonCyan else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onCopyAll,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("cvar_copy_all_preset")
        ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Salin Semua Engine.ini (${tier.label})", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CVarCard(
    entry: CVarEntry,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onCopyValue: (String, String) -> Unit
) {
    val riskColor = when (entry.riskLevel) {
        CVarRisk.LOW -> ThermalGood
        CVarRisk.MEDIUM -> ThermalWarm
        CVarRisk.HIGH -> ThermalCritical
    }

    CyberCard(cornerRadius = 20.dp, onClick = onToggleExpand, contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = NeonCyan
                )
                Text(
                    text = "${entry.category.label} • ${entry.engineTag}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            StatusPill(entry.riskLevel.label.substringBefore(" "), riskColor)
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = TextMuted
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(entry.explanation, style = MaterialTheme.typography.bodySmall, color = TextPrimary)

        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(NeonCyan.copy(alpha = 0.08f))
                .border(0.6.dp, NeonCyan.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = "Bagusnya: ${entry.recommendedText}",
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan,
                fontWeight = FontWeight.Medium
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoKeyValueRow("Manfaat", entry.benefit, ThermalGood)
                InfoKeyValueRow("Risiko", entry.risk, riskColor)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Ketuk salah satu nilai untuk menyalin:",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CopyValueChip("Kentang", entry.perfValue, ThermalGood, Modifier.weight(1f)) {
                        onCopyValue("Kentang", entry.perfValue)
                    }
                    CopyValueChip("Seimbang", entry.balancedValue, ElectricBlue, Modifier.weight(1f)) {
                        onCopyValue("Seimbang", entry.balancedValue)
                    }
                    CopyValueChip("HD", entry.qualityValue, TacticalPurple, Modifier.weight(1f)) {
                        onCopyValue("HD", entry.qualityValue)
                    }
                }
            }
        }
    }
}

@Composable
private fun CopyValueChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(0.7.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1
        )
    }
}
