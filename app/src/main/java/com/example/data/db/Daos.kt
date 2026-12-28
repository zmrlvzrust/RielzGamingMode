package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameProfileDao {
    @Query("SELECT * FROM game_profiles ORDER BY appName ASC")
    fun observeAll(): Flow<List<GameProfileEntity>>

    @Query("SELECT * FROM game_profiles WHERE packageName = :pkg LIMIT 1")
    suspend fun getByPackage(pkg: String): GameProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: GameProfileEntity)

    @Query("DELETE FROM game_profiles WHERE packageName = :pkg")
    suspend fun deleteByPackage(pkg: String)
}

@Dao
interface ProtectedAppDao {
    @Query("SELECT * FROM protected_apps ORDER BY appName ASC")
    fun observeAll(): Flow<List<ProtectedAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: ProtectedAppEntity)

    @Query("DELETE FROM protected_apps WHERE packageName = :pkg")
    suspend fun deleteByPackage(pkg: String)
}

@Dao
interface GamingSessionDao {
    @Query("SELECT * FROM gaming_sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<GamingSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: GamingSessionEntity)

    @Query("DELETE FROM gaming_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM gaming_sessions")
    suspend fun clearAll()
}

@Dao
interface RestoreSnapshotDao {
    @Query("SELECT * FROM restore_snapshots ORDER BY changedAt DESC")
    fun observeAll(): Flow<List<RestoreSnapshotEntity>>

    @Query("SELECT * FROM restore_snapshots WHERE `key` = :key LIMIT 1")
    suspend fun getByKey(key: String): RestoreSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(snapshot: RestoreSnapshotEntity)

    @Query("DELETE FROM restore_snapshots WHERE `key` = :key")
    suspend fun deleteByKey(key: String)

    @Query("DELETE FROM restore_snapshots")
    suspend fun clearAll()
}

@Dao
interface TweakStateDao {
    @Query("SELECT * FROM tweak_states")
    fun observeAll(): Flow<List<TweakStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: TweakStateEntity)

    @Query("DELETE FROM tweak_states")
    suspend fun clearAll()
}

@Dao
interface FrozenAppDao {
    @Query("SELECT * FROM frozen_apps ORDER BY frozenAt DESC")
    fun observeAll(): Flow<List<FrozenAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: FrozenAppEntity)

    @Query("DELETE FROM frozen_apps WHERE packageName = :pkg")
    suspend fun deleteByPackage(pkg: String)

    @Query("DELETE FROM frozen_apps")
    suspend fun clearAll()
}
