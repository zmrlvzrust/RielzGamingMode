package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoubleArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CyberCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalWarm
import com.example.viewmodel.QuickShellEntry

@Composable
fun QuickShellScreen(
    shizukuReady: Boolean,
    history: List<QuickShellEntry>,
    busy: Boolean,
    onExecute: (String) -> Unit,
    onClear: () -> Unit,
    onCopiedMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val clipboard = LocalClipboardManager.current
    var commandInput by remember { mutableStateOf("") }

    val quickChips = listOf(
        "SurfaceFlinger" to "dumpsys SurfaceFlinger --latency | head -n 40",
        "Cek CPU" to "cat /proc/cpuinfo | grep -E 'Hardware|model name|processor' | head -n 20",
        "GPU & Thermal" to "for f in /sys/class/thermal/thermal_zone*/temp; do echo \"\$(basename \$(dirname \$f)): \$(cat \$f 2>/dev/null)\"; done | head -n 15",
        "Baterai" to "dumpsys battery | head -n 20",
        "MemInfo" to "cat /proc/meminfo | head -n 12"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        // Header matching attached QuickShell screenshot in Electric Sapphire Blue
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(CarbonSurface)
                    .border(1.dp, GlassStroke, CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextPrimary)
            }
            Text(
                text = "QuickShell",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            StatusPill(
                label = if (shizukuReady) "SHIZUKU ADB" else "SHELL LOKAL",
                color = if (shizukuReady) ThermalGood else ThermalWarm
            )
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = {
                    val allText = history.joinToString("\n\n") { "$ ${it.command}\n${it.output}" }
                    if (allText.isNotBlank()) {
                        clipboard.setText(AnnotatedString(allText))
                        onCopiedMessage("Log QuickShell disalin!")
                    }
                }
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Salin log", tint = TextSecondary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onClear) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = "Bersihkan terminal", tint = TextSecondary, modifier = Modifier.size(22.dp))
            }
        }

        Spacer(Modifier.height(10.dp))

        // Rounded $ Command Input Bar
        OutlinedTextField(
            value = commandInput,
            onValueChange = { commandInput = it },
            placeholder = {
                Text("Ketik atau tempel perintah shell...", color = TextMuted)
            },
            leadingIcon = {
                Text(
                    "$",
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 18.sp
                )
            },
            trailingIcon = {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NeonCyan, strokeWidth = 2.dp)
                } else {
                    IconButton(
                        onClick = {
                            if (commandInput.isNotBlank()) {
                                onExecute(commandInput)
                                commandInput = ""
                            }
                        },
                        modifier = Modifier.testTag("quickshell_send_button")
                    ) {
                        Icon(Icons.Filled.DoubleArrow, contentDescription = "Jalankan perintah", tint = NeonCyan)
                    }
                }
            },
            singleLine = true,
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, color = TextPrimary, fontSize = 13.5.sp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(
                onSend = {
                    if (commandInput.isNotBlank()) {
                        onExecute(commandInput)
                        commandInput = ""
                    }
                }
            ),
            shape = RoundedCornerShape(22.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonCyan.copy(alpha = 0.8f),
                unfocusedBorderColor = GlassStroke,
                focusedContainerColor = CarbonSurface.copy(alpha = 0.9f),
                unfocusedContainerColor = CarbonSurface.copy(alpha = 0.78f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quickshell_command_input")
        )

        Spacer(Modifier.height(10.dp))

        // Quick Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickChips.forEach { (label, cmd) ->
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(38.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF0E2A47), CarbonSurface.copy(alpha = 0.92f))
                            )
                        )
                        .border(
                            0.85.dp,
                            Brush.verticalGradient(
                                listOf(NeonCyan.copy(alpha = 0.55f), NeonCyan.copy(alpha = 0.16f))
                            ),
                            RoundedCornerShape(50)
                        )
                        .clickable {
                            commandInput = cmd
                            onExecute(cmd)
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(NeonCyan.copy(alpha = 0.24f), ElectricBlue.copy(alpha = 0.10f))
                                )
                            )
                            .border(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(NeonCyan.copy(alpha = 0.72f), NeonCyan.copy(alpha = 0.20f))
                                ),
                                RoundedCornerShape(22.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Terminal,
                            contentDescription = "Terminal QuickShell",
                            tint = NeonCyan,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        text = "Terminal QuickShell Siap",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = if (shizukuReady) {
                            "Shizuku aktif — perintah dijalankan dengan akses UID 2000 (ADB Shell)."
                        } else {
                            "Shizuku belum aktif — perintah akan dijalankan di shell lokal terbatas. Hubungkan Shizuku untuk akses penuh ADB."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(history) { entry ->
                    CyberCard(
                        cornerRadius = 18.dp,
                        borderColor = if (entry.viaShizuku) NeonCyan.copy(alpha = 0.45f) else ThermalWarm.copy(alpha = 0.45f),
                        contentPadding = 12.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$ ${entry.command}",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${entry.timestamp} • ${if (entry.viaShizuku) "ADB" else "LOKAL"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.viaShizuku) ThermalGood else ThermalWarm
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianBlack.copy(alpha = 0.80f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(12.dp))
                                .padding(11.dp)
                        ) {
                            Text(
                                text = entry.output,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = TextPrimary,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
