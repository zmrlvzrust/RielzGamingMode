package com.example.core.config

import com.example.core.device.DeviceInfoSnapshot

data class GameConfigTarget(
    val id: String,
    val label: String,
    val packageName: String,
    val baseConfigDir: String,
    val logFilePath: String,
    val isCustom: Boolean = false
)

enum class ConfigFileType(val fileName: String) {
    ENGINE("Engine.ini"),
    SCALABILITY("Scalability.ini"),
    DEVICE_PROFILES("DeviceProfiles.ini")
}

data class ConfigPreset(
    val id: String,
    val title: String,
    val badge: String,
    val chipHint: String,
    val targetFps: Int,
    val poolSizeMb: Int,
    val screenPercent: Int,
    val gcIntervalSec: Int,
    val description: String,
    val engineIniContent: String,
    val scalabilityIniContent: String
)

data class GraphicPatchItem(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val lines: List<String>,
    val defaultChecked: Boolean = false
)

data class SpecAnalysisResult(
    val socTierLabel: String,
    val isHot: Boolean,
    val recommendedPresetId: String,
    val recommendedSummary: String,
    val spoofAdvice: String
)

object EngineConfigCatalog {

    val targets: List<GameConfigTarget> = listOf(
        GameConfigTarget(
            id = "wuwa_global",
            label = "Wuthering Waves (Global)",
            packageName = "com.kurogame.wutheringwaves.global",
            baseConfigDir = "/storage/emulated/0/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Saved/Config/Android",
            logFilePath = "/storage/emulated/0/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Saved/Logs/Client.log"
        ),
        GameConfigTarget(
            id = "wuwa_cn",
            label = "Wuthering Waves (CN Resmi)",
            packageName = "com.kurogame.mingchao",
            baseConfigDir = "/storage/emulated/0/Android/data/com.kurogame.mingchao/files/UE4Game/Client/Client/Saved/Config/Android",
            logFilePath = "/storage/emulated/0/Android/data/com.kurogame.mingchao/files/UE4Game/Client/Client/Saved/Logs/Client.log"
        ),
        GameConfigTarget(
            id = "nte_custom",
            label = "NTE (UE5)",
            packageName = "com.hotta.nte",
            baseConfigDir = "/storage/emulated/0/Android/data/com.hotta.nte/files/UE5Game/NTE/Saved/Config/Android",
            logFilePath = "/storage/emulated/0/Android/data/com.hotta.nte/files/UE5Game/NTE/Saved/Logs/NTE.log"
        ),
        GameConfigTarget(
            id = "silver_palace",
            label = "Silver Palace (UE5)",
            packageName = "com.elementa.silverpalace",
            baseConfigDir = "/storage/emulated/0/Android/data/com.elementa.silverpalace/files/UE5Game/SilverPalace/Saved/Config/Android",
            logFilePath = "/storage/emulated/0/Android/data/com.elementa.silverpalace/files/UE5Game/SilverPalace/Saved/Logs/SilverPalace.log"
        )
    )

    fun buildCustomTarget(
        packageName: String,
        label: String,
        baseConfigDir: String? = null,
        logFilePath: String? = null
    ): GameConfigTarget {
        val cleanPkg = packageName.trim()
        val safeLabel = label.trim().ifBlank { cleanPkg }
        val defaultCfg = "/storage/emulated/0/Android/data/$cleanPkg/files"
        val defaultLog = "/storage/emulated/0/Android/data/$cleanPkg/files/UE4Game/Client/Client/Saved/Logs/Client.log"
        return GameConfigTarget(
            id = "custom_$cleanPkg",
            label = safeLabel,
            packageName = cleanPkg,
            baseConfigDir = baseConfigDir?.trim().takeUnless { it.isNullOrBlank() } ?: defaultCfg,
            logFilePath = logFilePath?.trim().takeUnless { it.isNullOrBlank() } ?: defaultLog,
            isCustom = true
        )
    }

