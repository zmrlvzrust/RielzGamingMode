package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.core.games.InstalledGamesManager
import com.example.core.optimization.OptimizationEngine
import com.example.core.optimization.SmartCoolingManager
import com.example.core.shizuku.ShizukuBridge
import com.example.core.telemetry.FrameRateMonitor
import com.example.core.telemetry.HardwareTelemetryMonitor
import com.example.data.db.ArielDatabase
import com.example.data.prefs.UserPreferences
import com.example.data.repository.ArielRepository

class AppContainer(app: Application) {
    val database: ArielDatabase = ArielDatabase.getInstance(app)
    val preferences: UserPreferences = UserPreferences(app)
    val repository: ArielRepository = ArielRepository(database, preferences)
    val shizukuBridge: ShizukuBridge = ShizukuBridge(app)
    val telemetryMonitor: HardwareTelemetryMonitor = HardwareTelemetryMonitor(app, shizukuBridge)
    val frameRateMonitor: FrameRateMonitor = FrameRateMonitor()
    val gamesManager: InstalledGamesManager = InstalledGamesManager(app)
    val optimizationEngine: OptimizationEngine = OptimizationEngine(
        context = app,
        shizukuBridge = shizukuBridge,
        gamesManager = gamesManager,
        repository = repository
    )
    val coolingManager: SmartCoolingManager = SmartCoolingManager(app)
}

class ArielGamingApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        container = AppContainer(this)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val hudChannel = NotificationChannel(
                CHANNEL_HUD,
                getString(R.string.channel_hud_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.channel_hud_desc)
                setShowBadge(false)
            }
            val coolingChannel = NotificationChannel(
                CHANNEL_COOLING,
                getString(R.string.channel_cooling_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.channel_cooling_desc)
            }
            nm.createNotificationChannel(hudChannel)
            nm.createNotificationChannel(coolingChannel)
        }
    }

    companion object {
        const val CHANNEL_HUD = "ariel_hud_channel"
        const val CHANNEL_COOLING = "ariel_cooling_channel"
    }
}
