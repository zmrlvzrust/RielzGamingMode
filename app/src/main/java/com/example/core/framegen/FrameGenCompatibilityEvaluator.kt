package com.example.core.framegen

import android.os.Build
import com.example.core.telemetry.GpuHardwareInfo

enum class FrameGenCompatibilityTier(val label: String) {
    FULLY_SUPPORTED("Lab Supported (Vulkan + High RAM)"),
    PARTIALLY_SUPPORTED("Partially Supported (GLES 3.1+ Compute)"),
    EXPERIMENTAL("Experimental (CPU / Basic Blend)"),
    UNSUPPORTED("Unsupported")
}

enum class FrameGenBackend(val id: String, val label: String, val description: String) {
    SHIZUKU(
        "SHIZUKU",
        "Shizuku Safe",
        "Default non-root bridge untuk kontrol pacing & telemetri aman tanpa menyentuh binary game."
    ),
    MEDIA_PROJECTION(
        "MEDIA_PROJECTION",
        "MediaProjection (RecordSafe)",
        "Mode aman untuk rekam layar & TikTok Live — tidak memakai overlay DRM/hook yang memicu layar hitam atau anti-cheat."
    )
}

enum class FrameGenMode(val id: String, val label: String, val shortLabel: String, val multiplier: Float) {
    OFF("OFF", "Off (Native)", "OFF", 1.0f),
    X1_5("1_5X", "1.5× Smooth", "1.5×", 1.5f),
    X2("2X", "2× Balanced", "2×", 2.0f),
    X2_SAFE("2X_SAFE", "2× RecordSafe", "2× Safe", 2.0f),
    X3("3X", "3× Max Lab", "3×", 3.0f),
    X4("4X", "4× Extreme Lab", "4×", 4.0f)
}

enum class FrameGenProfile(
    val id: String,
    val label: String,
    val description: String,
    val flowSensitivity: Float,
    val blendStrength: Float,
    val shaderSharpness: Float,
    val edgeProtection: Float
) {
    BALANCED(
        "BALANCED",
        "Stabil & Halus",
        "Template harian seimbang antara kehalusan gerak, ketajaman shader, dan latensi rendah.",
        flowSensitivity = 0.65f,
        blendStrength = 0.60f,
        shaderSharpness = 0.45f,
        edgeProtection = 0.70f
    ),
    RECORD_SAFE(
        "RECORD_SAFE",
        "Ultra Safe (Live/Record)",
        "Dikalibrasi aman untuk perekaman layar dan TikTok Live dengan ghosting minimal & HUD bersih.",
        flowSensitivity = 0.55f,
        blendStrength = 0.45f,
        shaderSharpness = 0.35f,
        edgeProtection = 0.85f
    ),
    LOW_LATENCY(
        "LOW_LATENCY",
        "Low Latency (Kompetitif)",
        "Single-pass vector blend cepat untuk respons sentuhan lebih sigap.",
        flowSensitivity = 0.78f,
        blendStrength = 0.38f,
        shaderSharpness = 0.50f,
        edgeProtection = 0.60f
    ),
    CINEMATIC(
        "CINEMATIC",
        "Cinematic Smooth",
        "Blending optik lebih tebal untuk adegan eksplorasi santai (mis. Genshin/WuWa).",
        flowSensitivity = 0.72f,
        blendStrength = 0.82f,
        shaderSharpness = 0.62f,
        edgeProtection = 0.75f
    ),
    CUSTOM(
        "CUSTOM",
        "Custom Flow & Shader",
        "Atur sendiri sensitivitas Flow, kekuatan blend, ketajaman shader, dan proteksi tepi.",
        flowSensitivity = 0.65f,
        blendStrength = 0.60f,
        shaderSharpness = 0.50f,
        edgeProtection = 0.70f
    )
}

data class FrameGenCompatibilityReport(
    val tier: FrameGenCompatibilityTier,
    val externalGameInjectionSupported: Boolean = false,
    val androidVersionLabel: String,
    val vulkanLabel: String,
    val glesLabel: String,
    val gpuRenderer: String,
    val ramGb: Float,
    val maxRefreshHz: Float,
    val reason: String
)

/**
 * Evaluates honest FrameGen capability on Android devices.
 * External game pipeline injection is explicitly NOT supported on non-root Android.
 */
object FrameGenCompatibilityEvaluator {

    fun evaluate(gpu: GpuHardwareInfo, totalRamMb: Long): FrameGenCompatibilityReport {
        val ramGb = totalRamMb / 1024f
        val api = Build.VERSION.SDK_INT
        val androidLabel = "Android ${Build.VERSION.RELEASE} (API $api)"

        val (tier, reason) = when {
            api < Build.VERSION_CODES.O -> {
                FrameGenCompatibilityTier.UNSUPPORTED to
                    "Butuh Android 8.0+ untuk penjadwalan grafis/compute modern."
            }
            gpu.vulkanSupported && gpu.vulkanLevel >= 1 && ramGb >= 5.5f && gpu.maxRefreshRateHz >= 90f -> {
                FrameGenCompatibilityTier.FULLY_SUPPORTED to
                    "Perangkat mendukung Vulkan compute, refresh rate tinggi, dan RAM memadai untuk Lab Internal RecordSafe. Catatan: injeksi frame paksa ke game pihak ketiga tidak diizinkan Android."
            }
            gpu.supportsComputeShaders && ramGb >= 3.5f -> {
                FrameGenCompatibilityTier.PARTIALLY_SUPPORTED to
                    "OpenGL ES 3.1+ atau Vulkan tersedia untuk lab interpolasi internal. Injeksi ke pipeline game pihak ketiga tidak tersedia di non-root."
            }
            ramGb >= 2.0f -> {
                FrameGenCompatibilityTier.EXPERIMENTAL to
                    "Kemampuan compute terbatas; lab internal memakai fallback blend vektor ringan."
            }
            else -> {
                FrameGenCompatibilityTier.UNSUPPORTED to
                    "RAM/GPU belum mencukupi untuk beban interpolasi frame."
            }
        }

        return FrameGenCompatibilityReport(
            tier = tier,
            externalGameInjectionSupported = false,
            androidVersionLabel = androidLabel,
            vulkanLabel = gpu.vulkanVersionString,
            glesLabel = "OpenGL ES ${gpu.glesMajorMinor}",
            gpuRenderer = gpu.renderer,
            ramGb = ramGb,
            maxRefreshHz = gpu.maxRefreshRateHz,
            reason = reason
        )
    }
}
