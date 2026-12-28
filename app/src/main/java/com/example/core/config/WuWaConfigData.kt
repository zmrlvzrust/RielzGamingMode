package com.example.core.config

/**
 * Default Wuthering Waves [Core.System] plugin search paths and safe INI merge helpers.
 * Keeping [Core.System] and user screen resolution intact prevents patch-update crashes
 * and stretched viewports across different Android aspect ratios.
 */
object WuWaConfigData {

    val ORIGINAL_CORE_SYSTEM: String = """
[Core.System]
Paths=../../../Engine/Content
Paths=%GAMEDIR%Content
Paths=../../../Client/Plugins/LGUI/LGUI/Content
Paths=../../../Engine/Plugins/PrefabSystem/Content
Paths=../../../Engine/Plugins/FX/Niagara/Content
Paths=../../../Client/Plugins/Kuro/KuroGameplay/Content
Paths=../../../Client/Plugins/Puerts/Puerts/Content
Paths=../../../Client/Plugins/Wwise/Content
Paths=../../../Engine/Plugins/Editor/GeometryMode/Content
Paths=../../../Engine/Plugins/MovieScene/SequencerScripting/Content
Paths=../../../Engine/Plugins/Experimental/PythonScriptPlugin/Content
Paths=../../../Client/Plugins/CrashSight/Content
Paths=../../../Engine/Plugins/ThirdParty/QuickEditor/Content
Paths=../../../Client/Plugins/Sharphereal/Content
Paths=../../../Engine/Plugins/Experimental/GeometryProcessing/Content
Paths=../../../Engine/Plugins/Experimental/VirtualHeightfieldMesh/Content
Paths=../../../Engine/Plugins/ThirdParty/ImpostorBaker/Content
Paths=../../../Client/Plugins/Kuro/ImposterBaker/Content
Paths=../../../Engine/Plugins/json2struct/Content
Paths=../../../Engine/Plugins/Experimental/FieldSystemPlugin/Content
Paths=../../../Client/Plugins/Kuro/TASdkPlugin/Content
Paths=../../../Client/Plugins/Kuro/KRDataAnalyticsPlugin/Content
Paths=../../../Engine/Plugins/rdLODtools/Content
Paths=../../../Engine/Plugins/Media/MediaCompositing/Content
Paths=../../../Client/Plugins/AudioMaterialPlugin/Content
Paths=../../../Engine/Plugins/Runtime/Nvidia/DLSS/Content
Paths=../../../Engine/Plugins/Runtime/HoudiniEngine/Content
Paths=../../../Client/Plugins/Kuro/KuroHotPatch/Content
Paths=../../../Client/Plugins/Kuro/KuroImposter/Content
Paths=../../../Client/Plugins/Kuro/KuroAutomationTool/Content
Paths=../../../Engine/Plugins/FX/HoudiniNiagara/Content
Paths=../../../Client/Plugins/LogicDriverLite/Content
Paths=../../../Client/Plugins/genesis-ue-plugin/RenderExporter/Content
Paths=../../../Engine/Plugins/KuroiOSDelegate/Content
Paths=../../../Client/Plugins/Kuro/KuroGameplayUI/Content
Paths=../../../Engine/Plugins/Runtime/Nvidia/OpacityMicroMap/Content
Paths=../../../Engine/Plugins/Experimental/ColorCorrectRegions/Content
Paths=../../../Engine/Plugins/Compositing/OpenCVLensDistortion/Content
Paths=../../../Engine/Plugins/Simplygon/Content
Paths=../../../Engine/Plugins/Experimental/FastGeoStreaming/Content
Paths=../../../Client/Plugins/Kuro/KuroWorldPartition/Content
Paths=../../../Client/Plugins/BlockoutToolsPlugin/Content
Paths=../../../Client/Plugins/ComfyTextures/Content
Paths=../../../Client/Plugins/Dcc2UE/Content
Paths=../../../Client/Plugins/KuroComputeShader/Content
Paths=../../../Client/Plugins/KuroPCG/KuroEcosystem/Content
Paths=../../../Client/Plugins/KuroTDM/Content
Paths=../../../Client/Plugins/Kuro/KuroBakedCloud/Content
Paths=../../../Client/Plugins/Kuro/KuroDynamicMeshBatch/Content
Paths=../../../Client/Plugins/Kuro/KuroGachaTools/Content
Paths=../../../Client/Plugins/Kuro/KuroGPUDrivenImposter/Content
Paths=../../../Client/Plugins/Kuro/KuroMaterialPerformanceWatchDog/Content
Paths=../../../Client/Plugins/Kuro/KuroPerfCat/Content
Paths=../../../Client/Plugins/Kuro/KuroPSOTools/Content
Paths=../../../Client/Plugins/Kuro/KuroPushSdk/Content
Paths=../../../Client/Plugins/MeshBlend/Content
Paths=../../../Client/Plugins/Puerts/ReactUMG/Content
Paths=../../../Client/Plugins/SdkParamExtend/Content
Paths=../../../Client/Plugins/SpinePlugin/Content
Paths=../../../Client/Plugins/TFlow/Content
Paths=../../../Client/Plugins/TpSafe/Content
Paths=../../../Engine/Plugins/AFME/Content
Paths=../../../Engine/Plugins/Animation/ACLPlugin/Content
Paths=../../../Engine/Plugins/AssetChecker/Content
Paths=../../../Engine/Plugins/AssetMemoryAnalyzer/Content
Paths=../../../Engine/Plugins/DawnSDK/DawnSDK/Content
Paths=../../../Engine/Plugins/Editor/LookDev/Content
Paths=../../../Engine/Plugins/Editor/SpeedTreeImporter/Content
Paths=../../../Engine/Plugins/Experimental/ChaosClothEditor/Content
Paths=../../../Engine/Plugins/Experimental/ChaosNiagara/Content
Paths=../../../Engine/Plugins/Experimental/ChaosSolverPlugin/Content
Paths=../../../Engine/Plugins/GSR/Content
Paths=../../../Engine/Plugins/Runtime/HairStrands/Content
Paths=../../../Engine/Plugins/KuroFI/Content
Paths=../../../Engine/Plugins/MagicDawn/Content
Paths=../../../Engine/Plugins/MFRCModule/Content
Paths=../../../Engine/Plugins/MTKCompensatedTimeStep/Content
Paths=../../../Engine/Plugins/MagtModule/Content
Paths=../../../Engine/Plugins/Runtime/Intel/XeSS/Content
Paths=../../../Engine/Plugins/Runtime/Nvidia/NRD/Content
Paths=../../../Engine/Plugins/Runtime/Synthesis/Content
Paths=../../../Engine/Plugins/Runtime/AudioSynesthesia/Content
Paths=../../../Engine/Plugins/SequenceDialogue/Content
""".trimIndent()