    val presets: List<ConfigPreset> = listOf(
        ConfigPreset(
            id = "balanced_60",
            title = "Seimbang Ringan 60 FPS (Vulkan)",
            badge = "Direkomendasikan",
            chipHint = "Flagship / High-End (SD 8/7+ Gen, Dimensity 8300–9400)",
            targetFps = 60,
            poolSizeMb = 1024,
            screenPercent = 85,
            gcIntervalSec = 45,
            description = "Profil anti force-close khusus Android Vulkan Only (shader Mobile ES3_1) dengan GarbageCollection aman (45s) & Pool 1024MB tanpa DeviceProfiles.ini.",
            engineIniContent = buildEngineIni(screenPct = 85, poolMb = 1024, gcSec = 45, fps = 60, shadowQ = 2, shadowRes = 1024, shadowDist = "0.72", foliage = "0.40", grass = "0.20", detail = 2),
            scalabilityIniContent = buildScalability(level = 1)
        ),
        ConfigPreset(
            id = "mid_booster",
            title = "Booster Ringan Chipset 60 FPS",
            badge = "Ekstra Ringan",
            chipHint = "Menengah (SD 6xx/7xx/845–870, Dimensity 800–8200, Exynos 980–1480)",
            targetFps = 60,
            poolSizeMb = 768,
            screenPercent = 80,
            gcIntervalSec = 40,
            description = "Konfigurasi Vulkan Only anti-crash + GC aman (40s), skala 80%, serta reduksi bayangan & partikel VFX untuk cegah drop FPS ToA/WhiWa.",
            engineIniContent = buildEngineIni(screenPct = 80, poolMb = 768, gcSec = 40, fps = 60, shadowQ = 1, shadowRes = 512, shadowDist = "0.60", foliage = "0.35", grass = "0.18", detail = 1),
            scalabilityIniContent = buildScalability(level = 1)
        ),
        ConfigPreset(
            id = "potato_ram",
            title = "Performa Kentang Hemat RAM",
            badge = "FPS & RAM Hemat",
            chipHint = "SoC Entry (SD 4xx/6xx/720G, Helio G85/G88, Unisoc T6xx–T7280)",
            targetFps = 60,
            poolSizeMb = 768,
            screenPercent = 70,
            gcIntervalSec = 35,
            description = "Profil Android Vulkan Only stabil untuk SoC entry & RAM hemat dengan GC aman (35s), Pool 768MB, skala 70%, mematikan kabut/rumput/AO/bloom/SSR.",
            engineIniContent = buildEngineIni(screenPct = 70, poolMb = 768, gcSec = 35, fps = 60, shadowQ = 0, shadowRes = 256, shadowDist = "0.45", foliage = "0.20", grass = "0.10", detail = 0),
            scalabilityIniContent = buildScalability(level = 0)
        ),
        ConfigPreset(
            id = "cinematic_ultra",
            title = "Kualitas Visual Sinematik",
            badge = "Grafis Ultra",
            chipHint = "Flagship S/S+ + Cooler (SD 8 Gen 2/3/Elite, Dimensity 9200–9400)",
            targetFps = 60,
            poolSizeMb = 1536,
            screenPercent = 100,
            gcIntervalSec = 60,
            description = "Render Vulkan Only aman tanpa crash dengan GC (60s), skala 100% tajam, jarak pandang jauh & pencahayaan penuh untuk perangkat RAM 12GB+.",
            engineIniContent = buildEngineIni(screenPct = 100, poolMb = 1536, gcSec = 60, fps = 60, shadowQ = 3, shadowRes = 1024, shadowDist = "0.95", foliage = "0.85", grass = "0.75", detail = 2, bloom = 2, fog = 0),
            scalabilityIniContent = buildScalability(level = 2)
        ),
        ConfigPreset(
            id = "cool_45",
            title = "Adem & Hemat Baterai 45 FPS",
            badge = "Kontrol Suhu",
            chipHint = "Cocok semua chipset saat suhu hangat / baterai hemat",
            targetFps = 45,
            poolSizeMb = 1024,
            screenPercent = 80,
            gcIntervalSec = 40,
            description = "Mengunci 45 FPS dengan Vulkan Only anti-crash & GC aman (40s) untuk menekan panas & konsumsi baterai selama sesi farming panjang.",
            engineIniContent = buildEngineIni(screenPct = 80, poolMb = 1024, gcSec = 40, fps = 45, shadowQ = 1, shadowRes = 512, shadowDist = "0.55", foliage = "0.35", grass = "0.20", detail = 1),
            scalabilityIniContent = buildScalability(level = 1)
        )
    )

