package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Ariel Ocean Blue (Biru Laut) — Deep-sea abyss stepped surfaces + luminous cerulean/aqua accents.
// Color encodes purpose (Ocean Cyan=Live/Nav, Seafoam=Safe/Config, Periwinkle=Shader/Apps, Sand Gold=Crown/Power/Log, Lagoon=System/Cool, Coral=Alert).
val ObsidianBlack = Color(0xFF040B14)       // Surface 0: Deep ocean abyss canvas
val CarbonSurface = Color(0xFF091729)       // Surface 1: Quiet deep-sea panel
val ElevatedCarbon = Color(0xFF0E233A)      // Surface 2: Raised ocean glass container
val SurfaceSelected = Color(0xFF143354)     // Surface 3: Active / selected cerulean fill
val GlassCardBase = Color(0xE0091729)       // Frosted ocean glass sheet base
val HairlineBorder = Color(0x1A38BDF8)      // Soft ice-blue whisper hairline
val GlassStroke = Color(0x2238BDF8)         // Quiet ocean-blue glass stroke
val GlassStrokeBright = Color(0x8A1EC8FF)   // Luminous Ocean Crest stroke (active ONLY)

// Harmonious Biru Laut multi-accent palette
val NeonCyan = Color(0xFF1EC8FF)            // Ocean Crest Cyan (Primary / Live)
val NeonCyanDim = Color(0xFF0284C7)         // Deep Sea Cerulean
val ElectricBlue = Color(0xFF38BDF8)        // Ice Sky Blue
val TacticalPurple = Color(0xFF818CF8)      // Periwinkle Indigo (FrameGen / CVar / Shader)
val SapphireGlow = Color(0xFF08203A)        // Inner ocean ambient wash

val AccentEmerald = Color(0xFF2DD4BF)       // Seafoam Aqua (Config / Healthy / Safe Clean)
val AccentIris = Color(0xFF818CF8)          // Periwinkle Indigo (Apps / Shader / Analytics)
val AccentAmber = Color(0xFFF5C451)         // Warm Sand Gold (Crown / Extreme / Power / Log)
val AccentTeal = Color(0xFF22D3EE)          // Lagoon Cyan (Tools / Cooling / Diagnostics)
val AccentCoral = Color(0xFFFB7185)         // Coral Reef (Stop / Record / Overheat / Kill)

// Semantic status colors
val ThermalCool = Color(0xFF38BDF8)         // Ice Sky
val ThermalGood = Color(0xFF2DD4BF)         // Seafoam Aqua (Ready / Cool / Active)
val ThermalWarm = Color(0xFFF5C451)         // Warm Sand Gold (Warm / Warning)
val ThermalHot = Color(0xFFFB923C)          // Sunset Amber
val ThermalCritical = Color(0xFFFB7185)     // Coral Reef (Hot / Alert / Recording)

// Crisp, high-contrast ocean-tinted neutral text ramp
val TextPrimary = Color(0xFFEFF8FF)
val TextSecondary = Color(0xFF9EC3DC)
val TextMuted = Color(0xFF5F84A3)
