package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.config.GameConfigTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ariel_prefs")

enum class HudPosition(val label: String) {
    TOP_LEFT("Top Left"),
    TOP_RIGHT("Top Right"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_RIGHT("Bottom Right")
}

data class FrameGenSettings(
    val backendId: String = "SHIZUKU", // SHIZUKU or MEDIA_PROJECTION
    val modeId: String = "OFF", // OFF, 1_5X, 2X, 2X_SAFE, 3X, 4X
    val profileId: String = "BALANCED", // BALANCED, RECORD_SAFE, LOW_LATENCY, CINEMATIC, CUSTOM
    val flowSensitivity: Float = 0.65f,
    val blendStrength: Float = 0.60f,
    val shaderSharpness: Float = 0.45f,
    val edgeProtection: Float = 0.70f,
    val recordSafeEnabled: Boolean = true
)

data class HudConfig(
    val compactMode: Boolean = false,
    val sidePanelMode: Boolean = true,
    val opacity: Float = 0.88f,
    val scale: Float = 1.0f,
    val position: HudPosition = HudPosition.TOP_LEFT,
    val showFps: Boolean = true,
    val showCpu: Boolean = true,
    val showGpu: Boolean = true,
    val showRam: Boolean = true,
    val showTemp: Boolean = true,
    val showPower: Boolean = true,
    val showGraphs: Boolean = true,
    val touchPassThrough: Boolean = false,
    val imageStabilization: Boolean = false,
    val networkBoostActive: Boolean = false,
    val dndActive: Boolean = false,
    val headsUpBlocked: Boolean = false
)

data class CoolingConfig(
    val mode: String = "SMART",
    val warmThresholdC: Float = 38f,
    val hotThresholdC: Float = 40f,
    val veryHotThresholdC: Float = 43f,
    val criticalThresholdC: Float = 45f,
    val autoCoolingEnabled: Boolean = true,
    val coolingNotificationsEnabled: Boolean = true
)

data class AppSettings(
    val activePreset: String = "BALANCED",
    val selectedGamePackage: String? = null,
    val autoRamMonitoring: Boolean = true,
    val autoDetectGameEnabled: Boolean = true,
    val superLowRamMode: Boolean = true,
    val monitoringIntervalMs: Long = 1000L,
    val frameGenMode: String = "OFF",
    val frameGenProfile: String = "BALANCED",
    val frameGenSettings: FrameGenSettings = FrameGenSettings(),
    val hudConfig: HudConfig = HudConfig(),
    val coolingConfig: CoolingConfig = CoolingConfig()
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val ACTIVE_PRESET = stringPreferencesKey("active_preset")
        val SELECTED_GAME_PKG = stringPreferencesKey("selected_game_pkg")
        val AUTO_RAM_MONITOR = booleanPreferencesKey("auto_ram_monitor")
        val AUTO_DETECT_GAME = booleanPreferencesKey("auto_detect_game")
        val SUPER_LOW_RAM_MODE = booleanPreferencesKey("super_low_ram_mode")
        val MONITOR_INTERVAL_MS = longPreferencesKey("monitor_interval_ms")
        val FRAMEGEN_MODE = stringPreferencesKey("framegen_mode")
        val FRAMEGEN_PROFILE = stringPreferencesKey("framegen_profile")
        val FRAMEGEN_BACKEND = stringPreferencesKey("framegen_backend")
        val FRAMEGEN_FLOW_SENS = floatPreferencesKey("framegen_flow_sens")
        val FRAMEGEN_BLEND = floatPreferencesKey("framegen_blend")
        val FRAMEGEN_SHARP = floatPreferencesKey("framegen_sharp")
        val FRAMEGEN_EDGE = floatPreferencesKey("framegen_edge")
        val FRAMEGEN_RECORD_SAFE = booleanPreferencesKey("framegen_record_safe")

        val HUD_COMPACT = booleanPreferencesKey("hud_compact")
        val HUD_SIDE_PANEL = booleanPreferencesKey("hud_side_panel")
        val HUD_OPACITY = floatPreferencesKey("hud_opacity")
        val HUD_SCALE = floatPreferencesKey("hud_scale")
        val HUD_POSITION = stringPreferencesKey("hud_position")
        val HUD_SHOW_FPS = booleanPreferencesKey("hud_show_fps")
        val HUD_SHOW_CPU = booleanPreferencesKey("hud_show_cpu")
        val HUD_SHOW_GPU = booleanPreferencesKey("hud_show_gpu")
        val HUD_SHOW_RAM = booleanPreferencesKey("hud_show_ram")
        val HUD_SHOW_TEMP = booleanPreferencesKey("hud_show_temp")
        val HUD_SHOW_POWER = booleanPreferencesKey("hud_show_power")
        val HUD_SHOW_GRAPHS = booleanPreferencesKey("hud_show_graphs")
        val HUD_TOUCH_PASS = booleanPreferencesKey("hud_touch_pass")
        val HUD_IMAGE_STAB = booleanPreferencesKey("hud_image_stab")
        val HUD_NET_BOOST = booleanPreferencesKey("hud_net_boost")
        val HUD_DND_ACTIVE = booleanPreferencesKey("hud_dnd_active")
        val HUD_HEADS_UP_BLOCKED = booleanPreferencesKey("hud_heads_up_blocked")

        val COOLING_MODE = stringPreferencesKey("cooling_mode")
        val COOLING_WARM = floatPreferencesKey("cooling_warm")
        val COOLING_HOT = floatPreferencesKey("cooling_hot")
        val COOLING_VERY_HOT = floatPreferencesKey("cooling_very_hot")
        val COOLING_CRITICAL = floatPreferencesKey("cooling_critical")
        val COOLING_AUTO = booleanPreferencesKey("cooling_auto")
        val COOLING_NOTIF = booleanPreferencesKey("cooling_notif")
        val CUSTOM_CONFIG_TARGETS = stringPreferencesKey("custom_config_targets_json")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { p ->
        val posName = p[Keys.HUD_POSITION] ?: HudPosition.TOP_LEFT.name
        val pos = HudPosition.entries.firstOrNull { it.name == posName } ?: HudPosition.TOP_LEFT
        val fgMode = p[Keys.FRAMEGEN_MODE] ?: "OFF"
        val fgProfile = p[Keys.FRAMEGEN_PROFILE] ?: "BALANCED"
        AppSettings(
            activePreset = p[Keys.ACTIVE_PRESET] ?: "BALANCED",
            selectedGamePackage = p[Keys.SELECTED_GAME_PKG],
            autoRamMonitoring = p[Keys.AUTO_RAM_MONITOR] ?: true,
            autoDetectGameEnabled = p[Keys.AUTO_DETECT_GAME] ?: true,
            superLowRamMode = p[Keys.SUPER_LOW_RAM_MODE] ?: true,
            monitoringIntervalMs = p[Keys.MONITOR_INTERVAL_MS] ?: 1000L,
            frameGenMode = fgMode,
            frameGenProfile = fgProfile,
            frameGenSettings = FrameGenSettings(
                backendId = p[Keys.FRAMEGEN_BACKEND] ?: "SHIZUKU",
                modeId = fgMode,
                profileId = fgProfile,
                flowSensitivity = p[Keys.FRAMEGEN_FLOW_SENS] ?: 0.65f,
                blendStrength = p[Keys.FRAMEGEN_BLEND] ?: 0.60f,
                shaderSharpness = p[Keys.FRAMEGEN_SHARP] ?: 0.45f,
                edgeProtection = p[Keys.FRAMEGEN_EDGE] ?: 0.70f,
                recordSafeEnabled = p[Keys.FRAMEGEN_RECORD_SAFE] ?: true
            ),
            hudConfig = HudConfig(
                compactMode = p[Keys.HUD_COMPACT] ?: false,
                sidePanelMode = p[Keys.HUD_SIDE_PANEL] ?: true,
                opacity = p[Keys.HUD_OPACITY] ?: 0.88f,
                scale = p[Keys.HUD_SCALE] ?: 1.0f,
                position = pos,
                showFps = p[Keys.HUD_SHOW_FPS] ?: true,
                showCpu = p[Keys.HUD_SHOW_CPU] ?: true,
                showGpu = p[Keys.HUD_SHOW_GPU] ?: true,
                showRam = p[Keys.HUD_SHOW_RAM] ?: true,
                showTemp = p[Keys.HUD_SHOW_TEMP] ?: true,
                showPower = p[Keys.HUD_SHOW_POWER] ?: true,
                showGraphs = p[Keys.HUD_SHOW_GRAPHS] ?: true,
                touchPassThrough = p[Keys.HUD_TOUCH_PASS] ?: false,
                imageStabilization = p[Keys.HUD_IMAGE_STAB] ?: false,
                networkBoostActive = p[Keys.HUD_NET_BOOST] ?: false,
                dndActive = p[Keys.HUD_DND_ACTIVE] ?: false,
                headsUpBlocked = p[Keys.HUD_HEADS_UP_BLOCKED] ?: false
            ),
            coolingConfig = CoolingConfig(
                mode = p[Keys.COOLING_MODE] ?: "SMART",
                warmThresholdC = p[Keys.COOLING_WARM] ?: 38f,
                hotThresholdC = p[Keys.COOLING_HOT] ?: 40f,
                veryHotThresholdC = p[Keys.COOLING_VERY_HOT] ?: 43f,
                criticalThresholdC = p[Keys.COOLING_CRITICAL] ?: 45f,
                autoCoolingEnabled = p[Keys.COOLING_AUTO] ?: true,
                coolingNotificationsEnabled = p[Keys.COOLING_NOTIF] ?: true
            )
        )
    }

    suspend fun setActivePreset(preset: String) {
        context.dataStore.edit { it[Keys.ACTIVE_PRESET] = preset }
    }

    suspend fun setSelectedGamePackage(pkg: String?) {
        context.dataStore.edit {
            if (pkg == null) it.remove(Keys.SELECTED_GAME_PKG) else it[Keys.SELECTED_GAME_PKG] = pkg
        }
    }

    suspend fun setAutoRamMonitoring(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RAM_MONITOR] = enabled }
    }

    suspend fun setAutoDetectGameEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_DETECT_GAME] = enabled }
    }

    suspend fun setSuperLowRamMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SUPER_LOW_RAM_MODE] = enabled }
    }

    suspend fun setMonitoringIntervalMs(ms: Long) {
        context.dataStore.edit { it[Keys.MONITOR_INTERVAL_MS] = ms }
    }

    suspend fun setFrameGen(mode: String, profile: String) {
        context.dataStore.edit {
            it[Keys.FRAMEGEN_MODE] = mode
            it[Keys.FRAMEGEN_PROFILE] = profile
        }
    }

    suspend fun updateFrameGenSettings(fg: FrameGenSettings) {
        context.dataStore.edit {
            it[Keys.FRAMEGEN_BACKEND] = fg.backendId
            it[Keys.FRAMEGEN_MODE] = fg.modeId
            it[Keys.FRAMEGEN_PROFILE] = fg.profileId
            it[Keys.FRAMEGEN_FLOW_SENS] = fg.flowSensitivity
            it[Keys.FRAMEGEN_BLEND] = fg.blendStrength
            it[Keys.FRAMEGEN_SHARP] = fg.shaderSharpness
            it[Keys.FRAMEGEN_EDGE] = fg.edgeProtection
            it[Keys.FRAMEGEN_RECORD_SAFE] = fg.recordSafeEnabled
        }
    }

    suspend fun updateHudConfig(config: HudConfig) {
        context.dataStore.edit {
            it[Keys.HUD_COMPACT] = config.compactMode
            it[Keys.HUD_SIDE_PANEL] = config.sidePanelMode
            it[Keys.HUD_OPACITY] = config.opacity
            it[Keys.HUD_SCALE] = config.scale
            it[Keys.HUD_POSITION] = config.position.name
            it[Keys.HUD_SHOW_FPS] = config.showFps
            it[Keys.HUD_SHOW_CPU] = config.showCpu
            it[Keys.HUD_SHOW_GPU] = config.showGpu
            it[Keys.HUD_SHOW_RAM] = config.showRam
            it[Keys.HUD_SHOW_TEMP] = config.showTemp
            it[Keys.HUD_SHOW_POWER] = config.showPower
            it[Keys.HUD_SHOW_GRAPHS] = config.showGraphs
            it[Keys.HUD_TOUCH_PASS] = config.touchPassThrough
            it[Keys.HUD_IMAGE_STAB] = config.imageStabilization
            it[Keys.HUD_NET_BOOST] = config.networkBoostActive
            it[Keys.HUD_DND_ACTIVE] = config.dndActive
            it[Keys.HUD_HEADS_UP_BLOCKED] = config.headsUpBlocked
        }
    }

    suspend fun updateCoolingConfig(config: CoolingConfig) {
        context.dataStore.edit {
            it[Keys.COOLING_MODE] = config.mode
            it[Keys.COOLING_WARM] = config.warmThresholdC
            it[Keys.COOLING_HOT] = config.hotThresholdC
            it[Keys.COOLING_VERY_HOT] = config.veryHotThresholdC
            it[Keys.COOLING_CRITICAL] = config.criticalThresholdC
            it[Keys.COOLING_AUTO] = config.autoCoolingEnabled
            it[Keys.COOLING_NOTIF] = config.coolingNotificationsEnabled
        }
    }

    val customConfigTargetsFlow: Flow<List<GameConfigTarget>> = context.dataStore.data.map { p ->
        val raw = p[Keys.CUSTOM_CONFIG_TARGETS].orEmpty()
        if (raw.isBlank()) return@map emptyList()
        runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val pkg = obj.optString("packageName")
                    val cfg = obj.optString("baseConfigDir")
                    if (pkg.isBlank() || cfg.isBlank()) continue
                    add(
                        GameConfigTarget(
                            id = obj.optString("id").ifBlank { "custom_$pkg" },
                            label = obj.optString("label").ifBlank { pkg },
                            packageName = pkg,
                            baseConfigDir = cfg,
                            logFilePath = obj.optString("logFilePath").ifBlank { "/storage/emulated/0/Android/data/$pkg/files" },
                            isCustom = true
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveCustomConfigTargets(targets: List<GameConfigTarget>) {
        val arr = JSONArray()
        targets.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("label", t.label)
                    put("packageName", t.packageName)
                    put("baseConfigDir", t.baseConfigDir)
                    put("logFilePath", t.logFilePath)
                }
            )
        }
        context.dataStore.edit { it[Keys.CUSTOM_CONFIG_TARGETS] = arr.toString() }
    }
}