    val graphicPatches: List<GraphicPatchItem> = listOf(
        GraphicPatchItem(
            id = "unlock_120",
            title = "Buka Batas 120 FPS",
            category = "Framerate",
            description = "Menghapus pembatas 60 FPS bawaan game dan memaksa target engine ke 120 FPS.",
            lines = listOf("t.MaxFPS=120", "r.MaxFPS=120", "r.VSync=0", "bSmoothFrameRate=False")
        ),
        GraphicPatchItem(
            id = "no_vol_fog",
            title = "Matikan Kabut Volumetrik",
            category = "Pasca-Pemrosesan",
            description = "Menghemat beban fillrate GPU secara signifikan di wilayah open-world.",
            lines = listOf("r.VolumetricFog=0", "r.Fog=0")
        ),
        GraphicPatchItem(
            id = "no_blur_dof",
            title = "Matikan Motion Blur & Depth of Field",
            category = "Pasca-Pemrosesan",
            description = "Menghilangkan efek buram putaran kamera agar pertarungan lebih tajam dan frame time rendah.",
            lines = listOf("r.DefaultFeature.MotionBlur=0", "r.MotionBlurQuality=0", "r.DepthOfFieldQuality=0"),
            defaultChecked = true
        ),
        GraphicPatchItem(
            id = "fxaa_light",
            title = "Anti-Aliasing FXAA Ringan",
            category = "Anti-Aliasing",
            description = "Mengganti TAA yang berat dengan FXAA ringan untuk mengurangi ghosting dan beban render.",
            lines = listOf("r.PostProcessAAQuality=1", "r.DefaultFeature.AntiAliasing=1")
        ),
        GraphicPatchItem(
            id = "pool_1024",
            title = "Perbesar Pool Streaming Tekstur (1024MB)",
            category = "Memori & Streaming",
            description = "Mencegah tekstur buram dimuat ulang saat teleportasi atau pertarungan cepat tanpa memicu crash VRAM.",
            lines = listOf("r.TextureStreaming=1", "r.Streaming.PoolSize=1024", "r.Streaming.LimitPoolSizeToVRAM=1"),
            defaultChecked = true
        ),
        GraphicPatchItem(
            id = "dyn_shadow_opt",
            title = "Optimasi Bayangan Dinamis",
            category = "Pencahayaan",
            description = "Mengurangi jarak kaskade bayangan 30% untuk ruang termal yang lebih dingin.",
            lines = listOf("r.Shadow.DistanceScale=0.7", "r.ShadowQuality=2", "r.Shadow.CSM.MaxCascades=2")
        ),
        GraphicPatchItem(
            id = "no_ssr_refract",
            title = "Matikan SSR & Refraksi Air",
            category = "Pasca-Pemrosesan",
            description = "Menghilangkan drop FPS tajam saat kamera mengarah ke genangan air / jalan basah.",
            lines = listOf("r.SSR.Quality=0", "r.RefractionQuality=0")
        ),
        GraphicPatchItem(
            id = "vulkan_safe_only",
            title = "Vulkan Only Safe (Anti-Crash SM5)",
            category = "Pipeline Android",
            description = "Memaksa shader Mobile Vulkan ES3_1 dan menonaktifkan fallback OpenGL ES 3.1.",
            lines = listOf("r.Android.VulkanSetting=1", "r.Android.DisableVulkanSM5Support=1", "r.Android.DisableOpenGLES31Support=1")
        )
    )

