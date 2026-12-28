package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.shizuku.ShizukuStatus
import com.example.ui.components.CyberCard
import com.example.ui.components.GroupedListCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.SectionOverline
import com.example.ui.navigation.SubRoute
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentIris
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TacticalPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm

private data class ToolHubItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val route: SubRoute,
    val testTag: String
)

@Composable
fun SettingsHubScreen(
    shizukuStatus: ShizukuStatus,
    hasOverlayPermission: Boolean,
    hasUsageStatsPermission: Boolean,
    sessionCount: Int,
    snapshotCount: Int,
    onOpenSubRoute: (SubRoute) -> Unit
) {
    val overlayGroup = listOf(
        ToolHubItem(
            title = "FrameGen RecordSafe",
            subtitle = "Preset multiplier, Flow & Shader aman untuk rekam & live",
            icon = Icons.Filled.Layers,
            accent = AccentIris,
            route = SubRoute.FrameGen,
            testTag = "tools_framegen_row"
        ),
        ToolHubItem(
            title = "Game Library & Launcher",
            subtitle = "Daftar game terdeteksi, profil per-APK & peluncur cepat",
            icon = Icons.Filled.SportsEsports,
            accent = NeonCyan,
            route = SubRoute.GamesLibrary,
            testTag = "tools_games_library_row"
        ),
        ToolHubItem(
            title = "Floating HUD Studio",
            subtitle = "Overlay real-time transparan, side-panel & posisi HUD",
            icon = Icons.Filled.Layers,
            accent = AccentTeal,
            route = SubRoute.FloatingHud,
            testTag = "tools_floating_hud_row"
        ),
        ToolHubItem(
            title = "Pengaturan GPU per APK",
            subtitle = "Anisotropik, filter tekstur, downscale & Game Driver",
            icon = Icons.Filled.Tune,
            accent = AccentAmber,
            route = SubRoute.GpuFilterLab,
            testTag = "settings_gpu_filter_row"
        )
    )

    val optimGroup = listOf(
        ToolHubItem(
            title = "Daftar CVar Complete",
            subtitle = "65+ CVar UE3 / UE4 / UE5 untuk berbagai game Unreal",
            icon = Icons.Filled.Code,
            accent = AccentIris,
            route = SubRoute.CVarLibrary,
            testTag = "tools_cvar_row"
        ),
        ToolHubItem(
            title = "QuickShell Terminal",
            subtitle = "Terminal ADB Shizuku / Shell lokal + chip perintah cepat",
            icon = Icons.Filled.Terminal,
            accent = AccentEmerald,
            route = SubRoute.QuickShell,
            testTag = "tools_quickshell_row"
        ),
        ToolHubItem(
            title = "Ariel Smart Cooling",
            subtitle = "Ambang suhu, kurva pendinginan & pengurangan beban",
            icon = Icons.Filled.AcUnit,
            accent = AccentTeal,
            route = SubRoute.SmartCooling,
            testTag = "settings_cooling_row"
        ),
        ToolHubItem(
            title = "Riwayat & A/B Benchmark",
            subtitle = "$sessionCount sesi tersimpan • bandingkan FPS, suhu & durasi",
            icon = Icons.Filled.BarChart,
            accent = AccentAmber,
            route = SubRoute.HistoryAnalytics,
            testTag = "settings_history_row"
        )
    )

    val systemGroup = listOf(
        ToolHubItem(
            title = "Shizuku Manager & Panduan",
            subtitle = shizukuStatus.lastMessage,
            icon = Icons.Filled.Shield,
            accent = if (shizukuStatus.isReady) AccentEmerald else AccentAmber,
            route = SubRoute.ShizukuManager,
            testTag = "settings_shizuku_row"
        ),
        ToolHubItem(
            title = "System Restore",
            subtitle = "$snapshotCount perubahan terlacak siap dikembalikan",
            icon = Icons.Filled.Restore,
            accent = AccentCoral,
            route = SubRoute.SystemRestore,
            testTag = "settings_restore_row"
        ),
        ToolHubItem(
            title = "Tentang Aplikasi",
            subtitle = "Versi, transparansi non-root & panduan singkat",
            icon = Icons.Filled.Info,
            accent = NeonCyan,
            route = SubRoute.AboutApp,
            testTag = "tools_about_row"
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Tools",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "HUD, referensi CVar, pendinginan & konfigurasi sistem",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }

            item { ToolGroupBlock("Overlay & Performa", overlayGroup, onOpenSubRoute) }
            item { ToolGroupBlock("Optimasi & Referensi", optimGroup, onOpenSubRoute) }
            item { ToolGroupBlock("Sistem & Info", systemGroup, onOpenSubRoute) }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionOverline("Status Izin")
                    GroupedListCard {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            InfoKeyValueRow(
                                "Shizuku Bridge",
                                if (shizukuStatus.isReady) "Terhubung" else "Belum Aktif",
                                if (shizukuStatus.isReady) ThermalGood else ThermalWarm
                            )
                            HairlineDivider()
                            InfoKeyValueRow(
                                "Overlay HUD",
                                if (hasOverlayPermission) "Diizinkan" else "Belum Diizinkan",
                                if (hasOverlayPermission) ThermalGood else ThermalWarm
                            )
                            HairlineDivider()
                            InfoKeyValueRow(
                                "Usage Access",
                                if (hasUsageStatsPermission) "Diizinkan" else "Opsional",
                                if (hasUsageStatsPermission) ThermalGood else TextSecondary
                            )
                        }
                    }
                }
            }

            item {
                CyberCard(cornerRadius = 18.dp, contentPadding = 14.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Jaminan Kejujuran Metrik",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Ariel Gaming Mode tidak butuh root, tidak mematikan thermal throttling bawaan Android, melindungi aplikasi penting saat Kill All, dan menampilkan data FPS/CPU/RAM apa adanya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ToolGroupBlock(
    title: String,
    items: List<ToolHubItem>,
    onOpenSubRoute: (SubRoute) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionOverline(title = title)
        GroupedListCard {
            items.forEachIndexed { index, item ->
                ToolGroupRow(item = item, onClick = { onOpenSubRoute(item.route) })
                if (index < items.lastIndex) {
                    HairlineDivider(startPadding = 56.dp)
                }
            }
        }
    }
}

@Composable
private fun ToolGroupRow(
    item: ToolHubItem,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 13.dp)
            .testTag(item.testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(item.accent.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(item.icon, contentDescription = item.title, tint = item.accent, modifier = Modifier.size(17.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
    }
}
