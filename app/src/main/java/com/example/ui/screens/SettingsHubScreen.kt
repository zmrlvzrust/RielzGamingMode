package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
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
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanDim
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm

private data class ToolTileItem(
    val title: String,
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
    isCheckingUpdate: Boolean = false,
    onCheckUpdate: () -> Unit = {},
    onOpenSubRoute: (SubRoute) -> Unit
) {
    val context = LocalContext.current
    val gridTools = listOf(
        ToolTileItem("Shizuku", Icons.Filled.Shield, if (shizukuStatus.isReady) AccentEmerald else AccentAmber, SubRoute.ShizukuManager, "settings_shizuku_row"),
        ToolTileItem("HUD Studio", Icons.Filled.Layers, AccentTeal, SubRoute.FloatingHud, "tools_floating_hud_row"),
        ToolTileItem("Cooling", Icons.Filled.AcUnit, NeonCyan, SubRoute.SmartCooling, "settings_cooling_row"),
        ToolTileItem("FrameGen", Icons.Filled.Layers, AccentIris, SubRoute.FrameGen, "tools_framegen_row"),
        ToolTileItem("Game List", Icons.Filled.SportsEsports, NeonCyan, SubRoute.GamesLibrary, "tools_games_library_row"),
        ToolTileItem("GPU Filter", Icons.Filled.Tune, AccentAmber, SubRoute.GpuFilterLab, "settings_gpu_filter_row"),
        ToolTileItem("CVar List", Icons.Filled.Code, AccentIris, SubRoute.CVarLibrary, "tools_cvar_row"),
        ToolTileItem("QuickShell", Icons.Filled.Terminal, AccentEmerald, SubRoute.QuickShell, "tools_quickshell_row"),
        ToolTileItem("Riwayat ($sessionCount)", Icons.Filled.BarChart, AccentAmber, SubRoute.HistoryAnalytics, "settings_history_row")
    )
    val rows = gridTools.chunked(3)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.about_banner_ashley)
    } else null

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Tools Lengkap",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Berbagai alat optimasi, HUD & pengaturan sistem",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }

            // Ashley Avatar Profile Header Card (Ref #6 style)
            item {
                CyberCard(
                    borderColor = NeonCyan.copy(alpha = 0.42f),
                    cornerRadius = 22.dp,
                    contentPadding = 14.dp,
                    onClick = { onOpenSubRoute(SubRoute.AboutApp) },
                    modifier = Modifier.testTag("tools_about_row")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .border(
                                    1.6.dp,
                                    Brush.linearGradient(listOf(NeonCyan, AccentEmerald)),
                                    CircleShape
                                )
                        ) {
                            AsyncImage(
                                model = R.drawable.about_banner_ashley,
                                contentDescription = "Ariel Gaming Avatar",
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Ariel Gaming Mode",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Non-Root • Shizuku Companion",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                            Text(
                                text = "Tentang aplikasi, kontak kreator & panduan",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = NeonCyan)
                    }
                }
            }

            // 3-Column Square Icon-Tile Grid (Ref #5 style)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { item ->
                                OceanToolSquareTile(
                                    item = item,
                                    onClick = { onOpenSubRoute(item.route) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Glowing Quick Actions Banner (Ref #5 bottom card)
            item {
                val haptic = LocalHapticFeedback.current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0E3A63), Color(0xFF08223C))
                            )
                        )
                        .border(
                            1.1.dp,
                            Brush.horizontalGradient(
                                listOf(NeonCyan.copy(alpha = 0.85f), NeonCyanDim.copy(alpha = 0.30f))
                            ),
                            RoundedCornerShape(18.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenSubRoute(SubRoute.SystemRestore)
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("settings_restore_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentCoral.copy(alpha = 0.18f))
                            .border(0.8.dp, AccentCoral.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = "System Restore", tint = AccentCoral, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "System Restore",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "$snapshotCount perubahan terlacak siap dikembalikan",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = NeonCyan)
                }
            }

            // Status Izin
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
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.CenterStart
                            ) {
                                InfoKeyValueRow(
                                    "Usage Access (Ketuk Buka)",
                                    if (hasUsageStatsPermission) "Diizinkan" else "Buka Izin →",
                                    if (hasUsageStatsPermission) ThermalGood else NeonCyan
                                )
                            }
                        }
                    }
                }
            }

            // Versi & Cek Update (GitHub Releases)
            item {
                val haptic = LocalHapticFeedback.current
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionOverline("Versi & Update")
                    GroupedListCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable(enabled = !isCheckingUpdate) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCheckUpdate()
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("settings_check_update_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(NeonCyan.copy(alpha = 0.14f))
                                    .border(0.75.dp, NeonCyan.copy(alpha = 0.36f), RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCheckingUpdate) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = NeonCyan
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.SystemUpdate,
                                        contentDescription = "Cek Update",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isCheckingUpdate) "Memeriksa update..." else "Cek Update",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Versi terpasang v${BuildConfig.VERSION_NAME} • GitHub Releases",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = NeonCyan
                            )
                        }
                    }
                }
            }

            // Transparency Card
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
private fun OceanToolSquareTile(
    item: ToolTileItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .height(102.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E253F), Color(0xFF071525))
                )
            )
            .border(
                0.85.dp,
                Brush.verticalGradient(
                    listOf(item.accent.copy(alpha = 0.34f), ElectricBlue.copy(alpha = 0.08f))
                ),
                shape
            )
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .testTag(item.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(item.accent.copy(alpha = 0.16f))
                .border(0.7.dp, item.accent.copy(alpha = 0.32f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(item.icon, contentDescription = item.title, tint = item.accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
