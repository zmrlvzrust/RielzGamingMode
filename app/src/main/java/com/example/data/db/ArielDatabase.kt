package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        GameProfileEntity::class,
        ProtectedAppEntity::class,
        FrozenAppEntity::class,
        GamingSessionEntity::class,
        RestoreSnapshotEntity::class,
        TweakStateEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class ArielDatabase : RoomDatabase() {
    abstract fun gameProfileDao(): GameProfileDao
    abstract fun protectedAppDao(): ProtectedAppDao
    abstract fun frozenAppDao(): FrozenAppDao
    abstract fun gamingSessionDao(): GamingSessionDao
    abstract fun restoreSnapshotDao(): RestoreSnapshotDao
    abstract fun tweakStateDao(): TweakStateDao

    companion object {
        @Volatile
        private var INSTANCE: ArielDatabase? = null

        fun getInstance(context: Context): ArielDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ArielDatabase::class.java,
                    "ariel_gaming_mode.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
