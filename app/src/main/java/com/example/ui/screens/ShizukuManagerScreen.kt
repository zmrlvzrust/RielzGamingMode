package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.shizuku.ShizukuBridge
import com.example.core.shizuku.ShizukuStatus
import com.example.ui.components.CyberCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalCritical
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm

@Composable
fun ShizukuManagerScreen(
    status: ShizukuStatus,
    onConnect: () -> Unit,
    onRequestPermission: () -> Unit,
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SubScreenTopBar(
            title = "Shizuku Manager",
            subtitle = "Non-root privileged system bridge (API 13.1.5)",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val pillColor = when {
                    status.isReady -> ThermalGood
                    status.isBinding -> NeonCyan
                    status.bindError != null -> ThermalCritical
                    status.isRunning -> ThermalWarm
                    else -> ThermalCritical
                }
                val pillLabel = when {
                    status.isReady -> "CONNECTED"
                    status.isBinding -> "CONNECTING..."
                    status.bindError != null -> "BIND FAILED"
                    status.isRunning && status.hasPermission -> "PERMISSION OK"
                    status.isRunning -> "RUNNING • LOCKED"
                    else -> "NOT RUNNING"
                }

                CyberCard(borderColor = pillColor.copy(alpha = 0.55f), cornerRadius = 22.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(pillColor.copy(alpha = 0.24f), pillColor.copy(alpha = 0.08f))
                                        )
                                    )
                                    .border(0.8.dp, pillColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = pillColor, modifier = Modifier.size(20.dp))
                            }
                            Text("Connection Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        }
                        StatusPill(pillLabel, pillColor)
                    }
                    Spacer(Modifier.height(10.dp))
                    HairlineDivider()
                    Spacer(Modifier.height(6.dp))
                    InfoKeyValueRow("Installed", if (status.isInstalled) "Yes" else "No", if (status.isInstalled) ThermalGood else ThermalCritical)
                    InfoKeyValueRow("Service Running", if (status.isRunning) "Running" else "Not Running", if (status.isRunning) ThermalGood else ThermalCritical)
                    InfoKeyValueRow("App Permission", if (status.hasPermission) "Granted" else "Denied / Pending", if (status.hasPermission) ThermalGood else ThermalWarm)
                    InfoKeyValueRow(
                        "UserService Binder",
                        when {
                            status.isUserServiceBound -> "Bound"
                            status.isBinding -> "Connecting..."
                            status.bindError != null -> "Failed"
                            else -> "Not Bound"
                        },
                        when {
                            status.isUserServiceBound -> ThermalGood
                            status.isBinding -> NeonCyan
                            status.bindError != null -> ThermalCritical
                            else -> TextSecondary
                        }
                    )
                    InfoKeyValueRow("Shizuku Version", status.version ?: "Unavailable")
                    InfoKeyValueRow("Shell UID", status.uid?.toString() ?: "N/A")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = status.lastMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (status.bindError != null) ThermalCritical else NeonCyan
                    )
                }
            }

            item {
                val actionShape = RoundedCornerShape(14.dp)
                val glassBorder = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f))
                CyberCard(cornerRadius = 22.dp) {
                    SectionHeader(title = "Connection Actions")
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onConnect,
                            enabled = status.isRunning && !status.isBinding && !status.isUserServiceBound,
                            shape = actionShape,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("shizuku_connect_button")
                        ) {
                            if (status.isBinding) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = ObsidianBlack
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("BINDING...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Filled.Link, contentDescription = null)
                                Text(if (status.isUserServiceBound) " BOUND" else " CONNECT", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = onRequestPermission,
                            enabled = status.isRunning && !status.isBinding,
                            shape = actionShape,
                            border = glassBorder,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("shizuku_request_perm_button")
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(17.dp))
                            Text(" PERMISSION")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onReconnect,
                            enabled = status.isRunning,
                            shape = actionShape,
                            border = glassBorder,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("shizuku_reconnect_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                            Text(" RECONNECT")
                        }
                        OutlinedButton(
                            onClick = onDisconnect,
                            enabled = status.isUserServiceBound || status.isBinding,
                            shape = actionShape,
                            border = glassBorder,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("shizuku_disconnect_button")
                        ) {
                            Icon(Icons.Filled.LinkOff, contentDescription = null, modifier = Modifier.size(17.dp))
                            Text(" DISCONNECT")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onRefresh,
                        shape = actionShape,
                        border = glassBorder,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("shizuku_refresh_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                        Text("  RE-CHECK STATUS NOW")
                    }
                    if (status.isInstalled) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val launch = context.packageManager.getLaunchIntentForPackage(ShizukuBridge.SHIZUKU_PACKAGE)
                                if (launch != null) {
                                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(launch)
                                }
                            },
                            shape = actionShape,
                            border = BorderStroke(0.8.dp, NeonCyan.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("OPEN SHIZUKU APP", color = NeonCyan, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            item {
                CyberCard(cornerRadius = 22.dp) {
                    SectionHeader(
                        title = "Wireless Debugging Setup Guide",
                        subtitle = "Android 11+ non-root activation"
                    )
                    Spacer(Modifier.height(8.dp))
                    val steps = listOf(
                        "Install Shizuku from Google Play or GitHub Releases.",
                        "Open Settings → About Phone → tap Build Number 7× to enable Developer Options.",
                        "Enable Wireless Debugging inside Developer Options (while connected to Wi-Fi).",
                        "Open Shizuku → Pairing → Pair device with pairing code.",
                        "Return to Shizuku and tap Start. Ariel Gaming Mode re-checks automatically every 15 seconds.",
                        "Tap PERMISSION then CONNECT above to bind ArielUserService."
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        steps.forEachIndexed { idx, step ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(NeonCyan.copy(alpha = 0.14f))
                                        .border(0.6.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(7.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = step,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
