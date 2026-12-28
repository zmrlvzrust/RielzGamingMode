package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector

enum class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Speed, Icons.Outlined.Speed),
    CONFIG("config", "Config", Icons.Filled.Tune, Icons.Outlined.Tune),
    ENGINE("engine", "Engine", Icons.Filled.Build, Icons.Outlined.Build),
    APPS("apps", "Apps", Icons.Filled.Apps, Icons.Outlined.Apps),
    TOOLS("tools", "Tools", Icons.Filled.Layers, Icons.Outlined.Layers)
}

sealed interface SubRoute {
    data object QuickShell : SubRoute
    data object FrameGen : SubRoute
    data object GamesLibrary : SubRoute
    data object ShizukuManager : SubRoute
    data object SmartCooling : SubRoute
    data object FloatingHud : SubRoute
    data object GpuFilterLab : SubRoute
    data object CVarLibrary : SubRoute
    data object HistoryAnalytics : SubRoute
    data object SystemRestore : SubRoute
    data object AboutApp : SubRoute
}
