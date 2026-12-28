package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.RestoreSnapshotEntity
import com.example.ui.components.CyberCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.NeonActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShizukuRequiredBanner
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalGood

@Composable
fun SystemRestoreScreen(
    snapshots: List<RestoreSnapshotEntity>,
    shizukuReady: Boolean,
    onRestoreSnapshot: (RestoreSnapshotEntity) -> Unit,
    onRestoreAll: () -> Unit,
    onOpenShizuku: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SubScreenTopBar(
            title = "System Restore",
            subtitle = "Safely revert settings modified by Ariel",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!shizukuReady && snapshots.any { it.appliedViaShizuku }) {
                item {
                    ShizukuRequiredBanner(
                        onOpenShizuku = onOpenShizuku,
                        message = "Shizuku must be connected to revert saved display/system settings."
                    )
                }
            }

            item {
                NeonActionButton(
                    text = "Restore All & Stop HUD",
                    icon = Icons.Filled.Restore,
                    onClick = onRestoreAll,
                    testTag = "restore_all_system_button"
                )
            }

            item {
                SectionHeader(
                    title = "Tracked Modifications (${snapshots.size})",
                    subtitle = "Ariel only restores settings that it explicitly modified."
                )
            }

            if (snapshots.isEmpty()) {
                item {
                    CyberCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(ThermalGood.copy(alpha = 0.22f), ThermalGood.copy(alpha = 0.06f))
                                        )
                                    )
                                    .border(0.9.dp, ThermalGood.copy(alpha = 0.36f), RoundedCornerShape(20.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ThermalGood, modifier = Modifier.size(30.dp))
                            }
                            Text("System Is Clean", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Text(
                                "No modified system settings are currently recorded. Any display, density, refresh rate, or timeout changes will appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(snapshots, key = { it.key }) { snap ->
                    CyberCard(cornerRadius = 20.dp) {
                        Text(snap.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = NeonCyan)
                        Spacer(Modifier.height(4.dp))
                        InfoKeyValueRow("Original Baseline", snap.originalValue, ThermalGood)
                        InfoKeyValueRow("Applied Value", snap.appliedValue)
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onRestoreSnapshot(snap) },
                            enabled = !snap.appliedViaShizuku || shizukuReady,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.8.dp, NeonCyan.copy(alpha = 0.38f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("REVERT THIS SETTING", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