    fun analyzeDevice(info: DeviceInfoSnapshot?, batteryTempC: Float): SpecAnalysisResult {
        val ramGb = info?.ramTotalGb ?: 0f
        val soc = (info?.socHardware ?: "Unknown").uppercase()
        val isHot = batteryTempC >= 40f

        val tier = when {
            ramGb >= 10f && (soc.contains("8 GEN 2") || soc.contains("8 GEN 3") || soc.contains("ELITE") || soc.contains("9300") || soc.contains("9400")) -> "Flagship Tier"
            ramGb >= 7.5f && (soc.contains("8") || soc.contains("7+ GEN") || soc.contains("8300") || soc.contains("8200")) -> "High-End / Upper Mid"
            ramGb >= 5.5f -> "Mid-Range / Entry-Mid"
            else -> "Entry-Level / Low RAM"
        }

        val recId = when {
            isHot -> "cool_45"
            ramGb < 5.5f -> "potato_ram"
            tier == "Flagship Tier" -> "balanced_60"
            tier == "High-End / Upper Mid" -> "balanced_60"
            else -> "mid_booster"
        }

        val recSummary = when {
            isHot -> "Suhu baterai tinggi (${"%.1f".format(batteryTempC)}°C). Disarankan Kontrol Suhu 45 FPS Vulkan agar tidak thermal throttling."
            ramGb < 5.5f -> "RAM terbatas (${"%.1f".format(ramGb)} GB). Gunakan Performa Kentang Hemat RAM (Pool 768MB, GC 35s)."
            tier == "Flagship Tier" -> "Hardware sangat kuat. Gunakan Seimbang Ringan 60 FPS (atau Sinematik Ultra jika pakai cooler)."
            else -> "Perangkat menengah. Gunakan Booster Ringan 60 FPS (Vulkan Only) untuk stabilitas & suhu adem."
        }

        val spoofAdvice = if (isHot || tier != "Flagship Tier") {
            "Disarankan: No Spoof Device (Bersih Tanpa AFME/dp.Override) agar beban shader tidak memicu throttling atau force-close."
        } else {
            "Flagship terdeteksi: No Spoof tetap paling aman, atau coba Spoof Adreno 825 hanya bila pakai kipas pendingin."
        }

        return SpecAnalysisResult(
            socTierLabel = tier,
            isHot = isHot,
            recommendedPresetId = recId,
            recommendedSummary = recSummary,
            spoofAdvice = spoofAdvice
        )
    }

    fun applyPatchesToIni(existingIni: String, selectedPatches: List<GraphicPatchItem>): String {
        val base = existingIni.ifBlank { presets.first().engineIniContent }
        val lines = base.lines().toMutableList()
        var sysIdx = lines.indexOfFirst { it.trim().equals("[SystemSettings]", ignoreCase = true) }
        if (sysIdx == -1) {
            if (lines.isNotEmpty() && lines.last().isNotBlank()) lines.add("")
            lines.add("[SystemSettings]")
            sysIdx = lines.lastIndex
        }

        val patchMap = linkedMapOf<String, String>()
        selectedPatches.forEach { patch ->
            patch.lines.forEach { line ->
                val eq = line.indexOf('=')
                if (eq > 0) {
                    patchMap[line.substring(0, eq).trim()] = line.substring(eq + 1).trim()
                }
            }
        }

        val updatedKeys = mutableSetOf<String>()
        for (i in lines.indices) {
            val trimmed = lines[i].trim()
            val eq = trimmed.indexOf('=')
            if (eq > 0 && !trimmed.startsWith(";")) {
                val k = trimmed.substring(0, eq).trim()
                if (k in patchMap) {
                    lines[i] = "$k=${patchMap[k]}"
                    updatedKeys.add(k)
                }
            }
        }

        val insertPos = (sysIdx + 1).coerceAtMost(lines.size)
        patchMap.entries.filter { it.key !in updatedKeys }.reversed().forEach { (k, v) ->
            lines.add(insertPos, "$k=$v")
        }
        return lines.joinToString("\n")
    }

    fun applySpoofFlag(ini: String, spoofAdreno825: Boolean): String {
        val cleaned = ini.lines().filterNot { it.trim().startsWith("dp.Override=") }.toMutableList()
        if (spoofAdreno825) {
            val idx = cleaned.indexOfFirst { it.trim().equals("[SystemSettings]", ignoreCase = true) }
            if (idx >= 0) cleaned.add(idx + 1, "dp.Override=Android_Adreno825")
            else {
                cleaned.add("")
                cleaned.add("[SystemSettings]")
                cleaned.add("dp.Override=Android_Adreno825")
            }
        }
        return cleaned.joinToString("\n")
    }

