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
    GAME_USER_SETTINGS("GameUserSettings.ini"),
    DEVICE_PROFILES("DeviceProfiles.ini")
}

data class ConfigPreset(
    val id: String,
    val orderNumber: String,
    val title: String,
    val badge: String,
    val chipHint: String,
    val targetFps: Int,
    val resolutionPct: Int,
    val textureLevel: Int,
    val shadowLevel: Int,
    val viewDistanceLevel: Int,
    val antiAliasingLevel: Int,
    val effectsLevel: Int,
    val ramHint: String,
    val description: String,
    val isOriginal: Boolean = false,
    val engineIniContent: String,
    val gameUserSettingsIniContent: String,
    val deviceProfilesIniContent: String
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
    val adviceNote: String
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

    /**
     * Five curated 3-file Wuthering Waves presets (Engine.ini + GameUserSettings.ini + DeviceProfiles.ini).
     * Row 1 restores original game defaults; Row 2 is the user's harmonized BALANCED HD 60 FPS config;
     * Rows 3–5 cover lightweight entry-mid, crisp flagship HD, and cinematic ultra with cooler.
     */
    val presets: List<ConfigPreset> = listOf(
        // 01 — Config Original
        ConfigPreset(
            id = "wuwa_original",
            orderNumber = "01",
            title = "Config Original",
            badge = "Bawaan Ori",
            chipHint = "Semua Perangkat • Default Resmi Wuthering Waves",
            targetFps = 60,
            resolutionPct = 100,
            textureLevel = 1,
            shadowLevel = 3,
            viewDistanceLevel = 1,
            antiAliasingLevel = 1,
            effectsLevel = 1,
            ramHint = "Standar",
            description = "Mengembalikan Engine.ini, GameUserSettings.ini, dan mengosongkan DeviceProfiles.ini persis bawaan resmi game (Vulkan aktif, VSync standar). Resolusi layar HP tetap aman.",
            isOriginal = true,
            engineIniContent = """
${WuWaConfigData.ORIGINAL_CORE_SYSTEM}

[/Script/Engine.RendererSettings]
r.Android.VulkanSetting=1
r.MaxAnisotropy=2
""".trimIndent(),
            gameUserSettingsIniContent = buildGameUserSettings(
                resQuality = "100.000000",
                viewDistance = 1,
                aa = 1,
                shadow = 3,
                postProcess = 1,
                texture = 1,
                effects = 1,
                foliage = 1,
                shading = 3,
                kuroRender = 3,
                kuroLocal = 0,
                vsync = true,
                fpsLimit = 60,
                useDesiredHeight = false
            ),
            deviceProfilesIniContent = ""
        ),

        // 02 — BALANCED HD 60 FPS (User's config, cleanly harmonized)
        ConfigPreset(
            id = "balanced_hd_60",
            orderNumber = "02",
            title = "BALANCED HD 60 FPS",
            badge = "Direkomendasikan",
            chipHint = "Dimensity 8300–9400 • ARM Mali • 8 GB RAM • Vulkan",
            targetFps = 60,
            resolutionPct = 100,
            textureLevel = 3,
            shadowLevel = 1,
            viewDistanceLevel = 1,
            antiAliasingLevel = 2,
            effectsLevel = 2,
            ramHint = "8 GB+",
            description = "Tekstur tajam Level 3, bayangan ringan (Low) yang sudah diselaraskan agar adem di GPU Mali, refleksi air bersih, AA Medium, tanpa film grain/chromatic aberration.",
            engineIniContent = buildPresetEngineIni(
                viewDistance = 1,
                aa = 2,
                postProcess = 2,
                texture = 3,
                effects = 2,
                foliage = 2,
                shading = 2,
                shadowQuality = 1,
                shadowDistScale = "0.85",
                shadowMinRes = 512,
                shadowObjRes = 768,
                shadowObjMax = 768,
                foliageLodScale = "1.2",
                grassCull = 6000,
                nearCull = 5000,
                midCull = 8500,
                farCull = 16000,
                impostorCull = 80000,
                streamingRange = "1.1",
                gtaoQuality = 1,
                ssrHalfRes = 1,
                waterSsrDiv = "1.5",
                waterSsrStep = 20,
                landscapeSsr = 1,
                reflRes = 256,
                maxAnisotropy = 8,
                fullyLoadTex = 0,
                mipBias = "0",
                meshLodBias = "0",
                staticLodScale = "0.9"
            ),
            gameUserSettingsIniContent = buildGameUserSettings(
                resQuality = "100.000000",
                viewDistance = 1,
                aa = 2,
                shadow = 1,
                postProcess = 2,
                texture = 3,
                effects = 2,
                foliage = 2,
                shading = 2,
                kuroRender = 3,
                kuroLocal = 3,
                vsync = false,
                fpsLimit = 60,
                useDesiredHeight = true
            ),
            deviceProfilesIniContent = WuWaConfigData.buildDeviceProfiles(
                targetProfileName = "Android_High",
                maxAnisotropy = 8,
                cvars = listOf(
                    "r.imp.SSMbScaleLod0=0.0",
                    "r.imp.SSMbScaleLod1=0.0",
                    "r.DontLimitOnBattery=1",
                    "rr.kuro.BurstRenderMode=0",
                    "s.PriorityAsyncLoadingExtraTime=5",
                    "r.EyeAdaptationQuality=1",
                    "r.SupportStationarySkylight=1",
                    "r.DefaultFeature.LightUnits=1",
                    "r.SSR.Quality=2",
                    "r.RefractionQuality=1",
                    "r.LensFlareQuality=1",
                    "r.LightShaftQuality=1",
                    "r.SSGI.Enable=0",
                    "r.SSGI.Quality=0",
                    "r.SSR.HalfResSceneColor=1",
                    "r.SeparateTranslucency=0",
                    "r.TranslucencyVolumeBlur=0",
                    "r.Streaming.MipBias=0",
                    "r.DiscardUnusedQuality=0",
                    "r.StaticMesh.VertexCompressEnabled=1",
                    "r.FogVisibilityCulling.Enable=1",
                    "r.LandscapeLOD0ScreenSizeScale=1",
                    "r.LandscapeReverseLODScaleFactor=2",
                    "r.SkyBlending.AllowSettingLerpPerFrame=0",
                    "Niagara.GPUCulling=1",
                    "sg.RayTracingQuality=0",
                    "sg.ViewDistanceQuality=1",
                    "sg.AntiAliasingQuality=2",
                    "sg.ShadowQuality=1",
                    "sg.PostProcessQuality=2",
                    "sg.TextureQuality=3",
                    "sg.EffectsQuality=2",
                    "sg.ShadingQuality=2",
                    "r.MaxAnisotropy=8",
                    "r.Tonemapper.GrainQuantization=0",
                    "r.FilmGrain=0"
                )
            )
        ),

        // 03 — LITE BOOST 60 FPS (Entry–Mid & Low RAM)
        ConfigPreset(
            id = "lite_boost_60",
            orderNumber = "03",
            title = "LITE BOOST 60 FPS",
            badge = "Paling Ringan",
            chipHint = "SD 6xx–778G • Helio G85–G99 • Dimensity 6000–8100 • 4–6 GB",
            targetFps = 60,
            resolutionPct = 75,
            textureLevel = 1,
            shadowLevel = 0,
            viewDistanceLevel = 0,
            antiAliasingLevel = 0,
            effectsLevel = 0,
            ramHint = "4–6 GB",
            description = "Fokus FPS stabil & suhu adem untuk HP RAM 4–6 GB. Skala resolusi 75%, bayangan/rumput/refleksi berat dimatikan, mip texture diperingan agar bebas drop di combat ramai.",
            engineIniContent = buildPresetEngineIni(
                viewDistance = 0,
                aa = 0,
                postProcess = 0,
                texture = 1,
                effects = 0,
                foliage = 0,
                shading = 0,
                shadowQuality = 0,
                shadowDistScale = "0.45",
                shadowMinRes = 256,
                shadowObjRes = 256,
                shadowObjMax = 384,
                foliageLodScale = "0.55",
                grassCull = 1500,
                nearCull = 2500,
                midCull = 4500,
                farCull = 9000,
                impostorCull = 40000,
                streamingRange = "0.85",
                gtaoQuality = 0,
                ssrHalfRes = 1,
                waterSsrDiv = "2.0",
                waterSsrStep = 8,
                landscapeSsr = 0,
                reflRes = 128,
                maxAnisotropy = 2,
                fullyLoadTex = 0,
                mipBias = "1",
                meshLodBias = "1",
                staticLodScale = "1.25",
                extraRendererLines = listOf(
                    "r.SSR.Quality=0",
                    "r.RefractionQuality=0",
                    "r.VolumetricFog=0",
                    "r.DefaultFeature.MotionBlur=0",
                    "r.DepthOfFieldQuality=0"
                )
            ),
            gameUserSettingsIniContent = buildGameUserSettings(
                resQuality = "75.000000",
                viewDistance = 0,
                aa = 0,
                shadow = 0,
                postProcess = 0,
                texture = 1,
                effects = 0,
                foliage = 0,
                shading = 0,
                kuroRender = 1,
                kuroLocal = 1,
                vsync = false,
                fpsLimit = 60,
                useDesiredHeight = false
            ),
            deviceProfilesIniContent = WuWaConfigData.buildDeviceProfiles(
                targetProfileName = "Android_Low",
                maxAnisotropy = 2,
                cvars = listOf(
                    "r.imp.SSMbScaleLod0=1.0",
                    "r.imp.SSMbScaleLod1=1.0",
                    "r.DontLimitOnBattery=1",
                    "r.SSR.Quality=0",
                    "r.SSGI.Enable=0",
                    "r.SSGI.Quality=0",
                    "r.RefractionQuality=0",
                    "r.LensFlareQuality=0",
                    "r.LightShaftQuality=0",
                    "r.SeparateTranslucency=0",
                    "r.TranslucencyVolumeBlur=0",
                    "r.Streaming.MipBias=1",
                    "r.StaticMesh.VertexCompressEnabled=1",
                    "r.FogVisibilityCulling.Enable=1",
                    "Niagara.GPUCulling=1",
                    "sg.RayTracingQuality=0",
                    "sg.ViewDistanceQuality=0",
                    "sg.AntiAliasingQuality=0",
                    "sg.ShadowQuality=0",
                    "sg.PostProcessQuality=0",
                    "sg.TextureQuality=1",
                    "sg.EffectsQuality=0",
                    "sg.ShadingQuality=0",
                    "r.MaxAnisotropy=2",
                    "r.Tonemapper.GrainQuantization=0",
                    "r.FilmGrain=0"
                )
            )
        ),

        // 04 — HD SHARP 60 FPS (Flagship 12 GB+)
        ConfigPreset(
            id = "hd_sharp_60",
            orderNumber = "04",
            title = "HD SHARP 60 FPS",
            badge = "HD Tajam",
            chipHint = "SD 8 Gen 2/3 • Dimensity 9200–9400 • Exynos 2400 • 12 GB+",
            targetFps = 60,
            resolutionPct = 100,
            textureLevel = 3,
            shadowLevel = 2,
            viewDistanceLevel = 2,
            antiAliasingLevel = 3,
            effectsLevel = 2,
            ramHint = "12 GB+",
            description = "Kualitas tajam seimbang untuk flagship RAM besar. Jarak pandang luas, AA halus (High), bayangan karakter bersih (Medium), refleksi air & anisotropic 16× tanpa film grain.",
            engineIniContent = buildPresetEngineIni(
                viewDistance = 2,
                aa = 3,
                postProcess = 2,
                texture = 3,
                effects = 2,
                foliage = 2,
                shading = 3,
                shadowQuality = 2,
                shadowDistScale = "1.35",
                shadowMinRes = 768,
                shadowObjRes = 1024,
                shadowObjMax = 1024,
                foliageLodScale = "1.6",
                grassCull = 9000,
                nearCull = 6000,
                midCull = 10000,
                farCull = 20000,
                impostorCull = 100000,
                streamingRange = "1.2",
                gtaoQuality = 2,
                ssrHalfRes = 0,
                waterSsrDiv = "1.0",
                waterSsrStep = 32,
                landscapeSsr = 1,
                reflRes = 512,
                maxAnisotropy = 16,
                fullyLoadTex = 1,
                mipBias = "-0.5",
                meshLodBias = "-0.5",
                staticLodScale = "0.75"
            ),
            gameUserSettingsIniContent = buildGameUserSettings(
                resQuality = "100.000000",
                viewDistance = 2,
                aa = 3,
                shadow = 2,
                postProcess = 2,
                texture = 3,
                effects = 2,
                foliage = 2,
                shading = 3,
                kuroRender = 3,
                kuroLocal = 3,
                vsync = false,
                fpsLimit = 60,
                useDesiredHeight = true
            ),
            deviceProfilesIniContent = WuWaConfigData.buildDeviceProfiles(
                targetProfileName = "Android_High",
                maxAnisotropy = 16,
                cvars = listOf(
                    "r.imp.SSMbScaleLod0=0.0",
                    "r.imp.SSMbScaleLod1=0.0",
                    "r.DontLimitOnBattery=1",
                    "rr.kuro.BurstRenderMode=0",
                    "s.PriorityAsyncLoadingExtraTime=5",
                    "r.EyeAdaptationQuality=1",
                    "r.SupportStationarySkylight=1",
                    "r.DefaultFeature.LightUnits=1",
                    "r.SSR.Quality=2",
                    "r.RefractionQuality=2",
                    "r.LensFlareQuality=1",
                    "r.LightShaftQuality=1",
                    "r.SSGI.Enable=0",
                    "r.SSGI.Quality=1",
                    "r.SSR.HalfResSceneColor=0",
                    "r.SeparateTranslucency=0",
                    "r.TranslucencyVolumeBlur=0",
                    "r.Streaming.MipBias=-0.5",
                    "r.DiscardUnusedQuality=0",
                    "r.StaticMesh.VertexCompressEnabled=1",
                    "r.FogVisibilityCulling.Enable=1",
                    "r.LandscapeLOD0ScreenSizeScale=1",
                    "r.LandscapeReverseLODScaleFactor=2",
                    "Niagara.GPUCulling=1",
                    "sg.RayTracingQuality=0",
                    "sg.ViewDistanceQuality=2",
                    "sg.AntiAliasingQuality=3",
                    "sg.ShadowQuality=2",
                    "sg.PostProcessQuality=2",
                    "sg.TextureQuality=3",
                    "sg.EffectsQuality=2",
                    "sg.ShadingQuality=3",
                    "r.MaxAnisotropy=16",
                    "r.Tonemapper.GrainQuantization=0",
                    "r.FilmGrain=0"
                )
            )
        ),

        // 05 — CINEMATIC ULTRA 60 FPS (Flagship + Cooler)
        ConfigPreset(
            id = "cinematic_ultra_60",
            orderNumber = "05",
            title = "CINEMATIC ULTRA 60 FPS",
            badge = "Sinematik",
            chipHint = "Flagship S/S+ + Cooler • SD 8 Gen 3/Elite • Dimensity 9300–9400",
            targetFps = 60,
            resolutionPct = 100,
            textureLevel = 3,
            shadowLevel = 3,
            viewDistanceLevel = 3,
            antiAliasingLevel = 3,
            effectsLevel = 3,
            ramHint = "12–16 GB",
            description = "Visual maksimal untuk showcase & rekam konten. SSGI aktif, SSR penuh, jarak bayangan/foliage jauh, LOD tajam, motion blur & film grain dimatikan. Disarankan pakai kipas cooler.",
            engineIniContent = buildPresetEngineIni(
                viewDistance = 3,
                aa = 3,
                postProcess = 3,
                texture = 3,
                effects = 3,
                foliage = 3,
                shading = 3,
                shadowQuality = 3,
                shadowDistScale = "2.0",
                shadowMinRes = 1024,
                shadowObjRes = 1024,
                shadowObjMax = 1536,
                foliageLodScale = "2.0",
                grassCull = 12000,
                nearCull = 7000,
                midCull = 12000,
                farCull = 24000,
                impostorCull = 120000,
                streamingRange = "1.35",
                gtaoQuality = 2,
                ssrHalfRes = 0,
                waterSsrDiv = "1.0",
                waterSsrStep = 36,
                landscapeSsr = 1,
                reflRes = 512,
                maxAnisotropy = 16,
                fullyLoadTex = 1,
                mipBias = "-1",
                meshLodBias = "-1",
                staticLodScale = "0.65",
                extraRendererLines = listOf(
                    "r.SSGI.Enable=1",
                    "r.SSGI.Quality=2",
                    "r.DefaultFeature.MotionBlur=0",
                    "r.MotionBlurQuality=0"
                )
            ),
            gameUserSettingsIniContent = buildGameUserSettings(
                resQuality = "100.000000",
                viewDistance = 3,
                aa = 3,
                shadow = 3,
                postProcess = 3,
                texture = 3,
                effects = 3,
                foliage = 3,
                shading = 3,
                kuroRender = 3,
                kuroLocal = 3,
                vsync = false,
                fpsLimit = 60,
                useDesiredHeight = true
            ),
            deviceProfilesIniContent = WuWaConfigData.buildDeviceProfiles(
                targetProfileName = "Android_High",
                maxAnisotropy = 16,
                cvars = listOf(
                    "r.imp.SSMbScaleLod0=0.0",
                    "r.imp.SSMbScaleLod1=0.0",
                    "r.DontLimitOnBattery=1",
                    "rr.kuro.BurstRenderMode=0",
                    "s.PriorityAsyncLoadingExtraTime=5",
                    "r.EyeAdaptationQuality=1",
                    "r.SupportStationarySkylight=1",
                    "r.DefaultFeature.LightUnits=1",
                    "r.SSR.Quality=3",
                    "r.RefractionQuality=2",
                    "r.LensFlareQuality=1",
                    "r.LightShaftQuality=1",
                    "r.SSGI.Enable=1",
                    "r.SSGI.Quality=2",
                    "r.SSR.HalfResSceneColor=0",
                    "r.SeparateTranslucency=0",
                    "r.TranslucencyVolumeBlur=0",
                    "r.Streaming.MipBias=-1",
                    "r.DiscardUnusedQuality=0",
                    "r.StaticMesh.VertexCompressEnabled=1",
                    "r.FogVisibilityCulling.Enable=1",
                    "r.LandscapeLOD0ScreenSizeScale=1",
                    "r.LandscapeReverseLODScaleFactor=2",
                    "r.SkyBlending.AllowSettingLerpPerFrame=0",
                    "Niagara.GPUCulling=1",
                    "sg.RayTracingQuality=0",
                    "sg.ViewDistanceQuality=3",
                    "sg.AntiAliasingQuality=3",
                    "sg.ShadowQuality=3",
                    "sg.PostProcessQuality=3",
                    "sg.TextureQuality=3",
                    "sg.EffectsQuality=3",
                    "sg.ShadingQuality=3",
                    "r.MaxAnisotropy=16",
                    "r.Tonemapper.GrainQuantization=0",
                    "r.FilmGrain=0"
                )
            )
        )
    )

    val graphicPatches: List<GraphicPatchItem> = listOf(
        GraphicPatchItem(
            id = "unlock_120",
            title = "Buka Batas 120 FPS",
            category = "Framerate",
            description = "Menghapus pembatas 60 FPS bawaan dan menargetkan engine ke 120 FPS.",
            lines = listOf("t.MaxFPS=120", "r.MaxFPS=120", "r.VSync=0", "bSmoothFrameRate=False")
        ),
        GraphicPatchItem(
            id = "no_vol_fog",
            title = "Matikan Kabut Volumetrik",
            category = "Pasca-Proses",
            description = "Menghemat beban fillrate GPU secara signifikan di wilayah open-world.",
            lines = listOf("r.VolumetricFog=0", "r.Fog=0")
        ),
        GraphicPatchItem(
            id = "no_blur_dof",
            title = "Matikan Motion Blur & Depth of Field",
            category = "Pasca-Proses",
            description = "Menghilangkan efek buram putaran kamera agar pertarungan lebih tajam dan bersih.",
            lines = listOf("r.DefaultFeature.MotionBlur=0", "r.MotionBlurQuality=0", "r.DepthOfFieldQuality=0"),
            defaultChecked = true
        ),
        GraphicPatchItem(
            id = "fxaa_light",
            title = "Anti-Aliasing FXAA Ringan",
            category = "Anti-Aliasing",
            description = "Mengganti TAA berat dengan FXAA ringan untuk mengurangi ghosting dan beban render.",
            lines = listOf("r.PostProcessAAQuality=1", "r.DefaultFeature.AntiAliasing=1")
        ),
        GraphicPatchItem(
            id = "pool_1024",
            title = "Pool Streaming Tekstur 1024 MB",
            category = "Memori",
            description = "Mencegah tekstur buram dimuat ulang saat teleportasi atau combat cepat.",
            lines = listOf("r.TextureStreaming=1", "r.Streaming.PoolSize=1024", "r.Streaming.LimitPoolSizeToVRAM=1"),
            defaultChecked = true
        ),
        GraphicPatchItem(
            id = "no_ssr_refract",
            title = "Matikan SSR & Refraksi Air",
            category = "Pasca-Proses",
            description = "Mengurangi drop FPS tajam saat kamera menghadap air atau permukaan basah.",
            lines = listOf("r.SSR.Quality=0", "r.RefractionQuality=0")
        ),
        GraphicPatchItem(
            id = "vulkan_safe_only",
            title = "Vulkan Only (Kunci Pipeline Android)",
            category = "Pipeline",
            description = "Memaksa renderer Vulkan Mobile agar konsisten dan menghindari fallback OpenGL.",
            lines = listOf("r.Android.VulkanSetting=1", "r.Android.DisableVulkanSM5Support=1")
        )
    )

    fun analyzeDevice(info: DeviceInfoSnapshot?, batteryTempC: Float): SpecAnalysisResult {
        val ramGb = info?.ramTotalGb ?: 0f
        val soc = (info?.socHardware ?: "Unknown").uppercase()
        val isHot = batteryTempC >= 40f

        val isUltraSoc = soc.contains("8 GEN 3") || soc.contains("ELITE") ||
            soc.contains("9300") || soc.contains("9400") || soc.contains("2400")
        val isFlagshipSoc = isUltraSoc || soc.contains("8 GEN 2") || soc.contains("8300") ||
            soc.contains("8400") || soc.contains("9200") || soc.contains("7+ GEN")

        val tier = when {
            ramGb >= 10f && isFlagshipSoc -> "Flagship Tier"
            ramGb >= 7.5f && (isFlagshipSoc || soc.contains("8") || soc.contains("8200") || soc.contains("7")) -> "High-End / Upper Mid"
            ramGb >= 5.5f -> "Mid-Range / Entry-Mid"
            else -> "Entry-Level / Low RAM"
        }

        val recId = when {
            isHot -> "lite_boost_60"
            ramGb < 6.0f -> "lite_boost_60"
            tier == "Flagship Tier" -> "hd_sharp_60"
            tier == "High-End / Upper Mid" -> "balanced_hd_60"
            else -> "lite_boost_60"
        }

        val recSummary = when {
            isHot -> "Suhu baterai tinggi (${"%.1f".format(batteryTempC)}°C). Disarankan LITE BOOST 60 FPS agar suhu segera turun & stabil."
            ramGb < 6.0f -> "RAM terbatas (${"%.1f".format(ramGb)} GB). Gunakan LITE BOOST 60 FPS supaya hemat memori dan bebas drop."
            tier == "Flagship Tier" -> "Perangkat kuat (${"%.1f".format(ramGb)} GB RAM). Cocok pakai HD SHARP 60 FPS (atau CINEMATIC ULTRA dengan cooler)."
            tier == "High-End / Upper Mid" -> "Cocok memakai BALANCED HD 60 FPS — tekstur tajam Level 3 dengan bayangan ringan yang adem."
            else -> "Gunakan LITE BOOST 60 FPS untuk stabilitas frame-rate maksimal."
        }

        val advice = if (isHot) {
            "Backup otomatis (.bak) aktif untuk Engine.ini, GameUserSettings.ini & DeviceProfiles.ini."
        } else {
            "Path [Core.System] & resolusi layar asli HP kamu otomatis dipertahankan saat menerapkan config."
        }

        return SpecAnalysisResult(
            socTierLabel = tier,
            isHot = isHot,
            recommendedPresetId = recId,
            recommendedSummary = recSummary,
            adviceNote = advice
        )
    }

    fun applyPatchesToIni(existingIni: String, selectedPatches: List<GraphicPatchItem>): String {
        val base = existingIni.ifBlank { presets[1].engineIniContent }
        val lines = base.lines().toMutableList()
        var targetIdx = lines.indexOfFirst { it.trim().equals("[ConsoleVariables]", ignoreCase = true) }
        if (targetIdx == -1) {
            targetIdx = lines.indexOfFirst { it.trim().equals("[SystemSettings]", ignoreCase = true) }
        }
        if (targetIdx == -1) {
            if (lines.isNotEmpty() && lines.last().isNotBlank()) lines.add("")
            lines.add("[ConsoleVariables]")
            targetIdx = lines.lastIndex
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

        val insertPos = (targetIdx + 1).coerceAtMost(lines.size)
        patchMap.entries.filter { it.key !in updatedKeys }.reversed().forEach { (k, v) ->
            lines.add(insertPos, "$k=$v")
        }
        return lines.joinToString("\n")
    }

    fun applyApiToIni(ini: String, useVulkan: Boolean, targetFps: Int): String {
        val lines = ini.ifBlank { presets[1].engineIniContent }.lines().toMutableList()
        val updates = mapOf(
            "r.Android.VulkanSetting" to if (useVulkan) "1" else "0",
            "r.Android.DisableVulkanSM5Support" to "1",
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
        var targetIdx = lines.indexOfFirst { it.trim().equals("[/Script/Engine.RendererSettings]", ignoreCase = true) }
        if (targetIdx == -1) {
            lines.add("")
            lines.add("[/Script/Engine.RendererSettings]")
            targetIdx = lines.lastIndex
        }
        updates.filter { it.key !in seen }.entries.reversed().forEach { (k, v) ->
            lines.add(targetIdx + 1, "$k=$v")
        }
        return lines.joinToString("\n")
    }

    private fun buildPresetEngineIni(
        viewDistance: Int,
        aa: Int,
        postProcess: Int,
        texture: Int,
        effects: Int,
        foliage: Int,
        shading: Int,
        shadowQuality: Int,
        shadowDistScale: String,
        shadowMinRes: Int,
        shadowObjRes: Int,
        shadowObjMax: Int,
        foliageLodScale: String,
        grassCull: Int,
        nearCull: Int,
        midCull: Int,
        farCull: Int,
        impostorCull: Int,
        streamingRange: String,
        gtaoQuality: Int,
        ssrHalfRes: Int,
        waterSsrDiv: String,
        waterSsrStep: Int,
        landscapeSsr: Int,
        reflRes: Int,
        maxAnisotropy: Int,
        fullyLoadTex: Int,
        mipBias: String,
        meshLodBias: String,
        staticLodScale: String,
        extraRendererLines: List<String> = emptyList()
    ): String = buildString {
        appendLine(WuWaConfigData.ORIGINAL_CORE_SYSTEM)
        appendLine()
        appendLine("[ConsoleVariables]")
        appendLine("r.DontLimitOnBattery=1")
        appendLine("sg.ViewDistanceQuality=$viewDistance")
        appendLine("sg.AntiAliasingQuality=$aa")
        appendLine("sg.ShadowQuality=$shadowQuality")
        appendLine("sg.PostProcessQuality=$postProcess")
        appendLine("sg.TextureQuality=$texture")
        appendLine("sg.EffectsQuality=$effects")
        appendLine("sg.FoliageQuality=$foliage")
        appendLine("sg.ShadingQuality=$shading")
        appendLine("r.Water.SingleLayer.Depth=1")
        appendLine("r.Water.SingleLayer.TiledComposite=1")
        appendLine("r.FogVisibilityCulling.Enable=1")
        appendLine("r.MaxAnisotropy=$maxAnisotropy")
        appendLine("r.Streaming.FullyLoadUsedTextures=$fullyLoadTex")
        appendLine("r.Streaming.MipBias=$mipBias")
        appendLine("r.SkeletalMeshLODBias=$meshLodBias")
        appendLine("r.StaticMeshLODDistanceScale=$staticLodScale")
        appendLine()
        appendLine("[/Script/Engine.RendererSettings]")
        appendLine("r.Android.VulkanSetting=1")
        appendLine("r.Kuro.KuroBloomStreak=0")
        appendLine("r.SceneColorFringeQuality=0")
        appendLine("r.Tonemapper.Quality=1")
        appendLine("r.Mobile.GTAO.Quality=$gtaoQuality")
        appendLine("r.ShadowQuality=$shadowQuality")
        appendLine("r.Shadow.DistanceScale=$shadowDistScale")
        appendLine("r.Shadow.RadiusThreshold=0.03")
        appendLine("r.Shadow.MinResolution=$shadowMinRes")
        appendLine("r.Shadow.PerObjectShadowMapResolution=$shadowObjRes")
        appendLine("r.Shadow.PerObjectResolutionMax=$shadowObjMax")
        appendLine("r.Shadow.PerObjectResolutionMin=${(shadowObjRes / 2).coerceAtLeast(256)}")
        appendLine("foliage.LODDistanceScale=$foliageLodScale")
        appendLine("r.Kuro.Foliage.MobileNearCullDistanceMax=$nearCull")
        appendLine("r.Kuro.Foliage.MobileMiddleCullDistanceMax=$midCull")
        appendLine("r.Kuro.Foliage.MobileGrassCullDistanceMax=$grassCull")
        appendLine("r.Kuro.Foliage.MobileFarCullDistanceMax=$farCull")
        appendLine("r.Kuro.Foliage.MobileImpostorFarCullDistanceMax=$impostorCull")
        appendLine("wp.Runtime.KuroRuntimeStreamingRangeOverallScale=$streamingRange")
        appendLine("r.SSR.HalfResSceneColor=$ssrHalfRes")
        appendLine("r.Mobile.WaterSSRResDiv=$waterSsrDiv")
        appendLine("r.Mobile.WaterSSRStep=$waterSsrStep")
        appendLine("r.Mobile.EnableLandscapeSSR=$landscapeSsr")
        appendLine("r.Mobile.SSRLowPrecisionDepth=0")
        appendLine("r.ReflectionCaptureResolution=$reflRes")
        appendLine("r.TemporalAA.MobileStaticFrameWeight=0.25")
        appendLine("r.TemporalAA.MobileFrameWeight=0.25")
        appendLine("r.MobileLightShaft.DownSampleFactor=1")
        appendLine("r.MaxAnisotropy=$maxAnisotropy")
        appendLine("r.Tonemapper.GrainQuantization=0")
        appendLine("r.FilmGrain=0")
        extraRendererLines.forEach { appendLine(it) }
    }.trimEnd()

    private fun buildGameUserSettings(
        resQuality: String,
        viewDistance: Int,
        aa: Int,
        shadow: Int,
        postProcess: Int,
        texture: Int,
        effects: Int,
        foliage: Int,
        shading: Int,
        kuroRender: Int,
        kuroLocal: Int,
        vsync: Boolean,
        fpsLimit: Int,
        useDesiredHeight: Boolean
    ): String = """
[Internationalization]
Culture=en

[ScalabilityGroups]
sg.ResolutionQuality=$resQuality
sg.ViewDistanceQuality=$viewDistance
sg.AntiAliasingQuality=$aa
sg.ShadowQuality=$shadow
sg.PostProcessQuality=$postProcess
sg.TextureQuality=$texture
sg.EffectsQuality=$effects
sg.FoliageQuality=$foliage
sg.ShadingQuality=$shading
sg.KuroRenderQuality=$kuroRender
sg.KuroLocalRenderQuality=$kuroLocal
sg.RayTracingQuality=0

[/Script/Engine.GameUserSettings]
bUseVSync=${if (vsync) "True" else "False"}
bUseDynamicResolution=False
ResolutionSizeX=2400
ResolutionSizeY=1080
LastUserConfirmedResolutionSizeX=2400
LastUserConfirmedResolutionSizeY=1080
WindowPosX=-1
WindowPosY=-1
FullscreenMode=1
GameQualitySettingLevel=$kuroRender
LastConfirmedFullscreenMode=1
PreferredFullscreenMode=0
Version=5
AudioQualityLevel=0
LastConfirmedAudioQualityLevel=0
FrameRateLimit=${fpsLimit}.000000
FramePace=$fpsLimit
DesiredScreenWidth=1280
bUseDesiredScreenHeight=${if (useDesiredHeight) "True" else "False"}
DesiredScreenHeight=720
LastUserConfirmedDesiredScreenWidth=1280
LastUserConfirmedDesiredScreenHeight=720
LastRecommendedScreenWidth=-1.000000
LastRecommendedScreenHeight=-1.000000
LastCPUBenchmarkResult=-1.000000
LastGPUBenchmarkResult=-1.000000
LastGPUBenchmarkMultiplier=1.000000
bUseHDRDisplayOutput=False
HDRDisplayOutputNits=1000
""".trimIndent()
}