    /**
     * DeviceProfile aliases mirroring WuWa Android GPU tiers.
     * Kept clean and unified so preset tuning applies reliably across Mali/Adreno/Xclipse.
     */
    val ANDROID_PROFILE_ALIASES: List<String> = listOf(
        "Android_Default",
        "Android_Adreno4xx",
        "Android_Adreno5xx_Low",
        "Android_Adreno5xx",
        "Android_Adreno6xx_Lowest",
        "Android_Adreno6xx_Low",
        "Android_Adreno6xx",
        "Android_Adreno6xx_High",
        "Android_Adreno740",
        "Android_Adreno750",
        "Android_Adreno7xx",
        "Android_Adreno7xx_Low",
        "Android_Adreno810",
        "Android_Adreno830",
        "Android_Adreno8xx",
        "Android_Xclipse5xx",
        "Android_Xclipse9xx",
        "Android_PowerVR_G6xxx",
        "Android_PowerVR_GT7xxx",
        "Android_PowerVR_GE8xxx",
        "Android_PowerVR_GM9xxx",
        "Android_PowerVR_BXM8xxx",
        "Android_Mali_T6xx",
        "Android_Mali_T7xx",
        "Android_Mali_T8xx",
        "Android_Mali_G5x_Low",
        "Android_Mali_G5x",
        "Android_Mali_G68",
        "Android_Mali_G71",
        "Android_Mali_G72",
        "Android_Mali_G76",
        "Android_Mali_G77",
        "Android_Mali_G78",
        "Android_Mali_G61x",
        "Android_Mali_G62x",
        "Android_Mali_G710",
        "Android_Mali_G715",
        "Android_Mali_G925",
        "Android_Mali_Gx_Ultra",
        "Android_Maleoon",
        "Android_TegraK1",
        "Nubia_Z17S",
        "Honor_BMH_AN10",
        "Vivo_V2231A",
        "Xiaomi_O1"
    )