    fun applyApiToIni(ini: String, useVulkan: Boolean, targetFps: Int): String {
        val lines = ini.ifBlank { presets.first().engineIniContent }.lines().toMutableList()
        val updates = mapOf(
            "r.Android.VulkanSetting" to if (useVulkan) "1" else "0",
            "r.Android.DisableVulkanSM5Support" to "1",
            "r.Android.DisableOpenGLES31Support" to if (useVulkan) "1" else "0",
            "r.Android.DisableVulkanSupport" to if (useVulkan) "0" else "1",
            "t.MaxFPS" to targetFps.toString(),
            "r.MaxFPS" to targetFps.toString(),
            "bSmoothFrameRate" to "False"
        )
        val seen = mutableSetOf<String>()
        for (i in lines.indices) {
            val eq = lines[i].indexOf('=')
            if (eq > 0 && !lines[i].trim().startsWith(";")) {
                val key = lines[i].substring(0, eq).trim()
                updates[key]?.let { v ->
                    lines[i] = "$key=$v"
                    seen.add(key)
                }
            }
        }
        var sysIdx = lines.indexOfFirst { it.trim().equals("[SystemSettings]", ignoreCase = true) }
        if (sysIdx == -1) {
            lines.add("")
            lines.add("[SystemSettings]")
            sysIdx = lines.lastIndex
        }
        updates.filter { it.key !in seen }.entries.reversed().forEach { (k, v) ->
            lines.add(sysIdx + 1, "$k=$v")
        }
        return lines.joinToString("\n")
    }

    private fun buildEngineIni(
        screenPct: Int,
        poolMb: Int,
        gcSec: Int,
        fps: Int,
        shadowQ: Int,
        shadowRes: Int,
        shadowDist: String,
        foliage: String,
        grass: String,
        detail: Int,
        bloom: Int = 0,
        fog: Int = 0
    ): String = """
[/Script/Engine.RendererSettings]
r.Android.DisableVulkanSupport=0
r.Android.DisableVulkanSM5Support=1
r.Android.DisableOpenGLES31Support=1
r.DefaultFeature.AntiAliasing=1
r.DefaultFeature.MotionBlur=0
r.DefaultFeature.Bloom=$bloom
r.DefaultFeature.AmbientOcclusion=0
r.DefaultFeature.LensFlare=0
r.DefaultFeature.AutoExposure=0

[/Script/Engine.GarbageCollectionSettings]
gc.CreateGCClusters=False
gc.IncrementalBeginDestroyEnabled=True
gc.TimeBetweenPurgingPendingKillObjects=$gcSec

[SystemSettings]
r.Android.VulkanSetting=1
r.MobileMSAA=0
r.Mobile.DisableVertexFog=1
r.PostProcessAAQuality=1
r.ScreenPercentage=$screenPct
t.MaxFPS=$fps
r.MaxFPS=$fps
r.VSync=0
bSmoothFrameRate=False
r.DetailMode=$detail
r.MaterialQualityLevel=$detail
r.ShadowQuality=$shadowQ
r.Shadow.CSM.MaxCascades=${if (shadowQ <= 1) 1 else 2}
r.Shadow.MaxCSMResolution=$shadowRes
r.Shadow.DistanceScale=$shadowDist
r.Fog=$fog
r.VolumetricFog=0
r.AmbientOcclusionLevels=0
r.BloomQuality=$bloom
r.DepthOfFieldQuality=0
r.LensFlareQuality=0
r.LightShaftQuality=0
r.SceneColorFringeQuality=0
r.SSR.Quality=0
r.RefractionQuality=0
r.ParticleLODBias=1
r.ParticleLightQuality=0
r.EmitterSpawnRateScale=0.75
r.ViewDistanceScale=0.88
r.SkeletalMeshLODBias=1
foliage.DensityScale=$foliage
foliage.LODDistanceScale=0.62
grass.DensityScale=$grass
r.TextureStreaming=1
r.Streaming.PoolSize=$poolMb
r.Streaming.LimitPoolSizeToVRAM=1
r.MaxAnisotropy=4
r.TonemapperFilm=0
r.Tonemapper.GrainQuantization=0
r.ShaderPipelineCache.Enabled=1
r.FinishCurrentFrame=0
r.OneFrameThreadLag=1
""".trimIndent()

    private fun buildScalability(level: Int): String = """
[PostProcessQuality@$level]
r.MotionBlurQuality=0
r.DepthOfFieldQuality=0
r.AmbientOcclusionLevels=0
r.BloomQuality=0
r.LensFlareQuality=0
r.SceneColorFringeQuality=0

[ShadowQuality@$level]
r.ShadowQuality=$level
r.Shadow.MaxResolution=${if (level == 0) 256 else if (level == 1) 512 else 1024}

[FoliageQuality@$level]
foliage.DensityScale=${if (level == 0) "0.25" else if (level == 1) "0.45" else "0.85"}
""".trimIndent()
}
