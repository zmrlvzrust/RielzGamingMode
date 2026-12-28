package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.CyberCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.rememberPressScale
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentIris
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalGood

private const val URL_INSTAGRAM = "https://www.instagram.com/zmrlvz_/"
private const val URL_TIKTOK = "https://www.tiktok.com/@ariel.gh"
private const val URL_SOCIABUZZ = "https://sociabuzz.com/rielz/tribe"

@Composable
fun AboutAppScreen(
    onOpenShizukuGuide: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    val shimmer = rememberInfiniteTransition(label = "aboutHeroGlow")
    val glowAlpha by shimmer.animateFloat(
        initialValue = 0.38f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Reverse),
        label = "glowAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        SubScreenTopBar(
            title = "Tentang Aplikasi",
            subtitle = "Ariel Gaming Mode • Creator & Info",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Artwork Card — Ashley (Silver Palace)
            item {
                val heroShape = RoundedCornerShape(28.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(456.dp)
                        .clip(heroShape)
                        .border(
                            width = 1.2.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    NeonCyan.copy(alpha = glowAlpha),
                                    AccentIris.copy(alpha = glowAlpha * 0.85f),
                                    AccentTeal.copy(alpha = glowAlpha * 0.65f)
                                )
                            ),
                            shape = heroShape
                        )
                ) {
                    // Full-bleed Ashley (Silver Palace) artwork
                    Image(
                        painter = painterResource(id = R.drawable.about_banner_ashley),
                        contentDescription = "Banner Ashley Silver Palace",
                        contentScale = ContentScale.Crop,
                        alignment = BiasAlignment(0f, -0.08f),
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top subtle vignette for floating pills
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        ObsidianBlack.copy(alpha = 0.56f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // Deep sapphire-obsidian bottom gradient scrim for razor-sharp text & glass controls
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(310.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Transparent,
                                        0.32f to ObsidianBlack.copy(alpha = 0.52f),
                                        0.64f to ObsidianBlack.copy(alpha = 0.86f),
                                        1.0f to ObsidianBlack.copy(alpha = 0.96f)
                                    )
                                )
                            )
                    )

                    // Floating Top Status Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ObsidianBlack.copy(alpha = 0.56f))
                                .border(0.8.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} • BUILD ${BuildConfig.VERSION_CODE}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                letterSpacing = 0.6.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ObsidianBlack.copy(alpha = 0.56f))
                                .border(0.8.dp, ThermalGood.copy(alpha = 0.55f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(ThermalGood))
                                Text(
                                    text = "NON-ROOT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ThermalGood
                                )
                            }
                        }
                    }

                    // Bottom Glass Identity & Social Deck
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                NeonCyan.copy(alpha = 0.34f),
                                                AccentIris.copy(alpha = 0.28f),
                                                ObsidianBlack.copy(alpha = 0.72f)
                                            )
                                        )
                                    )
                                    .border(1.2.dp, NeonCyan.copy(alpha = 0.72f), RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "A",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ariel Gaming Mode",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Optimasi grafis Unreal Engine, 3-file INI manager, QuickShell Shizuku & telemetri real-time.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        // 2-Column Social Glass Buttons: Instagram & TikTok
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SocialGlassTile(
                                title = "Instagram",
                                handle = "@zmrlvz_",
                                icon = Icons.Filled.AlternateEmail,
                                accent = AccentCoral,
                                testTag = "about_instagram_button",
                                modifier = Modifier.weight(1f),
                                onClick = { openExternalUrl(context, URL_INSTAGRAM) }
                            )
                            SocialGlassTile(
                                title = "TikTok",
                                handle = "@ariel.gh",
                                icon = Icons.Filled.PlayArrow,
                                accent = AccentTeal,
                                testTag = "about_tiktok_button",
                                modifier = Modifier.weight(1f),
                                onClick = { openExternalUrl(context, URL_TIKTOK) }
                            )
                        }

                        // Full-Width Support Banner: SociaBuzz
                        SupportGlassBanner(
                            title = "Dukung Kreator di SociaBuzz",
                            subtitle = "sociabuzz.com/rielz/tribe",
                            accent = AccentAmber,
                            testTag = "about_sociabuzz_button",
                            onClick = { openExternalUrl(context, URL_SOCIABUZZ) }
                        )
                    }
                }
            }

            // 2x2 Architecture & Info Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SpecInfoTile(
                            label = "System Bridge",
                            value = "Shizuku 13.1.5",
                            icon = Icons.Filled.Shield,
                            accent = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        SpecInfoTile(
                            label = "Config Engine",
                            value = "3 File .INI",
                            icon = Icons.Filled.Tune,
                            accent = AccentEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SpecInfoTile(
                            label = "Arsitektur",
                            value = "Compose + M3",
                            icon = Icons.Filled.Memory,
                            accent = AccentIris,
                            modifier = Modifier.weight(1f)
                        )
                        SpecInfoTile(
                            label = "Penyimpanan",
                            value = "Room + DataStore",
                            icon = Icons.Filled.Storage,
                            accent = AccentAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Honesty & Security Card
            item {
                CyberCard(cornerRadius = 24.dp, borderColor = ThermalGood.copy(alpha = 0.38f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = ThermalGood)
                            Text(
                                "Komitmen Kejujuran & Keamanan",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                        StatusPill("AMAN", ThermalGood)
                    }
                    Spacer(Modifier.height(10.dp))
                    val commitments = listOf(
                        "Tidak meminta ROOT atau akses sistem tersembunyi.",
                        "Tidak memalsukan angka FPS, CPU, GPU, suhu, atau Watt.",
                        "Tidak mematikan thermal throttling bawaan Android.",
                        "Otomatis backup .bak sebelum menimpa Engine.ini, GameUserSettings.ini & DeviceProfiles.ini.",
                        "Melindungi SystemUI, launcher, keyboard, Shizuku, dan game target saat pembersihan RAM."
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        commitments.forEach { line ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = ThermalGood,
                                    modifier = Modifier.padding(top = 2.dp).size(15.dp)
                                )
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }

            // Quick Shizuku Guide Card
            item {
                CyberCard(cornerRadius = 24.dp, borderColor = ElectricBlue.copy(alpha = 0.35f)) {
                    SectionHeader(
                        title = "Panduan Shizuku Singkat",
                        subtitle = "Dibutuhkan untuk ganti 3 file .INI otomatis di Android 11+"
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "1. Pasang aplikasi Shizuku resmi (disarankan v13.5.4 bila v13.6.0 timeout di Android 16).\n" +
                            "2. Aktifkan Opsi Pengembang → Wireless Debugging.\n" +
                            "3. Pair kode di aplikasi Shizuku lalu tekan Start.\n" +
                            "4. Buka Shizuku Manager di bawah → Permission → Connect.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onOpenShizukuGuide,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("about_open_shizuku_button")
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Buka Shizuku Manager", color = NeonCyan, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Quiet Footer Metadata
            item {
                Text(
                    text = "Package ID: ${BuildConfig.APPLICATION_ID}\nMade with care for smooth mobile gaming.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun SocialGlassTile(
    title: String,
    handle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Row(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianBlack.copy(alpha = 0.62f))
            .border(0.9.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = accent.copy(alpha = 0.25f)),
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.22f))
                .border(0.8.dp, accent.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(17.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = handle,
                style = MaterialTheme.typography.labelSmall,
                color = accent.copy(alpha = 0.95f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SupportGlassBanner(
    title: String,
    subtitle: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accent.copy(alpha = 0.24f),
                        ObsidianBlack.copy(alpha = 0.78f),
                        AccentCoral.copy(alpha = 0.14f)
                    )
                )
            )
            .border(1.dp, accent.copy(alpha = 0.58f), RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = accent.copy(alpha = 0.28f)),
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.26f))
                .border(0.9.dp, accent.copy(alpha = 0.75f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Favorite, contentDescription = "SociaBuzz", tint = accent, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SpecInfoTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(CarbonSurface.copy(alpha = 0.92f))
            .border(0.8.dp, GlassStroke, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(0.7.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
