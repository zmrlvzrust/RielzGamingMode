package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Ariel Harmony Cockpit — Midnight Obsidian stepped surfaces + calm multi-color functional palette.
// Color encodes purpose (Blue=Live/Nav, Emerald=Safe/Config, Iris=Shader/Apps, Amber=Power/Log, Teal=System/Cool, Coral=Alert).
val ObsidianBlack = Color(0xFF070A10)       // Surface 0: Deep obsidian canvas
val CarbonSurface = Color(0xFF0E131D)       // Surface 1: Quiet primary panel
val ElevatedCarbon = Color(0xFF151C2A)      // Surface 2: Raised interactive container
val SurfaceSelected = Color(0xFF1B2538)     // Surface 3: Active / selected fill
val GlassCardBase = Color(0xE00E131D)       // Subtle frosted sheet base
val HairlineBorder = Color(0x12FFFFFF)      // Whisper hairline divider/edge
val GlassStroke = Color(0x16FFFFFF)         // Quiet neutral hairline
val GlassStrokeBright = Color(0x7058B4FF)   // Bright Glacier Blue stroke (active ONLY)

// Harmonious multi-accent palette (restrained saturation — easy on the eyes)
val NeonCyan = Color(0xFF58B4FF)            // Glacier Blue (Live Cockpit / Primary)
val NeonCyanDim = Color(0xFF2E7FE0)         // Deep Glacier Blue
val ElectricBlue = Color(0xFF4794F6)        // Soft Cobalt Blue
val TacticalPurple = Color(0xFFA58DF8)      // Soft Iris (FrameGen / CVar / Apps / Shader)
val SapphireGlow = Color(0xFF101D32)        // Subtle inner ambient wash

val AccentEmerald = Color(0xFF3CD49B)       // Mint Emerald (Config / Healthy / Safe Clean)
val AccentIris = Color(0xFFA58DF8)          // Soft Iris (Apps / Shader / Analytics)
val AccentAmber = Color(0xFFF3B852)         // Warm Amber (Engine / Downscale / Dex2OAT / Log)
val AccentTeal = Color(0xFF3ECAC4)          // Arctic Teal (Tools / Cooling / Diagnostics)
val AccentCoral = Color(0xFFF2727B)         // Soft Coral (Stop / Record / Overheat / Kill)

// Semantic status colors
val ThermalCool = Color(0xFF58C6F8)
val ThermalGood = Color(0xFF3CD49B)         // Mint Emerald (Ready / Cool / Active)
val ThermalWarm = Color(0xFFF3B852)         // Warm Amber (Warm / Warning)
val ThermalHot = Color(0xFFF58E52)          // Soft Tangerine
val ThermalCritical = Color(0xFFF2727B)     // Soft Coral (Hot / Alert / Recording)

// Crisp, high-contrast neutral text ramp
val TextPrimary = Color(0xFFF2F5FB)
val TextSecondary = Color(0xFF9EAAC0)
val TextMuted = Color(0xFF66758E)
