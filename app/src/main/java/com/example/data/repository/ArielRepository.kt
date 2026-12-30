package com.example.data.repository

import com.example.data.db.ArielDatabase
import com.example.data.db.FrozenAppEntity
import com.example.data.db.GameProfileEntity
import com.example.data.db.GamingSessionEntity
import com.example.data.db.ProtectedAppEntity
import com.example.data.db.RestoreSnapshotEntity
import com.example.data.db.TweakStateEntity
import com.example.data.prefs.AppSettings
import com.example.data.prefs.CoolingConfig
import com.example.data.prefs.FrameGenSettings
import com.example.data.prefs.HudConfig
import com.example.data.prefs.UserPreferences
import kotlinx.coroutines.flow.Flow

class ArielRepository(
    private val db: ArielDatabase,
    private val prefs: UserPreferences
) {
    val gameProfiles: Flow<List<GameProfileEntity>> = db.gameProfileDao().observeAll()
    val protectedApps: Flow<List<ProtectedAppEntity>> = db.protectedAppDao().observeAll()
    val frozenApps: Flow<List<FrozenAppEntity>> = db.frozenAppDao().observeAll()
    val gamingSessions: Flow<List<GamingSessionEntity>> = db.gamingSessionDao().observeAll()
    val restoreSnapshots: Flow<List<RestoreSnapshotEntity>> = db.restoreSnapshotDao().observeAll()
    val tweakStates: Flow<List<TweakStateEntity>> = db.tweakStateDao().observeAll()
    val settings: Flow<AppSettings> = prefs.settingsFlow
    val customConfigTargets: Flow<List<com.example.core.config.GameConfigTarget>> = prefs.customConfigTargetsFlow

    suspend fun saveGameProfile(profile: GameProfileEntity) = db.gameProfileDao().upsert(profile)
    suspend fun getGameProfile(pkg: String): GameProfileEntity? = db.gameProfileDao().getByPackage(pkg)
    suspend fun removeGameProfile(pkg: String) = db.gameProfileDao().deleteByPackage(pkg)

    suspend fun protectApp(app: ProtectedAppEntity) = db.protectedAppDao().upsert(app)
    suspend fun unprotectApp(pkg: String) = db.protectedAppDao().deleteByPackage(pkg)

    suspend fun markAppFrozen(app: FrozenAppEntity) = db.frozenAppDao().upsert(app)
    suspend fun unmarkAppFrozen(pkg: String) = db.frozenAppDao().deleteByPackage(pkg)
    suspend fun clearFrozenApps() = db.frozenAppDao().clearAll()

    suspend fun recordSession(session: GamingSessionEntity) = db.gamingSessionDao().insert(session)
    suspend fun deleteSession(id: Long) = db.gamingSessionDao().deleteById(id)
    suspend fun clearSessions() = db.gamingSessionDao().clearAll()

    suspend fun saveSnapshot(snapshot: RestoreSnapshotEntity) {
        val existing = db.restoreSnapshotDao().getByKey(snapshot.key)
        // Preserve original baseline value if already recorded before a previous tweak.
        val toStore = if (existing != null) {
            snapshot.copy(originalValue = existing.originalValue)
        } else {
            snapshot
        }
        db.restoreSnapshotDao().upsert(toStore)
    }

    suspend fun getSnapshot(key: String): RestoreSnapshotEntity? = db.restoreSnapshotDao().getByKey(key)
    suspend fun removeSnapshot(key: String) = db.restoreSnapshotDao().deleteByKey(key)
    suspend fun clearSnapshots() = db.restoreSnapshotDao().clearAll()

    suspend fun setTweakState(tweakId: String, enabled: Boolean) =
        db.tweakStateDao().upsert(TweakStateEntity(tweakId, enabled))

    suspend fun clearTweaks() = db.tweakStateDao().clearAll()

    suspend fun setActivePreset(preset: String) = prefs.setActivePreset(preset)
    suspend fun setSelectedGame(pkg: String?) = prefs.setSelectedGamePackage(pkg)
    suspend fun setAutoRamMonitoring(enabled: Boolean) = prefs.setAutoRamMonitoring(enabled)
    suspend fun setAutoDetectGameEnabled(enabled: Boolean) = prefs.setAutoDetectGameEnabled(enabled)
    suspend fun setSuperLowRamMode(enabled: Boolean) = prefs.setSuperLowRamMode(enabled)
    suspend fun setMonitoringIntervalMs(ms: Long) = prefs.setMonitoringIntervalMs(ms)
    suspend fun updateHudConfig(config: HudConfig) = prefs.updateHudConfig(config)
    suspend fun updateCoolingConfig(config: CoolingConfig) = prefs.updateCoolingConfig(config)
    suspend fun setFrameGen(mode: String, profile: String) = prefs.setFrameGen(mode, profile)
    suspend fun updateFrameGenSettings(fg: FrameGenSettings) = prefs.updateFrameGenSettings(fg)
    suspend fun saveCustomConfigTargets(targets: List<com.example.core.config.GameConfigTarget>) =
        prefs.saveCustomConfigTargets(targets)
}
