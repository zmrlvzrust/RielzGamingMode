package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.shizuku.ShizukuBridge
import com.example.core.shizuku.ShizukuStatus
import com.example.ui.components.CyberCard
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
                    status.isRunning -> ThermalWarm
                    else -> ThermalCritical
                }
                val pillLabel = when {
                    status.isReady -> "CONNECTED"
                    status.isRunning -> "RUNNING • LOCKED"
                    else -> "NOT RUNNING"
                }

                CyberCard(borderColor = pillColor.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = pillColor)
                            Text("Connection Status", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        StatusPill(pillLabel, pillColor)
                    }
                    Spacer(Modifier.height(10.dp))
                    InfoKeyValueRow("Installed", if (status.isInstalled) "Yes" else "No", if (status.isInstalled) ThermalGood else ThermalCritical)
                    InfoKeyValueRow("Service Running", if (status.isRunning) "Running" else "Not Running", if (status.isRunning) ThermalGood else ThermalCritical)
                    InfoKeyValueRow("App Permission", if (status.hasPermission) "Granted" else "Denied / Pending", if (status.hasPermission) ThermalGood else ThermalWarm)
                    InfoKeyValueRow("UserService Binder", if (status.isUserServiceBound) "Bound" else "Not Bound", if (status.isUserServiceBound) ThermalGood else TextSecondary)
                    InfoKeyValueRow("Shizuku Version", status.version ?: "Unavailable")
                    InfoKeyValueRow("Shell UID", status.uid?.toString() ?: "N/A")
                    Spacer(Modifier.height(8.dp))
                    Text(status.lastMessage, style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                }
            }

            item {
                CyberCard {
                    SectionHeader(title = "Connection Actions")
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onConnect,
                            enabled = status.isRunning,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("shizuku_connect_button")
                        ) {
                            Icon(Icons.Filled.Link, contentDescription = null)
                            Text(" CONNECT")
                        }
                        OutlinedButton(
                            onClick = onRequestPermission,
                            enabled = status.isRunning,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("shizuku_request_perm_button")
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null)
                            Text(" PERMISSION")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onReconnect,
                            enabled = status.isRunning,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("shizuku_reconnect_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Text(" RECONNECT")
                        }
                        OutlinedButton(
                            onClick = onDisconnect,
                            enabled = status.isUserServiceBound,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("shizuku_disconnect_button")
                        ) {
                            Icon(Icons.Filled.LinkOff, contentDescription = null)
                            Text(" DISCONNECT")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onRefresh,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("shizuku_refresh_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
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
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("OPEN SHIZUKU APP")
                        }
                    }
                }
            }

            item {
                CyberCard {
                    SectionHeader(
                        title = "Wireless Debugging Setup Guide",
                        subtitle = "Android 11+ non-root activation"
                    )
                    val steps = listOf(
                        "1. Install Shizuku from Google Play or GitHub Releases.",
                        "2. Open Settings → About Phone → tap Build Number 7× to enable Developer Options.",
                        "3. Enable Wireless Debugging inside Developer Options (while connected to Wi-Fi).",
                        "4. Open Shizuku → Pairing → Pair device with pairing code.",
                        "5. Return to Shizuku and tap Start. Ariel Gaming Mode re-checks automatically every 15 seconds.",
                        "6. Tap PERMISSION then CONNECT above to bind ArielUserService."
                    )
                    steps.forEach { step ->
                        Spacer(Modifier.height(4.dp))
                        Text(step, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}
