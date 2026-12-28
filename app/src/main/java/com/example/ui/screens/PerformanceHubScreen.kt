package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.telemetry.GpuHardwareInfo
import com.example.core.telemetry.TelemetryHistory
import com.example.core.telemetry.TelemetrySnapshot
import com.example.data.db.ProtectedAppEntity
import com.example.data.db.TweakStateEntity
import com.example.ui.navigation.SubRoute
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextSecondary

@Composable
fun PerformanceHubScreen(
    telemetry: TelemetrySnapshot,
    history: TelemetryHistory,
    gpuInfo: GpuHardwareInfo,
    shizukuReady: Boolean,
    candidates: List<String>,
    protectedApps: List<ProtectedAppEntity>,
    tweakStates: List<TweakStateEntity>,
    hasUsageAccess: Boolean,
    autoRamMonitor: Boolean,
    onOptimizeRam: (List<String>) -> Unit,
    onToggleAutoRam: (Boolean) -> Unit,
    onProtectApp: (String, String) -> Unit,
    onUnprotectApp: (String) -> Unit,
    onOpenUsageAccess: () -> Unit,
    onApplyResolution: (Int, Int, Int?) -> Unit,
    onRestoreDisplayDefaults: () -> Unit,
    onApplyRefreshRate: (Float) -> Unit,
    onToggleTweak: (String, Boolean) -> Unit,
    onPingNetwork: () -> Unit,
    onRestoreAll: () -> Unit,
    onOpenSubRoute: (SubRoute) -> Unit
) {
    val tabs = listOf("RAM", "CPU", "GPU", "Resolution", "Thermal", "Tweaks")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        val tabAccents = listOf(
            com.example.ui.theme.AccentEmerald,
            NeonCyan,
            com.example.ui.theme.AccentIris,
            com.example.ui.theme.AccentAmber,
            com.example.ui.theme.AccentCoral,
            com.example.ui.theme.AccentTeal
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = index == selectedTab
                val accent = tabAccents.getOrElse(index) { NeonCyan }
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedTab = index },
                    label = { Text(title) },
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(13.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.18f),
                        selectedLabelColor = accent,
                        containerColor = CarbonSurface.copy(alpha = 0.88f),
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = GlassStroke,
                        selectedBorderColor = accent.copy(alpha = 0.62f)
                    ),
                    modifier = Modifier.testTag("perf_tab_${title.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                when (selectedTab) {
                    0 -> PerformanceRamTab(
                        telemetry = telemetry,
                        history = history,
                        candidates = candidates,
                        protectedApps = protectedApps,
                        hasUsageAccess = hasUsageAccess,
                        autoRamMonitor = autoRamMonitor,
                        shizukuReady = shizukuReady,
                        onOptimizeRam = onOptimizeRam,
                        onToggleAutoRam = onToggleAutoRam,
                        onProtectApp = onProtectApp,
                        onUnprotectApp = onUnprotectApp,
                        onOpenUsageAccess = onOpenUsageAccess
                    )
                    1 -> PerformanceCpuGpuTab(
                        telemetry = telemetry,
                        history = history,
                        gpuInfo = gpuInfo,
                        isGpuSection = false
                    )
                    2 -> PerformanceCpuGpuTab(
                        telemetry = telemetry,
                        history = history,
                        gpuInfo = gpuInfo,
                        isGpuSection = true
                    )
                    3 -> PerformanceResolutionTab(
                        gpuInfo = gpuInfo,
                        shizukuReady = shizukuReady,
                        onApplyResolution = onApplyResolution,
                        onRestoreDefaults = onRestoreDisplayDefaults,
                        onApplyRefreshRate = onApplyRefreshRate,
                        onOpenShizuku = { onOpenSubRoute(SubRoute.ShizukuManager) }
                    )
                    4 -> PerformanceThermalPowerTab(
                        telemetry = telemetry,
                        history = history,
                        onOpenSmartCooling = { onOpenSubRoute(SubRoute.SmartCooling) }
                    )
                    else -> PerformanceTweaksTab(
                        telemetry = telemetry,
                        tweakStates = tweakStates,
                        shizukuReady = shizukuReady,
                        onToggleTweak = onToggleTweak,
                        onPingNetwork = onPingNetwork,
                        onRestoreAll = onRestoreAll,
                        onOpenShizuku = { onOpenSubRoute(SubRoute.ShizukuManager) }
                    )
                }
            }
        }
    }
}
