package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_profiles")
data class GameProfileEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val isManuallyAdded: Boolean = false,
    val resolutionPreset: String = "BALANCED",
    val performancePreset: String = "BALANCED",
    val targetWidth: Int? = null,
    val targetHeight: Int? = null,
    val targetDensity: Int? = null,
    val targetRefreshRateHz: Float? = null,
    // Per-game Android 12+ intervention (`cmd game set`)
    val downscaleFactor: Float = 1.0f,
    val targetFpsCap: Int = 0, // 0 = Default, else 30/45/60/90/120
    // Per-app GPU preference profile
    val anisotropicLevel: Int = 0, // 0=Nonaktif, 2, 4, 8, 16
    val textureFilterMode: String = "BALANCED", // SPEED, BALANCED, QUALITY
    val useUpdatableGameDriver: Boolean = false,
    val graphicsApi: String = "AUTO", // AUTO, VULKAN, GLES_32
    val cpuPriorityMode: String = "DEFAULT", // DEFAULT, BATTERY, STANDARD, PERFORMANCE
    // Automation ("Launch & Forget")
    val autoDndEnabled: Boolean = false,
    val autoLockBrightness: Boolean = false,
    val autoBrightnessValue: Int = 180,
    val networkBoostHintEnabled: Boolean = true,
    val imageStabilizationEnabled: Boolean = false,
    // HUD & Monitoring
    val hudEnabled: Boolean = true,
    val hudCompactMode: Boolean = false,
    val monitoringIntervalMs: Long = 1000L,
    val ramRecommendationEnabled: Boolean = true,
    val thermalAlertEnabled: Boolean = true,
    val frameGenMode: String = "OFF",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "protected_apps")
data class ProtectedAppEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val reason: String = "User Protected",
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "frozen_apps")
data class FrozenAppEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val freezeMode: String = "SUSPEND", // SUSPEND or DISABLE
    val frozenAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "gaming_sessions")
data class GamingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameName: String,
    val packageName: String,
    val startedAt: Long,
    val endedAt: Long,
    val durationSeconds: Long,
    val avgFps: Float?,
    val maxFps: Float?,
    val minFps: Float?,
    val onePercentLowFps: Float? = null,
    val avgTempC: Float,
    val peakTempC: Float,
    val avgRamPercent: Float,
    val estimatedAvgPowerW: Float?,
    val presetUsed: String,
    val downscaleUsed: Float = 1.0f,
    val notes: String = ""
)

@Entity(tableName = "restore_snapshots")
data class RestoreSnapshotEntity(
    @PrimaryKey val key: String,
    val label: String,
    val originalValue: String,
    val appliedValue: String,
    val changedAt: Long = System.currentTimeMillis(),
    val appliedViaShizuku: Boolean = true
)

@Entity(tableName = "tweak_states")
data class TweakStateEntity(
    @PrimaryKey val tweakId: String,
    val isEnabled: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)
