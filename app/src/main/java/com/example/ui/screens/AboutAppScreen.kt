package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.components.CyberCard
import com.example.ui.components.InfoKeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalGood

@Composable
fun AboutAppScreen(
    onOpenShizukuGuide: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        SubScreenTopBar(
            title = "Tentang Aplikasi",
            subtitle = "Ariel Gaming Mode • Non-Root Utility",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CyberCard(cornerRadius = 24.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.25f), ElectricBlue.copy(alpha = 0.14f))))
                                .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("A", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = NeonCyan)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ariel Gaming Mode", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("Versi ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        StatusPill("NON-ROOT", ThermalGood)
                    }
                    Spacer(Modifier.height(10.dp))
                    InfoKeyValueRow("Package ID", BuildConfig.APPLICATION_ID)
                    InfoKeyValueRow("Arsitektur", "Kotlin + Jetpack Compose + M3")
                    InfoKeyValueRow("Privileged Bridge", "Shizuku API 13.1.5 (AIDL UserService)")
                    InfoKeyValueRow("Penyimpanan Lokal", "Room v3 + DataStore Preferences")
                }
            }

            item {
                CyberCard(cornerRadius = 22.dp, borderColor = ThermalGood.copy(alpha = 0.35f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = ThermalGood)
                        Text("Komitmen Kejujuran & Keamanan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "• Tidak pernah meminta ROOT atau membuka akses tersembunyi.\n" +
                            "• Tidak pernah memalsukan angka FPS, CPU, GPU, suhu, atau Watt.\n" +
                            "• Tidak pernah mematikan thermal throttling bawaan Android.\n" +
                            "• Selalu melindungi SystemUI, launcher, keyboard, Shizuku, Wi-Fi/telepon, Ariel Gaming Mode, dan game target saat pembersihan RAM.\n" +
                            "• Fitur yang dibatasi Android (mis. kernel drop_caches atau injeksi frame ke game pihak ketiga) diberi label jujur.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            item {
                CyberCard(cornerRadius = 22.dp) {
                    SectionHeader(title = "Panduan Shizuku Singkat", subtitle = "Aktivasi Wireless Debugging Android 11+")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "1. Pasang aplikasi Shizuku resmi.\n" +
                            "2. Aktifkan Opsi Pengembang → Wireless Debugging.\n" +
                            "3. Pair kode di aplikasi Shizuku lalu tekan Start.\n" +
                            "4. Buka Shizuku Manager di Ariel Gaming Mode → Permission → Connect.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenShizukuGuide,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = NeonCyan)
                        Text("  Buka Shizuku Manager", color = NeonCyan)
                    }
                }
            }
        }
    }
}