    private val resolutionKeys = setOf(
        "ResolutionSizeX",
        "ResolutionSizeY",
        "LastUserConfirmedResolutionSizeX",
        "LastUserConfirmedResolutionSizeY",
        "DesiredScreenWidth",
        "DesiredScreenHeight",
        "LastUserConfirmedDesiredScreenWidth",
        "LastUserConfirmedDesiredScreenHeight"
    )

    /**
     * Preserves the existing [Core.System] section from the device's Engine.ini if valid,
     * falling back to ORIGINAL_CORE_SYSTEM when absent.
     */
    fun mergeCoreSystem(presetEngineIni: String, existingEngineIni: String?): String {
        val existingCore = extractSection(existingEngineIni, "[Core.System]")
        if (existingCore.isNullOrBlank() || !existingCore.contains("Paths=")) {
            return presetEngineIni
        }
        val withoutPresetCore = removeSection(presetEngineIni, "[Core.System]").trimStart()
        return "$existingCore\n\n$withoutPresetCore".trimEnd()
    }

    /**
     * Preserves the user's real screen resolution values from their existing GameUserSettings.ini
     * so applying a preset does not stretch or blur the viewport on different aspect ratios.
     */
    fun preserveUserResolution(presetGameUserSettings: String, existingGameUserSettings: String?): String {
        if (existingGameUserSettings.isNullOrBlank()) return presetGameUserSettings
        val saved = mutableMapOf<String, String>()
        existingGameUserSettings.lineSequence().forEach { raw ->
            val line = raw.trim()
            val eq = line.indexOf('=')
            if (eq > 0 && !line.startsWith(";")) {
                val key = line.substring(0, eq).trim()
                val value = line.substring(eq + 1).trim()
                if (key in resolutionKeys && value.toIntOrNull()?.let { it > 0 } == true) {
                    saved[key] = value
                }
            }
        }
        if (saved.isEmpty()) return presetGameUserSettings
        return presetGameUserSettings.lines().joinToString("\n") { line ->
            val eq = line.indexOf('=')
            if (eq > 0) {
                val key = line.substring(0, eq).trim()
                val preserved = saved[key]
                if (preserved != null) "$key=$preserved" else line
            } else line
        }
    }

    fun buildDeviceProfiles(
        targetProfileName: String,
        maxAnisotropy: Int,
        cvars: List<String>
    ): String = buildString {
        appendLine("[Android DeviceProfile]")
        appendLine("CVars=r.MaxAnisotropy=$maxAnisotropy")
        appendLine("CVars=r.imp.SSMbScaleLod0=1")
        appendLine("CVars=r.imp.SSMbScaleLod1=1")
        appendLine()
        appendLine("[$targetProfileName DeviceProfile]")
        cvars.forEach { appendLine("CVars=$it") }
        appendLine()
        ANDROID_PROFILE_ALIASES.forEach { alias ->
            appendLine("[$alias DeviceProfile]")
            appendLine("BaseProfileName=$targetProfileName")
            appendLine()
        }
    }.trimEnd()

    private fun extractSection(ini: String?, sectionHeader: String): String? {
        if (ini.isNullOrBlank()) return null
        val lines = ini.lines()
        val start = lines.indexOfFirst { it.trim().equals(sectionHeader, ignoreCase = true) }
        if (start == -1) return null
        val out = mutableListOf<String>()
        out.add(lines[start])
        for (i in (start + 1) until lines.size) {
            val trimmed = lines[i].trim()
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) break
            out.add(lines[i])
        }
        return out.joinToString("\n").trimEnd()
    }

    private fun removeSection(ini: String, sectionHeader: String): String {
        val lines = ini.lines()
        val start = lines.indexOfFirst { it.trim().equals(sectionHeader, ignoreCase = true) }
        if (start == -1) return ini
        var end = lines.size
        for (i in (start + 1) until lines.size) {
            val trimmed = lines[i].trim()
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                end = i
                break
            }
        }
        return (lines.subList(0, start) + lines.subList(end, lines.size)).joinToString("\n")
    }
}
